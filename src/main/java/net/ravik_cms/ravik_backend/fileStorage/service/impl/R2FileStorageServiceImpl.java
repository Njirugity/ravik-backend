package net.ravik_cms.ravik_backend.fileStorage.service.impl;

import lombok.RequiredArgsConstructor;
import net.ravik_cms.ravik_backend.common.exception.ResourceNotFoundException;
import net.ravik_cms.ravik_backend.fileStorage.config.R2StorageProperties;
import net.ravik_cms.ravik_backend.fileStorage.service.FileStorageService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.InputStreamResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.http.ContentStreamProvider;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;

@Service
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.storage.type", havingValue = "r2")
public class R2FileStorageServiceImpl implements FileStorageService {
    private final S3Client r2Client;
    private final R2StorageProperties properties;

    @Override
    public String store(String keyPrefix, MultipartFile file) {
        String key = FileStorageService.newKey(keyPrefix, file);
        PutObjectRequest request = PutObjectRequest.builder()
                .bucket(properties.bucket())
                .key(key)
                .contentType(file.getContentType())
                .build();
        // A supplier rather than a single stream, so the SDK can re-read the file when it retries.
        r2Client.putObject(request, RequestBody.fromContentProvider(
                ContentStreamProvider.fromInputStreamSupplier(() -> open(file)),
                file.getSize(),
                file.getContentType()));
        return key;
    }

    /** Streams straight from R2. The resource can be read once; Spring closes it after the response. */
    @Override
    public Resource load(String storageKey) {
        try {
            return new InputStreamResource(r2Client.getObject(
                    request -> request.bucket(properties.bucket()).key(storageKey)));
        } catch (NoSuchKeyException e) {
            throw new ResourceNotFoundException("File not found in storage");
        }
    }

    @Override
    public void delete(String storageKey) {
        r2Client.deleteObject(request -> request.bucket(properties.bucket()).key(storageKey));
    }

    private static InputStream open(MultipartFile file) {
        try {
            return file.getInputStream();
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to read uploaded file", e);
        }
    }
}
