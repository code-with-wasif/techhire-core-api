package io.github.codewithwasif.techhire.ai.controller;

import io.github.codewithwasif.techhire.ai.dto.CandidateSearchDto;
import io.github.codewithwasif.techhire.ai.service.CandidateSearchSvc;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RequiredArgsConstructor
@RestController
@RequestMapping("/employer")
public class CandidateSearchCtrl {

    private final CandidateSearchSvc candidateSearchSvc;

    @PostMapping("/talent")
    public ResponseEntity<List<CandidateSearchDto.CandidateSearchResponse>> talentSearch(CandidateSearchDto.CandidateSearchRequest request){
        List<CandidateSearchDto.CandidateSearchResponse> candidateSearchResponse
                = candidateSearchSvc.talentSearch(request);

        return ResponseEntity.ok(candidateSearchResponse);
    }
}
