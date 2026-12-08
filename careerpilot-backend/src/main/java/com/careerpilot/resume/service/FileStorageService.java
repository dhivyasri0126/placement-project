package com.careerpilot.resume.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

@Slf4j
@Service
public class FileStorageService implements ObjectStoragePort {

    private final Path uploadLocation;

    public FileStorageService(@Value("${file.upload-dir:./uploads/resumes}") String uploadDir) {
        this.uploadLocation = Paths.get(uploadDir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(this.uploadLocation);
        } catch (IOException e) {
            log.error("Could not create upload directory: {}", this.uploadLocation, e);
            throw new IllegalStateException("Could not initialize upload directory", e);
        }
    }

    @Override
    public String storeFile(MultipartFile file) {
        if (file.isEmpty()) {
            throw new IllegalArgumentException("Cannot store empty file.");
        }

        String originalFilename = file.getOriginalFilename();
        String extension = "";
        if (originalFilename != null && originalFilename.contains(".")) {
            extension = originalFilename.substring(originalFilename.lastIndexOf("."));
        }

        String objectKey = UUID.randomUUID() + extension;
        Path targetPath = resolveSafePath(objectKey);

        try (InputStream inputStream = file.getInputStream()) {
            Files.copy(inputStream, targetPath, StandardCopyOption.REPLACE_EXISTING);
            return objectKey;
        } catch (IOException e) {
            log.error("Failed to store file {}", objectKey, e);
            throw new IllegalStateException("Failed to store file", e);
        }
    }

    @Override
    public Resource loadAsResource(String objectKey) {
        Path path = resolveSafePath(objectKey);
        try {
            Resource resource = new UrlResource(path.toUri());
            if (resource.exists() && resource.isReadable()) {
                return resource;
            }
            throw new IllegalArgumentException("Could not read stored file: " + objectKey);
        } catch (MalformedURLException e) {
            throw new IllegalArgumentException("Invalid file path for objectKey: " + objectKey, e);
        }
    }

    @Override
    public void deleteFile(String objectKey) {
        Path path = resolveSafePath(objectKey);
        try {
            Files.deleteIfExists(path);
        } catch (IOException e) {
            log.warn("Could not delete file {}: {}", objectKey, e.getMessage());
        }
    }

    public Path loadFileAsPath(String objectKey) {
        return resolveSafePath(objectKey);
    }

    private Path resolveSafePath(String objectKey) {
        Path resolved = this.uploadLocation.resolve(objectKey).normalize();
        if (!resolved.startsWith(this.uploadLocation)) {
            throw new SecurityException("Invalid storage key path traversal attempt");
        }
        return resolved;
    }
}
