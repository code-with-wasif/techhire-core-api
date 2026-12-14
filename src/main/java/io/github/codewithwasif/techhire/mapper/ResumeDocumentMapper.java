package io.github.codewithwasif.techhire.mapper;

import io.github.codewithwasif.techhire.dto.ResumeDocumentDto;
import io.github.codewithwasif.techhire.entity.ResumeDocumentEntity;
import io.github.codewithwasif.techhire.entity.UserEntity;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Component
public class ResumeDocumentMapper {

    public ResumeDocumentEntity toEntity(ResumeDocumentDto.ResumeUploadRequest createRequest,
                                         UserEntity candidate,
                                         String originalFilename, String storedFileName){
        if (createRequest == null) return null;
        return ResumeDocumentEntity.builder()
                .filePath(storedFileName)
                .originalFileName(originalFilename)
                .isSearchable(createRequest.isSearchable())
                .candidateDetails(candidate)
                .build();
    }

    public ResumeDocumentDto.ResumeUploadResponse toResponse(ResumeDocumentEntity resume){
        if (resume == null) return null;
        return ResumeDocumentDto.ResumeUploadResponse.builder()
                .documentId(resume.getId())
                .fileName(resume.getOriginalFileName()).
                isSearchable(resume.isSearchable())
                .uploadedAt(resume.getCreatedAt())
                .build();
    }

    public List<ResumeDocumentDto.ResumeUploadResponse> toResponseList(List<ResumeDocumentEntity> resumeList){
        if (resumeList == null || resumeList.isEmpty()) {
            return Collections.emptyList();
        }

        List<ResumeDocumentDto.ResumeUploadResponse> responseList = new ArrayList<>();

        for (ResumeDocumentEntity resume : resumeList) {
            responseList.add(toResponse(resume));
        }
        return responseList;
    }

}
