package io.github.codewithwasif.techhire.mapper;

import io.github.codewithwasif.techhire.dto.JobApplyDto;
import io.github.codewithwasif.techhire.dto.JobPostDto;
import io.github.codewithwasif.techhire.dto.ResumeDocumentDto;
import io.github.codewithwasif.techhire.entity.JobApplyEntity;
import io.github.codewithwasif.techhire.entity.JobPostEntity;
import io.github.codewithwasif.techhire.entity.ResumeDocumentEntity;
import io.github.codewithwasif.techhire.entity.UserEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class JobPostMapper {

    public JobPostEntity toEntity(JobPostDto.CreateJobPostRequest createRequest, UserEntity employer, float[] embedding) {
        if (createRequest == null) return null;

        return JobPostEntity.builder().title(createRequest.title())
                .companyName(createRequest.companyName())
                .description(createRequest.description())
                .minSalary(createRequest.minSalary())
                .maxSalary(createRequest.maxSalary())
                .techStack(createRequest.techStack())
                .status(createRequest.status())
                .employerDetails(employer)
                .embedding(embedding)
                .build();
    }

    public JobPostDto.JobPostResponse toResponse(JobPostEntity jobPostEntity) {
        if (jobPostEntity == null) return null;

        return JobPostDto.JobPostResponse.builder()
                .id(jobPostEntity.getId())
                .title(jobPostEntity.getTitle())
                .companyName(jobPostEntity.getCompanyName())
                .description(jobPostEntity.getDescription())
                .minSalary(jobPostEntity.getMinSalary())
                .maxSalary(jobPostEntity.getMaxSalary())
                .techStack(jobPostEntity.getTechStack())
                .status(jobPostEntity.getStatus())
                .createdAt(jobPostEntity.getCreatedAt())
                .updatedAt(jobPostEntity.getUpdatedAt())
                .build();
    }

    public List<JobPostDto.JobPostResponse> toGetAllPosts(List<JobPostEntity> allJobsById) {
        if (allJobsById == null || allJobsById.isEmpty()) {
            return Collections.emptyList();
        }

        List<JobPostDto.JobPostResponse> jobPostDto = new ArrayList<>();

        for (JobPostEntity jobPostEntity : allJobsById) {
            if (jobPostEntity == null) continue;
            jobPostDto.add(toResponse(jobPostEntity));
        }
        return jobPostDto;
    }

    public void updateEntityFromDto(JobPostDto.UpdateJobPostRequest request, JobPostEntity entity) {
        if (request == null || entity == null) {
            return;
        }

        if (StringUtils.hasText(request.title())) {
            entity.setTitle(request.title());
        }
        if (StringUtils.hasText(request.companyName())) {
            entity.setCompanyName(request.companyName());
        }
        if (StringUtils.hasText(request.description())) {
            entity.setDescription(request.description());
        }
        if (request.minSalary() != null && request.minSalary() >= 0) {
            entity.setMinSalary(request.minSalary());
        }
        if (request.maxSalary() != null && request.maxSalary() >= 0) {
            entity.setMaxSalary(request.maxSalary());
        }
        if (request.techStack() != null && !request.techStack().isEmpty()) {
            entity.setTechStack(request.techStack());
        }
        if (StringUtils.hasText(request.status())) {
            entity.setStatus(request.status());
        }
    }

    public void updateEntityFromDto(JobPostDto.UpdateJobPostRequest request, JobPostEntity entity, float[] embedding) {
        if (request == null || entity == null) {
            return;
        }
        updateEntityFromDto(request, entity);
        entity.setEmbedding(embedding);
    }



//    public List<JobPostDto.ApplicantReviewResponse> toApplicantReviewResponse(List<JobApplyEntity> applicants, Map<Long, ResumeDocumentEntity> resumes) {
//        if (applicants == null || applicants.isEmpty()) {
//            return Collections.emptyList();
//        }
//
//        List<JobPostDto.ApplicantReviewResponse> applicantReviewResponses = new ArrayList<>();
//
//        for (JobApplyEntity applyDto : applicants) {
//            if (applyDto == null) continue;
//
//            ResumeDocumentEntity resumeDocumentEntity = resumes != null ? resumes.get(applyDto.getResumeId()) : null;
//
//            ResumeDocumentDto.EmployerResumeResponse resumeDto = resumeDocumentEntity != null ? ResumeDocumentDto.EmployerResumeResponse.builder()
//                    .fullName(resumeDocumentEntity.getFullName())
//                    .professionalTitle(resumeDocumentEntity.getProfessionalTitle())
//                    .skills(resumeDocumentEntity.getSkills())
//                    .portfolioUrl(resumeDocumentEntity.getPortfolioUrl())
//                    .bio(resumeDocumentEntity.getBio())
//                    .build() : null;
//
//            JobApplyDto.EmployerResponse applicantsDto = JobApplyDto.EmployerResponse.builder()
//                    .coverLetterMessage(applyDto.getCoverLetterMessage())
//                    .build();
//
//            JobPostDto.ApplicantReviewResponse response = new JobPostDto.ApplicantReviewResponse(applicantsDto, resumeDto);
//            applicantReviewResponses.add(response);
//        }
//        return applicantReviewResponses;
//    }

    public List<JobPostDto.ShowAllPostsResponse> toShowAllPostsResponse(List<JobPostEntity> employerEntities) {
        if (employerEntities == null || employerEntities.isEmpty()) {
            return Collections.emptyList();
        }

        List<JobPostDto.ShowAllPostsResponse> result = new ArrayList<>();

        for (JobPostEntity all : employerEntities) {
            if (all == null) continue;

            JobPostDto.ShowAllPostsResponse build = JobPostDto.ShowAllPostsResponse.builder()
                    .id(all.getId())
                    .title(all.getTitle())
                    .companyName(all.getCompanyName())
                    .description(all.getDescription())
                    .minSalary(all.getMinSalary())
                    .maxSalary(all.getMaxSalary())
                    .techStack(all.getTechStack())
                    .status(all.getStatus())
                    .createdAt(all.getCreatedAt())
                    .build();

            result.add(build);
        }
        return result;
    }

    public List<JobPostDto.ShowAllPostsResponse> toShowAllRecommendedPostsResponse(List<JobPostDto.RecommendedPosts> recommendedPosts) {
        if (recommendedPosts == null || recommendedPosts.isEmpty()) {
            return Collections.emptyList();
        }

        List<JobPostDto.ShowAllPostsResponse> result = new ArrayList<>();

        for (JobPostDto.RecommendedPosts all : recommendedPosts) {
            if (all == null) continue;

            JobPostDto.ShowAllPostsResponse build = JobPostDto.ShowAllPostsResponse.builder()
                    .id(all.id())
                    .title(all.title())
                    .companyName(all.companyName())
                    .description(all.description())
                    .minSalary(all.minSalary())
                    .maxSalary(all.maxSalary())
                    .techStack(all.techStack())
                    .status(all.status())
                    .createdAt(all.createdAt())
                    .build();

            result.add(build);
        }
        return result;
    }

    public JobPostDto.RecommendedPosts toRecommendedPosts(JobPostEntity jobPost, Double similarity) {

            return JobPostDto.RecommendedPosts.builder()
                    .id(jobPost.getId())
                    .title(jobPost.getTitle())
                    .companyName(jobPost.getCompanyName())
                    .description(jobPost.getDescription())
                    .minSalary(jobPost.getMinSalary())
                    .maxSalary(jobPost.getMaxSalary())
                    .techStack(jobPost.getTechStack())
                    .status(jobPost.getStatus())
                    .createdAt(jobPost.getCreatedAt())
                    .similarity(similarity)
                    .build();
    }
}