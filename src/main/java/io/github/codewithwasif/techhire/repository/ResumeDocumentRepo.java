package io.github.codewithwasif.techhire.repository;

import io.github.codewithwasif.techhire.entity.ResumeDocumentEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ResumeDocumentRepo extends JpaRepository<ResumeDocumentEntity, Long> {
    @Query(value = "SELECT * FROM resumes WHERE candidate_id = :id", nativeQuery = true)
    List<ResumeDocumentEntity> getAllResumesById(@Param("id") Long id);
}
