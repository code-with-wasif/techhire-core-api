package io.github.codewithwasif.techhire.ai.entity;


import io.github.codewithwasif.techhire.entity.ResumeDocumentEntity;
import io.github.codewithwasif.techhire.entity.UserEntity;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.Array;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;
import org.hibernate.type.SqlTypes;

import java.util.UUID;

@Entity
@Table(
        name = "resume_chunks",
        indexes = {
                @Index(name = "idx_chunk_resume_id", columnList = "resume_id"),
                @Index(name = "idx_chunk_developer_id", columnList = "developer_id"),
                @Index(name = "idx_chunk_section", columnList = "section")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ResumeChunkEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "resume_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private ResumeDocumentEntity resumeDocument;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "developer_id", nullable = false)
    private UserEntity developer;

    @Column(nullable = false, length = 50)
    private String section;

    @Column(nullable = false, length = 50)
    private String location;

    @Column(nullable = false, length = 2)
    private float yearsOfExperience;

    @Column(nullable = false)
    private Integer chunkIndex;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    @JdbcTypeCode(SqlTypes.VECTOR)
    @Array(length = 1536)
    @Column(columnDefinition = "vector(1536)", nullable = false)
    private float[] embedding;
}