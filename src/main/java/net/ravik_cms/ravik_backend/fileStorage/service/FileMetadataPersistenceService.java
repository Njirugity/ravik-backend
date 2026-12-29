package net.ravik_cms.ravik_backend.fileStorage.service;

import net.ravik_cms.ravik_backend.fileStorage.dtos.FileStorageResponseDto;
import net.ravik_cms.ravik_backend.fileStorage.entity.FileStorage;
import net.ravik_cms.ravik_backend.payment.entity.Payment;
import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface FileMetadataPersistenceService {
    List<FileStorageResponseDto> uploadToMilestone(UUID milestoneId, List<MultipartFile> file);
    List<FileStorageResponseDto> uploadToProject(UUID projectId, List<MultipartFile> file);
    List<FileStorageResponseDto> uploadToPayment(Payment payment, List<MultipartFile> files);
    /** Receipts keyed by payment id. Payments without receipts have no entry. */
    Map<UUID, List<FileStorageResponseDto>> listPaymentReceipts(Collection<UUID> paymentIds);
    /** Marks the payment's receipts as deleted and unlinks them, so the payment row can be removed. */
    void detachFromPayment(UUID paymentId);
    List<FileStorageResponseDto> listProjectFiles(UUID projectId);
    List<FileStorageResponseDto> listMilestoneFiles(UUID milestoneId);
    FileStorage getFile(UUID fileId);
    Resource load(FileStorage file);
    void delete(UUID fileId);
}
