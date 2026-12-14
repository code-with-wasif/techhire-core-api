package io.github.codewithwasif.techhire.ai.dto;

public final class ResumeChunkDto {

    public record RawChunkMatch(
            Long id,
            Long developerId,
            String chunkText,
            String section,
            Double similarity,
            String matchSource
    ) {}

}
