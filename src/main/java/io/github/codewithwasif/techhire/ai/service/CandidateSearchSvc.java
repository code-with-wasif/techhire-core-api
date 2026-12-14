package io.github.codewithwasif.techhire.ai.service;

import io.github.codewithwasif.techhire.ai.dto.CandidateSearchDto;
import io.github.codewithwasif.techhire.ai.dto.ResumeChunkDto;
import io.github.codewithwasif.techhire.ai.mapper.CandidateSearchMapper;
import io.github.codewithwasif.techhire.ai.repository.ResumeChunkRepo;
import io.github.codewithwasif.techhire.ai.utils.ReciprocalRankFusion;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class CandidateSearchSvc {

    private final EmbeddingModel embeddingModel;
    private final CandidateSearchMapper candidateSearchMapper;
    private final ResumeChunkRepo resumeChunkRepo;



    public List<CandidateSearchDto.CandidateSearchResponse> talentSearch(CandidateSearchDto.CandidateSearchRequest request) {

        CandidateSearchDto.StructureCandidateRequest queryToDto = candidateSearchMapper.queryToDto(request.query());

        float[] vector = embeddingModel.embed(request.query());
        String vectorStr = Arrays.toString(vector);

        List<ResumeChunkDto.RawChunkMatch> combinedResults =
                resumeChunkRepo.findHybridCandidates(vectorStr, request.query(),
                        queryToDto.location(), queryToDto.yearsOfExperience(), request.topK());

        List<ResumeChunkDto.RawChunkMatch> denseList = new ArrayList<>();
        List<ResumeChunkDto.RawChunkMatch> sparseList = new ArrayList<>();

        for (ResumeChunkDto.RawChunkMatch match : combinedResults) {
            if ("DENSE".equals(match.matchSource())) {
                denseList.add(match);
            } else {
                sparseList.add(match);
            }
        }

        List<ReciprocalRankFusion.ScoredResult<ResumeChunkDto.RawChunkMatch>> scoredResultList =
                ReciprocalRankFusion.fuse(denseList, sparseList, ResumeChunkDto.RawChunkMatch::id, request.topK());

        return mapToSearchResponses(scoredResultList);
    }



    private List<CandidateSearchDto.CandidateSearchResponse> mapToSearchResponses(
            List<ReciprocalRankFusion.ScoredResult<ResumeChunkDto.RawChunkMatch>> scoredResults
    ) {
        List<CandidateSearchDto.CandidateSearchResponse> responses = new ArrayList<>();

        for (ReciprocalRankFusion.ScoredResult<ResumeChunkDto.RawChunkMatch> scoredResult : scoredResults) {
            ResumeChunkDto.RawChunkMatch chunk = scoredResult.item();
            double rrfScore = scoredResult.rrfScore();

            CandidateSearchDto.CandidateSearchResponse response = new CandidateSearchDto.CandidateSearchResponse(
                    chunk.id(),
                    chunk.developerId(),
                    chunk.chunkText(),
                    chunk.section(),
                    rrfScore
            );

            responses.add(response);
        }

        return responses;
    }
}