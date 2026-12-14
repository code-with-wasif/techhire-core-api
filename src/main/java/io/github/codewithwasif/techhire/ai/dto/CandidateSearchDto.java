package io.github.codewithwasif.techhire.ai.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Builder;


public final class CandidateSearchDto {


    public record CandidateSearchRequest(
            @NotBlank(message = "Search query must not be blank")
            @Size(min = 3, max = 500, message = "Query must be between 3 and 500 characters")
            String query,

            String section,

            Integer topK,

            Double threshold
    ) {
        public CandidateSearchRequest {
            if (topK == null || topK <= 0) topK = 10;
            if (threshold == null) threshold = 0.65;
        }
    }

    @Builder
    public record CandidateSearchResponse(
            Long chunkId,
            Long developerId,
            String chunkText,
            String section,
            double score
    ) {}

    public record StructureCandidateRequest(
            String location,
            Boolean isRemote,
            Float yearsOfExperience
    ) {}
}
