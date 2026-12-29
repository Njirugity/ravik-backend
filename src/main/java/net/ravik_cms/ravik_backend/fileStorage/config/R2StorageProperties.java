package net.ravik_cms.ravik_backend.fileStorage.config;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("app.storage.r2")
public record R2StorageProperties(
        @NotBlank String endpoint,
        @NotBlank String accessKey,
        @NotBlank String secretKey,
        @NotBlank String bucket
) {
    // Leaves the credentials out so they can't end up in logs.
    @Override
    public String toString() {
        return "R2StorageProperties[endpoint=" + endpoint + ", bucket=" + bucket + "]";
    }
}
