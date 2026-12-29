package net.ravik_cms.ravik_backend.fileStorage.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import software.amazon.awssdk.services.s3.S3Client;

import static org.assertj.core.api.Assertions.assertThat;

class R2StorageConfigTest {
    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withUserConfiguration(R2StorageConfig.class);

    private final ApplicationContextRunner r2Runner = runner.withPropertyValues(
            "app.storage.type=r2",
            "app.storage.r2.endpoint=https://account.r2.cloudflarestorage.com",
            "app.storage.r2.access-key=test-access",
            "app.storage.r2.secret-key=test-secret",
            "app.storage.r2.bucket=test-bucket");

    @Test
    void localStorageIgnoresBlankR2Settings() {
        runner.withPropertyValues("app.storage.type=local", "app.storage.r2.endpoint=")
                .run(context -> assertThat(context).hasNotFailed().doesNotHaveBean(S3Client.class));
    }

    @Test
    void r2StorageCreatesClient() {
        r2Runner.run(context -> {
            assertThat(context).hasSingleBean(S3Client.class);
            assertThat(context.getBean(R2StorageProperties.class).bucket()).isEqualTo("test-bucket");
        });
    }

    @Test
    void r2StorageFailsFastWhenASettingIsBlank() {
        for (String key : new String[]{"endpoint", "access-key", "secret-key", "bucket"}) {
            r2Runner.withPropertyValues("app.storage.r2." + key + "=")
                    .run(context -> assertThat(context).as(key).hasFailed());
        }
    }

    @Test
    void toStringHidesCredentials() {
        assertThat(new R2StorageProperties("https://endpoint", "test-access", "test-secret", "bucket").toString())
                .doesNotContain("test-access", "test-secret");
    }

    /** Read-only check of the real credentials; see "File storage" in the README. */
    @Test
    @EnabledIfEnvironmentVariable(named = "R2_LIVE_TEST", matches = "true")
    void configuredBucketIsReachable() {
        runner.withPropertyValues(
                "app.storage.type=r2",
                "app.storage.r2.endpoint=" + System.getenv("S3_ENDPOINT_URL"),
                "app.storage.r2.access-key=" + System.getenv("R2_ACCESS_TOKEN"),
                "app.storage.r2.secret-key=" + System.getenv("R2_SECRET_KEY"),
                "app.storage.r2.bucket=" + System.getenv("R2_BUCKET_NAME")
        ).run(context -> {
            String bucket = context.getBean(R2StorageProperties.class).bucket();
            var response = context.getBean(S3Client.class).headBucket(request -> request.bucket(bucket));
            assertThat(response.sdkHttpResponse().isSuccessful()).isTrue();
        });
    }
}
