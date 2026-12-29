package net.ravik_cms.ravik_backend.payment.service;

import lombok.RequiredArgsConstructor;
import net.ravik_cms.ravik_backend.account.entity.Accounts;
import net.ravik_cms.ravik_backend.account.service.AccountAccessGuard;
import net.ravik_cms.ravik_backend.common.enums.DeletionStatus;
import net.ravik_cms.ravik_backend.common.enums.EquipmentCategory;
import net.ravik_cms.ravik_backend.common.enums.PaymentCategory;
import net.ravik_cms.ravik_backend.common.enums.PaymentStatus;
import net.ravik_cms.ravik_backend.common.exception.EmptyResourceException;
import net.ravik_cms.ravik_backend.common.exception.ResourceNotFoundException;
import net.ravik_cms.ravik_backend.common.utils.PaymentStatusCalculator;
import net.ravik_cms.ravik_backend.equipmentsPayout.entity.EquipmentsPayout;
import net.ravik_cms.ravik_backend.equipmentsPayout.repository.EquipmentsPayoutRepository;
import net.ravik_cms.ravik_backend.expense.entity.Expenses;
import net.ravik_cms.ravik_backend.expense.repository.ExpenseRepository;
import net.ravik_cms.ravik_backend.fileStorage.dtos.FileStorageResponseDto;
import net.ravik_cms.ravik_backend.fileStorage.service.FileMetadataPersistenceService;
import net.ravik_cms.ravik_backend.labourPayout.entity.LabourPayout;
import net.ravik_cms.ravik_backend.labourPayout.repository.LabourPayoutRepository;
import net.ravik_cms.ravik_backend.materials.entity.MaterialDelivered;
import net.ravik_cms.ravik_backend.materials.repository.MaterialDeliveredRepository;
import net.ravik_cms.ravik_backend.payment.dtos.CreatePaymentDto;
import net.ravik_cms.ravik_backend.payment.dtos.PaymentInfoProjection;
import net.ravik_cms.ravik_backend.payment.dtos.PayoutSummaryProjection;
import net.ravik_cms.ravik_backend.payment.dtos.UpdatePaymentDto;
import net.ravik_cms.ravik_backend.payment.entity.Payment;
import net.ravik_cms.ravik_backend.payment.mapper.PaymentMapper;
import net.ravik_cms.ravik_backend.payment.repository.PaymentRepository;
import net.ravik_cms.ravik_backend.projects.entity.Projects;
import net.ravik_cms.ravik_backend.projects.repository.ProjectsRepository;
import net.ravik_cms.ravik_backend.subContractorPayout.entity.SubContractorPayout;
import net.ravik_cms.ravik_backend.subContractorPayout.repository.SubContractorPayoutRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PaymentService {
    private final PaymentRepository paymentRepository;
    private final PaymentMapper paymentMapper;
    private final EquipmentsPayoutRepository equipmentsPayoutRepository;
    private final SubContractorPayoutRepository subContractorPayoutRepository;
    private final LabourPayoutRepository labourPayoutRepository;
    private final ProjectsRepository projectsRepository;
    private final AccountAccessGuard accountAccessGuard;
    private final ExpenseRepository expenseRepository;
    private final MaterialDeliveredRepository materialDeliveredRepository;
    private final FileMetadataPersistenceService fileService;

    @Transactional
    public void addPayment(UUID projectId, CreatePaymentDto request, List<MultipartFile> receipts) {
        Projects project = projectsRepository.findById(projectId).orElseThrow(() ->
                new ResourceNotFoundException("Project not found"));
        Payment payment = paymentMapper.toEntity(request);
        payment.setProject(project);
        if (request.getAccountId() != null) {
            Accounts account = accountAccessGuard.requireAccount(request.getAccountId(), projectId);
            payment.setAccount(account);
        }
        if (request.getPaymentCategory() == PaymentCategory.MATERIALS) {
            // only live deliveries on this project can take new payments; update/delete still reach deleted ones
            materialDeliveredRepository.findByIdAndProjectIdAndStatus(request.getReferenceId(), projectId, DeletionStatus.NOT_DELETED)
                    .orElseThrow(() -> new ResourceNotFoundException("Delivered material not found"));
        }
        applyToPayout(payment, request.getPaymentCategory(), request.getReferenceId(), request.getAmount());
        Payment saved = paymentRepository.save(payment);
        // Last on purpose: if a receipt is rejected, the payment and payout changes roll back with it.
        List<MultipartFile> files = withoutBlankParts(receipts);
        if (!files.isEmpty()) {
            fileService.uploadToPayment(saved, files);
        }
    }

    @Transactional
    public List<FileStorageResponseDto> addReceipts(UUID paymentId, List<MultipartFile> receipts) {
        Payment payment = paymentRepository.findById(paymentId).orElseThrow(() ->
                new ResourceNotFoundException("Payment not found"));
        List<MultipartFile> files = withoutBlankParts(receipts);
        if (files.isEmpty()) {
            throw new EmptyResourceException("At least one receipt is required");
        }
        return fileService.uploadToPayment(payment, files);
    }

    /** Browsers send a nameless, empty part when a file input is left blank; that means "no receipt". */
    private static List<MultipartFile> withoutBlankParts(List<MultipartFile> files) {
        if (files == null) {
            return List.of();
        }
        return files.stream()
                .filter(file -> !file.isEmpty() || StringUtils.hasText(file.getOriginalFilename()))
                .toList();
    }

    public Page<PaymentInfoProjection> getAllPayments(
            UUID projectId, PaymentCategory category, PaymentStatus status, LocalDate datePaid, Pageable pageable) {
        Page<PaymentInfoProjection> payments =
                paymentRepository.findAllByProjectId(projectId, category, status, datePaid, pageable);
        Map<UUID, List<FileStorageResponseDto>> receipts = fileService.listPaymentReceipts(
                payments.map(PaymentInfoProjection::id).getContent());
        return payments.map(payment -> enrich(payment, receipts.getOrDefault(payment.id(), List.of())));
    }

    private PaymentInfoProjection enrich(PaymentInfoProjection payment, List<FileStorageResponseDto> receipts) {
        double totalAmount = 0d;
        double paidAmount = 0d;
        switch (payment.paymentCategory()) {
            case EQUIPMENT -> {
                EquipmentsPayout payout = equipmentsPayoutRepository.findById(payment.referenceId()).orElse(null);
                if (payout != null) {
                    EquipmentCategory equipmentCategory = payout.getEquipmentRequired().getEquipments().getCategory();
                    totalAmount = payout.getOperatorCost() + (equipmentCategory == EquipmentCategory.OWNED ? payout.getFuelCost() : payout.getRentalCost());
                    paidAmount = payout.getPaidAmount() == null ? 0d : payout.getPaidAmount();
                }
            }
            case SUBCONTRACTOR -> {
                SubContractorPayout payout = subContractorPayoutRepository.findById(payment.referenceId()).orElse(null);
                if (payout != null) {
                    totalAmount = payout.getActualJobCost() == null ? 0d : payout.getActualJobCost();
                    paidAmount = payout.getPaidAmount() == null ? 0d : payout.getPaidAmount();
                }
            }
            case LABOUR -> {
                LabourPayout payout = labourPayoutRepository.findById(payment.referenceId()).orElse(null);
                if (payout != null) {
                    totalAmount = payout.getTotalAmount() == null ? 0d : payout.getTotalAmount();
                    paidAmount = payout.getPaidAmount() == null ? 0d : payout.getPaidAmount();
                }
            }
            case MATERIALS -> {
                MaterialDelivered delivered = materialDeliveredRepository.findById(payment.referenceId()).orElse(null);
                if(delivered != null){
                    totalAmount = delivered.getTotalCost() == null ? 0d : delivered.getTotalCost();
                    paidAmount = delivered.getPaidAmount() == null ? 0d : delivered.getPaidAmount();
                }
            }
            case EXPENSES -> {
                Expenses expense = expenseRepository.findById(payment.referenceId()).orElse(null);
                if (expense != null) {
                    totalAmount = expense.getAmount() == null ? 0d : expense.getAmount();
                    paidAmount = expense.getPaidAmount() == null ? 0d : expense.getPaidAmount();
                }
            }
        }
        return new PaymentInfoProjection(
                payment.id(), payment.datePaid(), payment.payee(), payment.amount(), payment.paymentCategory(),
                payment.referenceId(), payment.referenceCode(), payment.projectId(), payment.accountId(),
                payment.paymentStatus(), payment.transactionCode(), totalAmount, paidAmount, receipts);
    }

    public Page<PayoutSummaryProjection> getAllPayouts(
            UUID projectId, PaymentCategory category, PaymentStatus status, Pageable pageable) {
        List<PayoutSummaryProjection> summaries = new ArrayList<>();
        if (category == null || category == PaymentCategory.EQUIPMENT) {
            summaries.addAll(equipmentsPayoutRepository.findPayoutSummaries(projectId, status));
        }
        if (category == null || category == PaymentCategory.SUBCONTRACTOR) {
            summaries.addAll(subContractorPayoutRepository.findPayoutSummaries(projectId, status));
        }
        if (category == null || category == PaymentCategory.LABOUR) {
            summaries.addAll(labourPayoutRepository.findPayoutSummaries(projectId, status));
        }
        if (category == null || category == PaymentCategory.MATERIALS){
            summaries.addAll(materialDeliveredRepository.findMaterialDeliveredSummary(projectId, status));
        }
        if (category == null || category == PaymentCategory.EXPENSES) {
            summaries.addAll(expenseRepository.findPayoutSummaries(projectId, status));
        }
        summaries.sort(Comparator.comparing(PayoutSummaryProjection::date, Comparator.nullsLast(Comparator.reverseOrder())));

        int start = Math.min((int) pageable.getOffset(), summaries.size());
        int end = Math.min(start + pageable.getPageSize(), summaries.size());
        return new PageImpl<>(summaries.subList(start, end), pageable, summaries.size());
    }

    @Transactional
    public void updatePayment(UUID id, UpdatePaymentDto request) {
        Payment payment = paymentRepository.findById(id).orElseThrow(() ->
                new ResourceNotFoundException("Payment not found"));
        double previousAmount = payment.getAmount();
        paymentMapper.updatePayment(request, payment);
        if (request.getAccountId() != null) {
            Accounts account = accountAccessGuard.requireAccount(request.getAccountId(), payment.getProject().getId());
            payment.setAccount(account);
        }
        double delta = payment.getAmount() - previousAmount;
        applyToPayout(payment, payment.getPaymentCategory(), payment.getReferenceId(), delta);
        paymentRepository.save(payment);
    }

    @Transactional
    public void deletePayment(UUID id) {
        Payment payment = paymentRepository.findById(id).orElseThrow(() ->
                new ResourceNotFoundException("Payment not found"));
        applyToPayout(payment, payment.getPaymentCategory(), payment.getReferenceId(), -payment.getAmount());
        fileService.detachFromPayment(id);
        paymentRepository.delete(payment);
    }

    private void applyToPayout(Payment payment, PaymentCategory category, UUID referenceId, double amountDelta) {
        switch (category) {
            case EQUIPMENT -> {
                EquipmentsPayout payout = equipmentsPayoutRepository.findById(referenceId).orElseThrow(() ->
                        new ResourceNotFoundException("Equipment payout not found"));
                EquipmentCategory equipmentCategory = payout.getEquipmentRequired().getEquipments().getCategory();
                double totalCost = payout.getOperatorCost() + (equipmentCategory == EquipmentCategory.OWNED ? payout.getFuelCost() : payout.getRentalCost());
                PaymentStatus status = applyAndCalculate(payout::getPaidAmount, payout::setPaidAmount, totalCost, amountDelta);
                payout.setPaymentStatus(status);
                equipmentsPayoutRepository.save(payout);
                payment.setPaymentCategory(payout.getPaymentCategory());
                payment.setReferenceCode(payout.getReferenceCode());
                payment.setPaymentStatus(status);
                payment.setReferenceId(payout.getId());
            }
            case SUBCONTRACTOR -> {
                SubContractorPayout payout = subContractorPayoutRepository.findById(referenceId).orElseThrow(() ->
                        new ResourceNotFoundException("Sub contractor payout not found"));
                double totalCost = payout.getActualJobCost() == null ? 0d : payout.getActualJobCost();
                PaymentStatus status = applyAndCalculate(payout::getPaidAmount, payout::setPaidAmount, totalCost, amountDelta);
                payout.setPaymentStatus(status);
                subContractorPayoutRepository.save(payout);
                payment.setPaymentCategory(payout.getPaymentCategory());
                payment.setReferenceCode(payout.getReferenceCode());
                payment.setPaymentStatus(status);
                payment.setReferenceId(payout.getId());
            }
            case LABOUR -> {
                LabourPayout payout = labourPayoutRepository.findById(referenceId).orElseThrow(() ->
                        new ResourceNotFoundException("Labour payout not found"));
                double totalCost = payout.getTotalAmount() == null ? 0d : payout.getTotalAmount();
                PaymentStatus status = applyAndCalculate(payout::getPaidAmount, payout::setPaidAmount, totalCost, amountDelta);
                payout.setPaymentStatus(status);
                labourPayoutRepository.save(payout);
                payment.setPaymentCategory(payout.getPaymentCategory());
                payment.setReferenceCode(payout.getReferenceCode());
                payment.setPaymentStatus(status);
                payment.setReferenceId(payout.getId());
            }
            case MATERIALS -> {
                MaterialDelivered delivered = materialDeliveredRepository.findById(referenceId).orElseThrow(() ->
                        new ResourceNotFoundException("Delivered material not found"));
                double totalCost = delivered.getTotalCost() == null ? 0d : delivered.getTotalCost();
                PaymentStatus status = applyAndCalculate(delivered::getPaidAmount, delivered::setPaidAmount, totalCost, amountDelta);
                delivered.setPaymentStatus(status);
                materialDeliveredRepository.save(delivered);
                payment.setPaymentCategory(delivered.getPaymentCategory());
                payment.setReferenceCode(delivered.getReferenceCode());
                payment.setPaymentStatus(status);
                payment.setReferenceId(delivered.getId());
            }
            case EXPENSES -> {
                Expenses expense = expenseRepository.findById(referenceId).orElseThrow(() ->
                        new ResourceNotFoundException("Expense not found"));
                double totalCost = expense.getAmount() == null ? 0d : expense.getAmount();
                PaymentStatus status = applyAndCalculate(expense::getPaidAmount, expense::setPaidAmount, totalCost, amountDelta);
                expense.setPaymentStatus(status);
                expenseRepository.save(expense);
                payment.setPaymentCategory(expense.getPaymentCategory());
                payment.setReferenceCode(expense.getReferenceCode());
                payment.setPaymentStatus(status);
                payment.setReferenceId(expense.getId());
            }

            default -> throw new UnsupportedOperationException("Unsupported payment category: " + category);
        }
    }

    private PaymentStatus applyAndCalculate(
            java.util.function.Supplier<Double> getPaidAmount,
            java.util.function.Consumer<Double> setPaidAmount,
            double totalCost, double amountDelta) {
        double newPaidAmount = (getPaidAmount.get() == null ? 0d : getPaidAmount.get()) + amountDelta;
        setPaidAmount.accept(newPaidAmount);
        return PaymentStatusCalculator.calculate(totalCost, newPaidAmount);
    }
}
