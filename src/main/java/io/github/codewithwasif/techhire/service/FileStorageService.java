package io.github.codewithwasif.techhire.service;

import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.*;
import java.util.UUID;

@Service
@Slf4j
public class FileStorageService {

    @Value("${app.storage.resume-dir:./uploads/resumes}")
    private String storageDir;

    private Path rootLocation;

    @PostConstruct
    public void init() {
        try {
            this.rootLocation = Paths.get(storageDir).toAbsolutePath().normalize();

            if (!Files.exists(this.rootLocation)) {
                Files.createDirectories(this.rootLocation);
                log.info("Storage directory initialized at: {}", this.rootLocation);
            }

            if (!Files.isWritable(this.rootLocation)) {
                throw new IOException("Missing write permissions for: " + this.rootLocation);
            }
            if (!Files.isReadable(this.rootLocation)) {
                throw new IOException("Missing read permissions for: " + this.rootLocation);
            }
        } catch (IOException e) {
            log.error("Fatal: Failed to initialize file storage directory: {}", storageDir, e);
            throw new IllegalStateException("Could not initialize storage directory", e);
        }
    }

    public String store(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Cannot store an empty or null file.");
        }

        String contentType = file.getContentType();
        if (contentType == null || !contentType.equalsIgnoreCase("application/pdf")) {
            throw new IllegalArgumentException("Invalid file type: Expected application/pdf, got: " + contentType);
        }

        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null || !originalFilename.toLowerCase().endsWith(".pdf")) {
            throw new IllegalArgumentException("Only PDF documents are supported.");
        }

        try {
            String storedFileName = UUID.randomUUID() + ".pdf";
            Path destinationFile = this.rootLocation.resolve(storedFileName).normalize();

            if (!destinationFile.startsWith(this.rootLocation)) {
                throw new SecurityException("Cannot store file outside current storage directory.");
            }

            try (InputStream inputStream = file.getInputStream()) {
                Files.copy(inputStream, destinationFile, StandardCopyOption.REPLACE_EXISTING);
            }

            log.info("Stored file '{}' as unique filename '{}'", originalFilename, storedFileName);
            return storedFileName;

        } catch (IOException e) {
            log.error("Failed to store file on disk: {}", originalFilename, e);
            throw new RuntimeException("Failed to store file on disk", e);
        }
    }

    public Path resolve(String storedFileName) {
        if (storedFileName == null || storedFileName.isBlank()) {
            throw new IllegalArgumentException("Stored filename cannot be null or blank.");
        }

        Path resolvedPath = this.rootLocation.resolve(storedFileName).normalize();

        if (!resolvedPath.startsWith(this.rootLocation)) {
            throw new SecurityException("Access denied: File path outside root storage directory.");
        }

        return resolvedPath;
    }

    public boolean delete(String storedFileName) {
        try {
            Path targetPath = resolve(storedFileName);
            return Files.deleteIfExists(targetPath);
        } catch (IOException e) {
            log.error("Failed to delete file from disk: {}", storedFileName, e);
            throw new RuntimeException("Could not delete file from disk: " + storedFileName, e);
        }
    }

    public Path getRootLocation() {
        return this.rootLocation;
    }
}