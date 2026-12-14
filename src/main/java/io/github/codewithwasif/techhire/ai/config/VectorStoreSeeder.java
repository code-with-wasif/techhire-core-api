//package io.github.codewithwasif.techhire.ai.config;
//
//
//import org.springframework.ai.document.Document;
//import org.springframework.ai.vectorstore.VectorStore;
//import org.springframework.boot.CommandLineRunner;
//import org.springframework.context.annotation.Bean;
//import org.springframework.context.annotation.Configuration;
//
//import java.util.List;
//import java.util.Map;
//
//@Configuration
//public class VectorStoreSeeder {
//
//    @Bean
//    CommandLineRunner seedTestData(VectorStore vectorStore) {
//        return args -> {
//            List<Document> sampleData = List.of(
//                    // Developer 101 - Backend
//                    new Document(
//                            "Java 21, Spring Boot 3, Spring Security, Hibernate, PostgreSQL, Redis, Apache Kafka, Docker, Kubernetes.",
//                            Map.of("developer_id", 101L, "resume_id", 1L, "section", "SKILLS")
//                    ),
//                    new Document(
//                            "Senior Backend Developer at FintechCorp. Designed high-throughput payment transaction pipelines using Spring Boot and Apache Kafka, handling 15,000 RPS. Reduced DB load via Redis caching and optimized PostgreSQL queries.",
//                            Map.of("developer_id", 101L, "resume_id", 1L, "section", "EXPERIENCE")
//                    ),
//
//                    // Developer 102 - AI / Python
//                    new Document(
//                            "Python, FastAPI, PyTorch, LangChain, PostgreSQL, pgvector, Docker, OpenAI API, Retrieval-Augmented Generation (RAG).",
//                            Map.of("developer_id", 102L, "resume_id", 2L, "section", "SKILLS")
//                    ),
//                    new Document(
//                            "AI Solutions Engineer at DataFlow. Engineered end-to-end RAG systems for legal document discovery. Implemented hybrid search combining BM25 with pgvector embeddings, achieving 92% retrieval precision.",
//                            Map.of("developer_id", 102L, "resume_id", 2L, "section", "EXPERIENCE")
//                    ),
//
//                    // Developer 103 - Frontend
//                    new Document(
//                            "TypeScript, React 19, Next.js, Tailwind CSS, Redux Toolkit, Node.js, Express, Jest, GraphQL.",
//                            Map.of("developer_id", 103L, "resume_id", 3L, "section", "SKILLS")
//                    ),
//                    new Document(
//                            "Frontend Engineer at WebStudio. Spearheaded migration of legacy dashboard to Next.js and Tailwind CSS. Built reusable UI components and integrated REST APIs.",
//                            Map.of("developer_id", 103L, "resume_id", 3L, "section", "EXPERIENCE")
//                    )
//            );
//
//            vectorStore.accept(sampleData);
//        };
//    }
//}
