package io.github.codewithwasif.techhire.ai.parser;


import io.github.codewithwasif.techhire.ai.dto.ResumeStructure;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.document.Document;
import org.springframework.ai.reader.pdf.PagePdfDocumentReader;
import org.springframework.ai.reader.pdf.config.PdfDocumentReaderConfig;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.core.io.FileSystemResource;
import org.springframework.stereotype.Component;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.stream.Collectors;

@Component
@Slf4j
public class ResumeParser {

    private final ChatClient chatClient;
    private final TokenTextSplitter fallbackSplitter;

    private static final String ATS_SYSTEM_PROMPT = """
        You are an enterprise Applicant Tracking System (ATS) extraction engine.
        Your sole task is to extract resume data from the supplied text into the strictly defined JSON schema.

        CRITICAL CONSTRAINTS:
        1. STRICT FACTUAL ACCURACY: Extract ONLY facts explicitly stated in the input text. Do NOT fabricate, assume, or infer job titles, dates, metrics, companies, or skills.
        2. SECTION NORMALIZATION: Map non-standard headings accurately:
           - 'Toolbox', 'Core Competencies', 'Technologies', 'Technical Stack' -> skills.
           - 'Career History', 'Professional Background', 'Where I Worked', 'Employment' -> experiences.
           - 'Academics', 'Qualifications', 'Degrees' -> education.
           - 'Key Works', 'Open Source', 'Personal Endeavors' -> projects.
        3. ABSENT DATA: If a candidate completely omits a section (e.g., has no projects or summary), return an empty list or null for that field. Never generate placeholder data.
        4. TEXT NORMALIZATION: Strip decorative symbols (bullets, arrows, emojis) and clean up irregular line breaks.
        """;

    public ResumeParser(ChatClient.Builder chatClientBuilder) {
        this.chatClient = chatClientBuilder.build();
        this.fallbackSplitter = new TokenTextSplitter(400, 60, 5, 1000, true);
    }


    public List<Document> process(Path filePath) {
        validateFile(filePath);

        String rawResumeText = extractPdfText(filePath);
        if (rawResumeText.isBlank() || rawResumeText.length() < 50) {
            log.error("Scanned or empty document detected at: {}", filePath);
            throw new IllegalArgumentException(
                    "Unable to extract readable text. Scanned image-based PDFs without OCR are not supported."
            );
        }

        log.info("Dispatching resume text to LLM for structured ATS parsing: {}", filePath.getFileName());
        ResumeStructure structure = chatClient.prompt()
                .system(ATS_SYSTEM_PROMPT)
                .user(u -> u.text("Extract the structured resume data from the following raw text:\n\n{text}")
                        .param("text", rawResumeText))
                .call()
                .entity(ResumeStructure.class);

        if (structure == null) {
            throw new IllegalStateException("LLM structured output returned null for file: " + filePath.getFileName());
        }

        List<Document> semanticDocuments = convertStructureToDocuments(structure);
        if (semanticDocuments.isEmpty()) {
            throw new IllegalStateException("Extraction produced zero valid sections for file: " + filePath.getFileName());
        }

        List<Document> finalChunks = fallbackSplitter.apply(semanticDocuments);

        log.info("Successfully produced {} vector-ready chunks from '{}'",
                finalChunks.size(), filePath.getFileName());

        return finalChunks;
    }

    private void validateFile(Path filePath) {
        if (filePath == null || !Files.exists(filePath)) {
            throw new IllegalArgumentException("PDF file does not exist at specified path: " + filePath);
        }
        if (!Files.isReadable(filePath)) {
            throw new SecurityException("Application lacks read permissions for file: " + filePath);
        }
    }

    private String extractPdfText(Path filePath) {
        PdfDocumentReaderConfig config = PdfDocumentReaderConfig.builder()
                .withPageTopMargin(0)
                .withPageBottomMargin(0)
                .build();

        PagePdfDocumentReader reader = new PagePdfDocumentReader(new FileSystemResource(filePath), config);
        List<Document> pages = reader.read();

        if (pages == null || pages.isEmpty()) {
            return "";
        }

        return pages.stream()
                .map(Document::getText)
                .filter(Objects::nonNull)
                .collect(Collectors.joining("\n"));
    }

    private List<Document> convertStructureToDocuments(ResumeStructure data) {
        List<Document> docs = new ArrayList<>();

        if (data.summary() != null && !data.summary().isBlank()) {
            docs.add(new Document(
                    data.summary().trim(),
                    Map.of("section", "SUMMARY")
            ));
        }

        if (data.skills() != null && !data.skills().isEmpty()) {
            String skillsContent = "Technical Skills: " + String.join(", ", data.skills());
            docs.add(new Document(
                    skillsContent,
                    Map.of("section", "SKILLS")
            ));
        }

        if (data.experiences() != null) {
            for (var exp : data.experiences()) {
                if (exp == null) continue;
                String role = defaultIfBlank(exp.role(), "Role Not Specified");
                String company = defaultIfBlank(exp.company(), "Unknown Organization");
                String duration = defaultIfBlank(exp.duration(), "");
                String description = defaultIfBlank(exp.description(), "");

                String content = String.format("Role: %s at %s (%s)\n%s", role, company, duration, description).trim();

                Map<String, Object> metadata = new HashMap<>();
                metadata.put("section", "EXPERIENCE");
                metadata.put("company", company);
                metadata.put("role", role);

                docs.add(new Document(content, metadata));
            }
        }

        if (data.projects() != null) {
            for (var proj : data.projects()) {
                if (proj == null) continue;
                String title = defaultIfBlank(proj.title(), "Project");
                String stack = defaultIfBlank(proj.techStack(), "");
                String desc = defaultIfBlank(proj.description(), "");

                String content = String.format("Project: %s\nTechnologies Used: %s\nDescription: %s", title, stack, desc).trim();

                Map<String, Object> metadata = new HashMap<>();
                metadata.put("section", "PROJECTS");
                metadata.put("project_title", title);

                docs.add(new Document(content, metadata));
            }
        }

        if (data.education() != null && !data.education().isEmpty()) {
            StringBuilder eduBuilder = new StringBuilder("Education History:\n");
            for (var edu : data.education()) {
                if (edu == null) continue;
                eduBuilder.append(String.format("- %s, %s (%s)\n",
                        defaultIfBlank(edu.degree(), "Degree"),
                        defaultIfBlank(edu.institution(), "Institution"),
                        defaultIfBlank(edu.year(), "N/A")));
            }
            docs.add(new Document(
                    eduBuilder.toString().trim(),
                    Map.of("section", "EDUCATION")
            ));
        }

        return docs;
    }

    private String defaultIfBlank(String value, String fallback) {
        return (value == null || value.isBlank()) ? fallback : value.trim();
    }
}
