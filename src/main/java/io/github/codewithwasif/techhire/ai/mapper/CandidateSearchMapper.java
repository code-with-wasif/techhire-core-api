package io.github.codewithwasif.techhire.ai.mapper;

import io.github.codewithwasif.techhire.ai.dto.CandidateSearchDto;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CandidateSearchMapper {

    private final ChatClient chatClient;

    private static final String SYSTEM_PROMPT = """
        You are a precise, deterministic query parsing engine for a technical hiring platform.
        Your sole job is to extract structured filtering parameters from the employer's natural language search query into the provided schema.

        EXTRACTION RULES:
        1. NULL ON ABSENCE: If a criterion is not explicitly stated in the query, return null for that field. Never infer or populate default values.
        2. location: Extract the clean city or country name (strip words like "in", "near"). Return null if absent.
        3. isRemote:
           - true: if query explicitly mentions remote / WFH / distributed.
           - false: if query explicitly says on-site / in-office / non-remote.
           - null: if remote preference is omitted.
        4. yearsOfExperience:
           - Extract the minimum required years as a number (e.g., "4+ years" -> 4, "entry-level" -> 0).
           - Return null if no numeric duration or entry-level tag is specified. Do NOT guess numbers for generic terms like "Senior".
        """;



    public CandidateSearchDto.StructureCandidateRequest queryToDto(String query) {
        if (query == null || query.isBlank()) {
            return new CandidateSearchDto.StructureCandidateRequest(null, null, null);
        }

        return chatClient.prompt()
                .system(SYSTEM_PROMPT)
                .user(u -> u.text("Extract search filters from this query:\n<query>{query}</query>")
                        .param("query", query.trim()))
                .call()
                .entity(CandidateSearchDto.StructureCandidateRequest.class);
    }
}
