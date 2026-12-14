package io.github.codewithwasif.techhire.ai.service;


import io.github.codewithwasif.techhire.ai.entity.ResumeChunkEntity;
import io.github.codewithwasif.techhire.ai.repository.ResumeChunkRepo;
import io.github.codewithwasif.techhire.entity.ResumeDocumentEntity;
import io.github.codewithwasif.techhire.entity.UserEntity;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class ResumeVectorService {

    private final EmbeddingModel embeddingModel;
    private final ResumeChunkRepo chunkRepository;


    @Transactional
    public void indexResumeChunks(ResumeDocumentEntity resumeDocument, UserEntity developer, List<Document> parsedChunks) {

        if (parsedChunks == null || parsedChunks.isEmpty()) {
            log.warn("No chunks provided to index for resume ID: {}", resumeDocument.getId());
            return;
        }

        List<String> chunkTexts = parsedChunks.stream()
                .map(Document::getText)
                .toList();

        List<float[]> embeddings = embeddingModel.embed(chunkTexts);

        if (embeddings.size() != parsedChunks.size()) {
            throw new IllegalStateException(
                    "Embedding count mismatch. Expected " + parsedChunks.size() + ", got " + embeddings.size()
            );
        }

        List<ResumeChunkEntity> entitiesToPersist = new ArrayList<>(parsedChunks.size());

        for (int i = 0; i < parsedChunks.size(); i++) {
            Document doc = parsedChunks.get(i);
            float[] vector = embeddings.get(i);

            String section = (String) doc.getMetadata().getOrDefault("section", "GENERAL");

            ResumeChunkEntity chunkEntity = ResumeChunkEntity.builder()
                    .resumeDocument(resumeDocument)
                    .developer(developer)
                    .section(section)
                    .chunkIndex(i)
                    .content(doc.getText())
                    .embedding(vector)
                    .location(developer.getDeveloper_profile().getLocation())
                    .yearsOfExperience(developer.getDeveloper_profile().getYearsOfExperience())
                    .build();

            entitiesToPersist.add(chunkEntity);
        }

        chunkRepository.saveAll(entitiesToPersist);
    }

}