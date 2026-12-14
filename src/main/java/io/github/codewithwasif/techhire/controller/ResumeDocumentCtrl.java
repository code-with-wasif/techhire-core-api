package io.github.codewithwasif.techhire.controller;

import io.github.codewithwasif.techhire.dto.ResumeDocumentDto;
import io.github.codewithwasif.techhire.service.ResumeDocumentSvc;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/dev")
@Tag(
        name = "Upload Resume",
        description = "Endpoint for developers to create resume for the job.")
@RequiredArgsConstructor
public class ResumeDocumentCtrl {

    private final ResumeDocumentSvc resumeDocumentSvc;

    @Operation(
            summary = "Create the resume",
            description = "Allows an developer to create resume for the job")

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ResumeDocumentDto.ResumeUploadResponse> uploadResume(
            @ModelAttribute @Valid ResumeDocumentDto.ResumeUploadRequest request) {

        ResumeDocumentDto.ResumeUploadResponse response = resumeDocumentSvc.uploadResume(request);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @Operation(
            summary = "Get all the resumes",
            description = "Allows an developer to see all his resumes")
    @GetMapping("/get-resumes")
    public ResponseEntity<List<ResumeDocumentDto.ResumeUploadResponse>> getResumes() {
        List<ResumeDocumentDto.ResumeUploadResponse> resumes = resumeDocumentSvc.getResumes();
        return ResponseEntity.status(HttpStatus.OK).body(resumes);
    }
}
