package net.ravik_cms.ravik_backend.fileStorage.repository;

import net.ravik_cms.ravik_backend.common.enums.DeletionStatus;
import net.ravik_cms.ravik_backend.fileStorage.entity.FileStorage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface FileStorageRepository extends JpaRepository<FileStorage, UUID> {
    /** Leaves out payment receipts, which are only listed with their payment. */
    List<FileStorage> findByProjectIdAndPaymentIsNullAndDeletionStatusOrderByUploadedAt(UUID projectId, DeletionStatus status);
    List<FileStorage> findByMilestoneIdAndDeletionStatusOrderByUploadedAt(UUID milestoneId, DeletionStatus status);
    List<FileStorage> findByPaymentIdInAndDeletionStatusOrderByUploadedAt(Collection<UUID> paymentIds, DeletionStatus status);
    List<FileStorage> findByPaymentId(UUID paymentId);
    Optional<FileStorage> findByIdAndDeletionStatus(UUID id, DeletionStatus status);
}
