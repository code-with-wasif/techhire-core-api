package io.github.codewithwasif.techhire.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;


public final class ResumeDocumentDto {

    public record ResumeUploadRequest(
            @NotNull(message = "Resume PDF file is required")
            MultipartFile file,

            boolean isSearchable
    ) {}

    @Builder
    public record ResumeUploadResponse(
            Long documentId,
            String fileName,
            boolean isSearchable,
            LocalDateTime uploadedAt
    ) {}

    @Builder
    public record EmployerResumeResponse(
            @NotBlank String fullName,
            @NotBlank String professionalTitle,
            @NotBlank String skills,
            @NotBlank String portfolioUrl,
            @NotBlank String bio
    ) {}

}
