package net.ravik_cms.ravik_backend.fileStorage.service.impl;

import net.ravik_cms.ravik_backend.common.enums.DeletionStatus;
import net.ravik_cms.ravik_backend.common.exception.InvalidFileStructureException;
import net.ravik_cms.ravik_backend.fileStorage.entity.FileStorage;
import net.ravik_cms.ravik_backend.fileStorage.mapper.FileStorageMapper;
import net.ravik_cms.ravik_backend.fileStorage.repository.FileStorageRepository;
import net.ravik_cms.ravik_backend.fileStorage.service.FileStorageService;
import net.ravik_cms.ravik_backend.milestones.repository.MilestonesRepository;
import net.ravik_cms.ravik_backend.payment.entity.Payment;
import net.ravik_cms.ravik_backend.projects.entity.Projects;
import net.ravik_cms.ravik_backend.projects.repository.ProjectsRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class PaymentReceiptUploadTest {
    private static final MultipartFile PDF =
            new MockMultipartFile("receipts", "receipt.pdf", "application/pdf", new byte[]{1});
    private static final MultipartFile EXE =
            new MockMultipartFile("receipts", "bad.exe", "application/octet-stream", new byte[]{1});

    private final FileStorageService storage = mock(FileStorageService.class);
    private final FileStorageRepository repository = mock(FileStorageRepository.class);
    private final FileMetadataPersistenceServiceImpl service = new FileMetadataPersistenceServiceImpl(
            storage, Mappers.getMapper(FileStorageMapper.class), repository,
            mock(MilestonesRepository.class), mock(ProjectsRepository.class));
    private final Payment payment = new Payment();

    @BeforeEach
    void setUp() {
        Projects project = new Projects();
        project.setId(UUID.randomUUID());
        payment.setId(UUID.randomUUID());
        payment.setProject(project);
        when(repository.save(any())).thenAnswer(call -> call.getArgument(0));
    }

    @Test
    void storesReceiptsUnderThePayment() {
        String prefix = "project/" + payment.getProject().getId() + "/payment/" + payment.getId();
        when(storage.store(prefix, PDF)).thenReturn("key");

        assertEquals(2, service.uploadToPayment(payment, List.of(PDF, PDF)).size());

        ArgumentCaptor<FileStorage> saved = ArgumentCaptor.forClass(FileStorage.class);
        verify(repository, times(2)).save(saved.capture());
        assertSame(payment, saved.getValue().getPayment());
        assertSame(payment.getProject(), saved.getValue().getProject());
        assertEquals("key", saved.getValue().getStorageKey());
    }

    @Test
    void storesNothingWhenOneFileIsRejected() {
        assertThrows(InvalidFileStructureException.class, () -> service.uploadToPayment(payment, List.of(PDF, EXE)));

        verifyNoInteractions(storage, repository);
    }

    @Test
    void groupsReceiptsByPayment() {
        FileStorage receipt = new FileStorage();
        receipt.setFileName("receipt.pdf");
        receipt.setPayment(payment);
        List<UUID> ids = List.of(payment.getId());
        when(repository.findByPaymentIdInAndDeletionStatusOrderByUploadedAt(ids, DeletionStatus.NOT_DELETED))
                .thenReturn(List.of(receipt));

        assertEquals("receipt.pdf", service.listPaymentReceipts(ids).get(payment.getId()).getFirst().fileName());
        assertTrue(service.listPaymentReceipts(List.of()).isEmpty());
    }

    @Test
    void detachingMarksReceiptsDeletedAndUnlinksThem() {
        FileStorage receipt = new FileStorage();
        receipt.setPayment(payment);
        when(repository.findByPaymentId(payment.getId())).thenReturn(List.of(receipt));

        service.detachFromPayment(payment.getId());

        assertNull(receipt.getPayment());
        assertEquals(DeletionStatus.DELETED, receipt.getDeletionStatus());
        verify(repository).saveAll(List.of(receipt));
    }
}
