package io.github.codewithwasif.techhire.ai.repository;

import io.github.codewithwasif.techhire.ai.dto.ResumeChunkDto;
import io.github.codewithwasif.techhire.ai.entity.ResumeChunkEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface ResumeChunkRepo extends JpaRepository<ResumeChunkEntity, UUID> {

    @Query(value = """
        (
            SELECT id, developer_id, chunk_text, section,
                   (1 - (embedding <=> :queryVector::vector)) AS similarity,
                   'DENSE' AS match_source
            FROM resume_chunks
            WHERE (:location IS NULL OR location = :location)
              AND (:minExp IS NULL OR years_of_experience >= :minExp)
            ORDER BY embedding <=> :queryVector::vector
            LIMIT :candidateLimit
        )
        UNION ALL
        (
            SELECT id, developer_id, chunk_text, section,
                   0.0 AS similarity,
                   'SPARSE' AS match_source
            FROM resume_chunks
            WHERE text_search_tsv @@ plainto_tsquery('english', :keywords)
              AND (:location IS NULL OR location = :location)
              AND (:minExp IS NULL OR years_of_experience >= :minExp)
            ORDER BY ts_rank_cd(text_search_tsv, plainto_tsquery('english', :keywords)) DESC
            LIMIT :candidateLimit
        )
    """, nativeQuery = true)
    List<ResumeChunkDto.RawChunkMatch> findHybridCandidates(
            @Param("queryVector") String queryVector,
            @Param("keywords") String keywords,
            @Param("location") String location,
            @Param("minExp") Float minExp,
            @Param("candidateLimit") int candidateLimit
    );

}
