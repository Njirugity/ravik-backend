package net.ravik_cms.ravik_backend.payment.service;

import net.ravik_cms.ravik_backend.account.service.AccountAccessGuard;
import net.ravik_cms.ravik_backend.common.enums.PaymentCategory;
import net.ravik_cms.ravik_backend.common.exception.EmptyResourceException;
import net.ravik_cms.ravik_backend.common.exception.ResourceNotFoundException;
import net.ravik_cms.ravik_backend.equipmentsPayout.repository.EquipmentsPayoutRepository;
import net.ravik_cms.ravik_backend.expense.entity.Expenses;
import net.ravik_cms.ravik_backend.expense.repository.ExpenseRepository;
import net.ravik_cms.ravik_backend.fileStorage.dtos.FileStorageResponseDto;
import net.ravik_cms.ravik_backend.fileStorage.service.FileMetadataPersistenceService;
import net.ravik_cms.ravik_backend.labourPayout.repository.LabourPayoutRepository;
import net.ravik_cms.ravik_backend.materials.repository.MaterialDeliveredRepository;
import net.ravik_cms.ravik_backend.payment.dtos.CreatePaymentDto;
import net.ravik_cms.ravik_backend.payment.dtos.PaymentInfoProjection;
import net.ravik_cms.ravik_backend.payment.entity.Payment;
import net.ravik_cms.ravik_backend.payment.mapper.PaymentMapper;
import net.ravik_cms.ravik_backend.payment.repository.PaymentRepository;
import net.ravik_cms.ravik_backend.projects.entity.Projects;
import net.ravik_cms.ravik_backend.projects.repository.ProjectsRepository;
import net.ravik_cms.ravik_backend.subContractorPayout.repository.SubContractorPayoutRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.mockito.InOrder;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class PaymentServiceReceiptsTest {
    private static final MultipartFile RECEIPT =
            new MockMultipartFile("receipts", "receipt.pdf", "application/pdf", new byte[]{1});
    private static final MultipartFile BLANK =
            new MockMultipartFile("receipts", "", "application/octet-stream", new byte[0]);

    private final PaymentRepository paymentRepository = mock(PaymentRepository.class);
    private final ExpenseRepository expenseRepository = mock(ExpenseRepository.class);
    private final ProjectsRepository projectsRepository = mock(ProjectsRepository.class);
    private final FileMetadataPersistenceService fileService = mock(FileMetadataPersistenceService.class);
    private final PaymentService service = new PaymentService(
            paymentRepository, Mappers.getMapper(PaymentMapper.class), mock(EquipmentsPayoutRepository.class),
            mock(SubContractorPayoutRepository.class), mock(LabourPayoutRepository.class), projectsRepository,
            mock(AccountAccessGuard.class), expenseRepository, mock(MaterialDeliveredRepository.class), fileService);

    private final UUID projectId = UUID.randomUUID();
    private final UUID paymentId = UUID.randomUUID();
    private final UUID expenseId = UUID.randomUUID();
    private final CreatePaymentDto request = new CreatePaymentDto();
    private final Payment payment = new Payment();

    @BeforeEach
    void setUp() {
        Expenses expense = new Expenses();
        expense.setId(expenseId);
        expense.setAmount(100.0);
        expense.setPaymentCategory(PaymentCategory.EXPENSES);
        request.setAmount(40.0);
        request.setPaymentCategory(PaymentCategory.EXPENSES);
        request.setReferenceId(expenseId);
        payment.setId(paymentId);
        payment.setAmount(40.0);
        payment.setPaymentCategory(PaymentCategory.EXPENSES);
        payment.setReferenceId(expenseId);
        when(projectsRepository.findById(projectId)).thenReturn(Optional.of(new Projects()));
        when(expenseRepository.findById(expenseId)).thenReturn(Optional.of(expense));
        when(paymentRepository.save(any())).thenAnswer(call -> call.getArgument(0));
        when(paymentRepository.findById(paymentId)).thenReturn(Optional.of(payment));
    }

    @Test
    void recordsPaymentWithoutReceipts() {
        service.addPayment(projectId, request, null);
        service.addPayment(projectId, request, List.of());
        service.addPayment(projectId, request, List.of(BLANK));

        verify(paymentRepository, times(3)).save(any());
        verifyNoInteractions(fileService);
    }

    @Test
    void uploadsReceiptsAfterSavingPayment() {
        service.addPayment(projectId, request, List.of(RECEIPT, BLANK, RECEIPT));

        InOrder order = inOrder(paymentRepository, fileService);
        order.verify(paymentRepository).save(any());
        order.verify(fileService).uploadToPayment(any(), eq(List.of(RECEIPT, RECEIPT)));
    }

    @Test
    void addsReceiptsToRecordedPayment() {
        service.addReceipts(paymentId, List.of(RECEIPT));

        verify(fileService).uploadToPayment(payment, List.of(RECEIPT));
    }

    @Test
    void rejectsAddingNothingOrToUnknownPayment() {
        assertThrows(EmptyResourceException.class, () -> service.addReceipts(paymentId, List.of(BLANK)));
        assertThrows(ResourceNotFoundException.class, () -> service.addReceipts(UUID.randomUUID(), List.of(RECEIPT)));
        verifyNoInteractions(fileService);
    }

    @Test
    void listsReceiptsWithTheirPayment() {
        UUID otherId = UUID.randomUUID();
        FileStorageResponseDto receipt =
                new FileStorageResponseDto(UUID.randomUUID(), "receipt.pdf", "application/pdf", 1, null, projectId, null);
        when(paymentRepository.findAllByProjectId(projectId, null, null, null, Pageable.unpaged()))
                .thenReturn(new PageImpl<>(List.of(row(paymentId), row(otherId))));
        when(fileService.listPaymentReceipts(List.of(paymentId, otherId))).thenReturn(Map.of(paymentId, List.of(receipt)));

        List<PaymentInfoProjection> rows =
                service.getAllPayments(projectId, null, null, null, Pageable.unpaged()).getContent();

        assertEquals(List.of(receipt), rows.get(0).receipts());
        assertEquals(List.of(), rows.get(1).receipts());
        assertEquals(100.0, rows.get(0).amountDue());
    }

    @Test
    void detachesReceiptsBeforeDeletingPayment() {
        service.deletePayment(paymentId);

        InOrder order = inOrder(paymentRepository, fileService);
        order.verify(fileService).detachFromPayment(paymentId);
        order.verify(paymentRepository).delete(payment);
    }

    private PaymentInfoProjection row(UUID id) {
        return new PaymentInfoProjection(id, null, "Payee", 40.0, PaymentCategory.EXPENSES, expenseId, null,
                projectId, null, null, null);
    }
}
