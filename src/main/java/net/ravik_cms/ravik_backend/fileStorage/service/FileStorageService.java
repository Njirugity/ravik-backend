package net.ravik_cms.ravik_backend.fileStorage.service;

import org.springframework.core.io.Resource;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

public interface FileStorageService {
    String store(String keyPrefix, MultipartFile file);
    Resource load (String storageKey);
    void delete(String storageKey);

    /** Unique key under the prefix, keeping the original extension. Same format for every storage type. */
    static String newKey(String keyPrefix, MultipartFile file) {
        String extension = StringUtils.getFilenameExtension(file.getOriginalFilename());
        return keyPrefix + "/" + UUID.randomUUID() + (extension != null ? "." + extension.toLowerCase() : "");
    }
}
