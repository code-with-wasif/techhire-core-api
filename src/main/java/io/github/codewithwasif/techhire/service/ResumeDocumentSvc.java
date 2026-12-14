package io.github.codewithwasif.techhire.service;

import io.github.codewithwasif.techhire.ai.parser.ResumeParser;
import io.github.codewithwasif.techhire.ai.service.ResumeVectorService;
import io.github.codewithwasif.techhire.dto.ResumeDocumentDto;
import io.github.codewithwasif.techhire.entity.ResumeDocumentEntity;
import io.github.codewithwasif.techhire.entity.UserEntity;
import io.github.codewithwasif.techhire.mapper.ResumeDocumentMapper;
import io.github.codewithwasif.techhire.repository.ResumeDocumentRepo;
import io.github.codewithwasif.techhire.utils.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.document.Document;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Transactional(readOnly = true)
@RequiredArgsConstructor
@Service
public class ResumeDocumentSvc {
    private final ResumeDocumentRepo resumeDocumentRepo;
    private final SecurityUtils securityUtils;
    private final ResumeDocumentMapper resumeDocumentMapper;
    private final FileStorageService fileStorageService;
    private final ResumeParser resumeParser;
    private final ResumeVectorService resumeVectorService;


    @Transactional
    public ResumeDocumentDto.ResumeUploadResponse uploadResume(ResumeDocumentDto.ResumeUploadRequest createRequest){
        UserEntity candidate = securityUtils.getCurrentUser();

        String storedFileName = fileStorageService.store(createRequest.file());

        ResumeDocumentEntity resumeDocument = resumeDocumentMapper.toEntity(createRequest, candidate,
                createRequest.file().getOriginalFilename(), storedFileName);

        ResumeDocumentEntity savedResumeDocument = resumeDocumentRepo.save(resumeDocument);

        if (createRequest.isSearchable()){
            List<Document> documentChunksList = resumeParser.process(fileStorageService.resolve(storedFileName));
            resumeVectorService.indexResumeChunks(savedResumeDocument, candidate, documentChunksList);
        }

        return resumeDocumentMapper.toResponse(savedResumeDocument);
    }

    public List<ResumeDocumentDto.ResumeUploadResponse> getResumes(){

        UserEntity candidate = securityUtils.getCurrentUser();
        long id = candidate.getId();

        List<ResumeDocumentEntity> resumeList = resumeDocumentRepo.getAllResumesById(id);
        return resumeDocumentMapper.toResponseList(resumeList);
    }

}
