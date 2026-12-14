package io.github.codewithwasif.techhire.ai.dto;


import java.util.List;

public record ResumeStructure(
        String summary,
        List<String> skills,
        List<ExperienceEntry> experiences,
        List<EducationEntry> education,
        List<ProjectEntry> projects
) {
    public record ExperienceEntry(
            String company,
            String role,
            String duration,
            String description
    ) {
    }

    public record EducationEntry(
            String institution,
            String degree,
            String year
    ) {
    }

    public record ProjectEntry(
            String title,
            String techStack,
            String description
    ) {
    }
}
