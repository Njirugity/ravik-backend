package net.ravik_cms.ravik_backend.fileStorage.service.impl;

import net.ravik_cms.ravik_backend.common.exception.ResourceNotFoundException;
import net.ravik_cms.ravik_backend.fileStorage.config.R2StorageConfig;
import net.ravik_cms.ravik_backend.fileStorage.config.R2StorageProperties;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockMultipartFile;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class R2FileStorageServiceImplTest {
    private static final byte[] CONTENT = "hello r2".getBytes(StandardCharsets.UTF_8);

    private final MockMultipartFile file = new MockMultipartFile("files", "Site Plan.PDF", "application/pdf", CONTENT);
    private final R2StorageProperties properties =
            new R2StorageProperties("https://account.r2.cloudflarestorage.com", "access", "secret", "bucket");

    @Test
    void storeUploadsContentUnderAUniqueKey() throws IOException {
        S3Client client = mock(S3Client.class);

        String key = new R2FileStorageServiceImpl(client, properties).store("project/1", file);

        ArgumentCaptor<PutObjectRequest> request = ArgumentCaptor.forClass(PutObjectRequest.class);
        ArgumentCaptor<RequestBody> body = ArgumentCaptor.forClass(RequestBody.class);
        verify(client).putObject(request.capture(), body.capture());
        assertThat(key).matches("project/1/[0-9a-f-]{36}\\.pdf");
        assertThat(request.getValue().bucket()).isEqualTo("bucket");
        assertThat(request.getValue().key()).isEqualTo(key);
        assertThat(request.getValue().contentType()).isEqualTo("application/pdf");
        assertThat(body.getValue().optionalContentLength()).contains((long) CONTENT.length);
        // Read twice, as the SDK does when it retries.
        for (int i = 0; i < 2; i++) {
            try (InputStream in = body.getValue().contentStreamProvider().newStream()) {
                assertThat(in.readAllBytes()).isEqualTo(CONTENT);
            }
        }
    }

    @Test
    @SuppressWarnings("unchecked")
    void loadReportsAMissingObjectAsNotFound() {
        S3Client client = mock(S3Client.class);
        when(client.getObject(any(Consumer.class))).thenThrow(NoSuchKeyException.builder().build());

        assertThatThrownBy(() -> new R2FileStorageServiceImpl(client, properties).load("project/1/missing.pdf"))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    /** Writes, reads and deletes one small object in the real bucket; see "File storage" in the README. */
    @Test
    @EnabledIfEnvironmentVariable(named = "R2_LIVE_TEST", matches = "true")
    void roundTripAgainstTheRealBucket() throws IOException {
        R2StorageProperties live = new R2StorageProperties(System.getenv("S3_ENDPOINT_URL"),
                System.getenv("R2_ACCESS_TOKEN"), System.getenv("R2_SECRET_KEY"), System.getenv("R2_BUCKET_NAME"));
        try (S3Client client = new R2StorageConfig().r2Client(live)) {
            R2FileStorageServiceImpl storage = new R2FileStorageServiceImpl(client, live);
            String key = storage.store("live-test", file);
            try (InputStream in = storage.load(key).getInputStream()) {
                assertThat(in.readAllBytes()).isEqualTo(CONTENT);
            } finally {
                storage.delete(key);
            }
            assertThatThrownBy(() -> storage.load(key)).isInstanceOf(ResourceNotFoundException.class);
        }
    }
}
