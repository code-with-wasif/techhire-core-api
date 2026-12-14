package io.github.codewithwasif.techhire.ai.config;


import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import io.github.codewithwasif.techhire.dto.ResumeDocumentDto;
import io.github.codewithwasif.techhire.entity.DeveloperProfileEntity;
import io.github.codewithwasif.techhire.entity.UserEntity;
import io.github.codewithwasif.techhire.enums.WorkTypes;
import io.github.codewithwasif.techhire.repository.DeveloperProfileRepo;
import io.github.codewithwasif.techhire.repository.ResumeDocumentRepo;
import io.github.codewithwasif.techhire.repository.UserRepo;
import io.github.codewithwasif.techhire.service.ResumeDocumentSvc;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

@Component
@Slf4j
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.seeder.enabled", havingValue = "true", matchIfMissing = true)
public class ResumeDataSeeder implements CommandLineRunner {

    private final UserRepo userRepo;
    private final DeveloperProfileRepo developerProfileRepo;
    private final ResumeDocumentRepo resumeDocumentRepo;
    private final ResumeDocumentSvc resumeDocumentSvc;

    @Override
    public void run(String... args) {
        if (resumeDocumentRepo.count() >= 50) {
            log.info("Database already has {} resumes. Skipping seeding.", resumeDocumentRepo.count());
            return;
        }

        List<Object[]> rawDevelopers = buildRawDeveloperData();
        log.info("Seeding {} unique users, developer profiles, and PDF resumes...", rawDevelopers.size());

        int seededCount = 0;

        for (Object[] row : rawDevelopers) {
            String fullName = (String) row[0];
            String userName = (String) row[1];
            String email = (String) row[2];
            String headline = (String) row[3];
            String location = (String) row[4];
            float yearsOfExperience = (float) row[5];
            WorkTypes workPreferences = (WorkTypes) row[6];
            @SuppressWarnings("unchecked")
            List<String> skills = (List<String>) row[7];
            String summary = (String) row[8];
            String experienceSection = (String) row[9];
            String projectsSection = (String) row[10];
            String educationSection = (String) row[11];

            try {
                // 1. Create and save unique UserEntity via UserRepo
                UserEntity user = new UserEntity();
                user.setUserName(userName);
                user.setEmail(email);
                user.setPassword("$2a$10$7EqJtq98hPqEX7fNZaFWoOhi5L2s8z9L8Y1r9p7m0X2k3B4n5V6w.");
                user.setRoles(new ArrayList<>(List.of("ROLE_DEVELOPER")));
                UserEntity savedUser = userRepo.save(user);

                // 2. Create and save unique DeveloperProfileEntity linked to savedUser
                DeveloperProfileEntity profile = new DeveloperProfileEntity();
                profile.setFullName(fullName);
                profile.setHeadline(headline);
                profile.setSkills(new ArrayList<>(skills));
                profile.setWorkPreferences(workPreferences);
                profile.setYearsOfExperience(yearsOfExperience);
                profile.setSummary(summary);
                profile.setLocation(location);
                profile.setDeveloperDetails(savedUser);
                developerProfileRepo.save(profile);

                // 3. Generate unique PDF bytes in memory
                byte[] pdfBytes = renderResumePdf(
                        fullName, headline, location, yearsOfExperience, workPreferences.name(),
                        summary, skills, experienceSection, projectsSection, educationSection
                );

                String pdfFileName = userName + "_resume.pdf";
                MultipartFile rawMultipartFile = new MultipartFile() {
                    @Override public String getName() { return "file"; }
                    @Override public String getOriginalFilename() { return pdfFileName; }
                    @Override public String getContentType() { return "application/pdf"; }
                    @Override public boolean isEmpty() { return pdfBytes.length == 0; }
                    @Override public long getSize() { return pdfBytes.length; }
                    @Override public byte[] getBytes() { return pdfBytes; }
                    @Override public InputStream getInputStream() { return new ByteArrayInputStream(pdfBytes); }
                    @Override public void transferTo(File dest) throws IOException {
                        try (FileOutputStream fos = new FileOutputStream(dest)) {
                            fos.write(pdfBytes);
                        }
                    }
                };

                // 4. Authenticate current user in SecurityContext and call ResumeDocumentSvc directly
                // (If your SecurityUtils looks up by userName instead of email, pass savedUser.getUserName())
                SecurityContextHolder.getContext().setAuthentication(
                        new UsernamePasswordAuthenticationToken(
                                savedUser.getUserName(),
                                null,
                                List.of(new SimpleGrantedAuthority("ROLE_DEVELOPER"))
                        )
                );

                resumeDocumentSvc.uploadResume(new ResumeDocumentDto.ResumeUploadRequest(rawMultipartFile, true));

                seededCount++;
                log.info("Seeded [{}/50] -> {} | {} | {} yrs | {}",
                        seededCount, fullName, location, yearsOfExperience, headline);

            } catch (Exception e) {
                log.error("Failed to seed developer {}: {}", fullName, e.getMessage(), e);
            } finally {
                SecurityContextHolder.clearContext();
            }
        }

        log.info("Completed seeding {} developers with profiles and indexed resumes.", seededCount);
    }

    private byte[] renderResumePdf(
            String fullName,
            String headline,
            String location,
            float yearsExp,
            String workPref,
            String summary,
            List<String> skills,
            String experienceSection,
            String projectsSection,
            String educationSection
    ) throws IOException {
        try (PDDocument doc = new PDDocument()) {
            PDPage page = new PDPage();
            doc.addPage(page);

            PDType1Font fontBold = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
            PDType1Font fontRegular = new PDType1Font(Standard14Fonts.FontName.HELVETICA);

            PDPageContentStream cs = new PDPageContentStream(doc, page);
            float y = 750f;
            float margin = 45f;

            // Header
            cs.beginText();
            cs.setFont(fontBold, 14);
            cs.newLineAtOffset(margin, y);
            cs.showText(fullName + " - " + headline);
            cs.endText();
            y -= 18f;

            cs.beginText();
            cs.setFont(fontRegular, 9.5f);
            cs.newLineAtOffset(margin, y);
            cs.showText("Location: " + location + " | Experience: " + yearsExp + " Years | Work Preference: " + workPref);
            cs.endText();
            y -= 24f;

            // Sections
            String[][] sections = new String[][]{
                    {"PROFESSIONAL SUMMARY", summary},
                    {"TECHNICAL SKILLS", String.join(", ", skills)},
                    {"WORK EXPERIENCE", experienceSection},
                    {"KEY PROJECTS", projectsSection},
                    {"EDUCATION", educationSection}
            };

            for (String[] sec : sections) {
                if (y < 90f) {
                    cs.close();
                    page = new PDPage();
                    doc.addPage(page);
                    cs = new PDPageContentStream(doc, page);
                    y = 750f;
                }

                cs.beginText();
                cs.setFont(fontBold, 11);
                cs.newLineAtOffset(margin, y);
                cs.showText(sec[0]);
                cs.endText();
                y -= 14f;

                for (String paragraph : sec[1].split("\n")) {
                    for (String line : wrapLine(paragraph, 92)) {
                        if (y < 55f) {
                            cs.close();
                            page = new PDPage();
                            doc.addPage(page);
                            cs = new PDPageContentStream(doc, page);
                            y = 750f;
                        }
                        cs.beginText();
                        cs.setFont(fontRegular, 9f);
                        cs.newLineAtOffset(margin, y);
                        cs.showText(line);
                        cs.endText();
                        y -= 12f;
                    }
                }
                y -= 10f;
            }

            cs.close();
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            doc.save(out);
            return out.toByteArray();
        }
    }

    private List<String> wrapLine(String text, int maxChars) {
        List<String> lines = new ArrayList<>();
        String[] words = text.trim().split("\\s+");
        StringBuilder current = new StringBuilder();
        for (String word : words) {
            if (current.length() + word.length() + 1 > maxChars) {
                lines.add(current.toString());
                current = new StringBuilder(word);
            } else {
                if (!current.isEmpty()) current.append(" ");
                current.append(word);
            }
        }
        if (!current.isEmpty()) lines.add(current.toString());
        return lines;
    }

    private List<Object[]> buildRawDeveloperData() {
        List<Object[]> data = new ArrayList<>();

        // 1 - 10: Java / Spring Boot / Distributed Systems / Kafka
        data.add(new Object[]{
                "Zubair Tariq", "zubair_tariq", "zubair.tariq@techhire.io",
                "Senior Distributed Systems & Java Engineer", "Lahore", 6.5f, WorkTypes.HYBRID,
                List.of("Java 21", "Spring Boot", "Apache Kafka", "PostgreSQL", "Redis", "Docker", "Kubernetes", "Debezium"),
                "Backend engineer specializing in high-throughput event-driven microservices, Saga distributed transactions, and PostgreSQL query optimization.",
                "Lead Backend Engineer at Systems Limited (2021 - Present): Architected order processing pipeline handling 18,000 events/sec using Apache Kafka and Spring Cloud Stream. Reduced P99 database latency by 45% using Redis caching.\nSoftware Engineer at NetSol Technologies (2018 - 2021): Built leasing core REST APIs with Spring Boot, Hibernate, and raw JDBC batch processing.",
                "Distributed Ledger CDC Sync (Java, Kafka, Debezium, PostgreSQL): Built Change Data Capture pipeline streaming PostgreSQL WAL commits to Elasticsearch in under 150ms.",
                "BS Computer Science - FAST-NUCES Lahore (2018)"
        });

        data.add(new Object[]{
                "Ayesha Siddiqua", "ayesha_siddiqua", "ayesha.siddiqua@techhire.io",
                "Staff Java Platform Architect", "Islamabad", 9.0f, WorkTypes.REMOTE,
                List.of("Java 21", "Spring Cloud", "Spring Security", "PostgreSQL", "Kafka", "Terraform", "Docker", "OAuth2"),
                "Staff backend architect with 9 years designing multi-tenant SaaS platforms, OAuth2 authorization servers, and zero-downtime monolith decompositions.",
                "Principal Architect at Afiniti (2020 - Present): Decomposed a legacy monolithic CRM into 14 domain-driven Spring Boot microservices with mTLS service mesh security.\nSenior Java Developer at Elixir Technologies (2015 - 2020): Designed multi-tenant PostgreSQL schema routing and automated Liquibase migrations.",
                "Multi-Tenant SaaS Provisioner (Spring Boot, PostgreSQL, Liquibase, AWS RDS): Automated isolated tenant database provisioning with dynamic HikariCP routing.",
                "MS Software Engineering - NUST Islamabad (2015)"
        });

        data.add(new Object[]{
                "Hamza Bilal", "hamza_bilal", "hamza.bilal@techhire.io",
                "Senior Java & FinTech Backend Engineer", "Karachi", 5.0f, WorkTypes.ON_SITE,
                List.of("Java 17", "Spring Boot", "Spring Data JPA", "PostgreSQL", "RabbitMQ", "Redis", "Docker"),
                "FinTech backend engineer experienced in payment gateway integrations, idempotent transaction processing, and Hibernate N+1 query elimination.",
                "Senior Software Engineer at 10Pearls (2021 - Present): Built interbank payment settlement API integrating Visa Direct and Meezan Bank rails with strict idempotency keys.\nBackend Developer at Avanza Solutions (2019 - 2021): Developed ATM switch reconciliation services using Spring Batch.",
                "Real-Time Payment Notification Hub (Spring Boot, RabbitMQ, WebSockets): Delivered instant transaction alerts to 300,000 concurrent mobile banking users.",
                "BS Computer Science - FAST Karachi (2019)"
        });

        data.add(new Object[]{
                "Mustafa Raza", "mustafa_raza", "mustafa.raza@techhire.io",
                "Reactive Java & Low-Latency Systems Specialist", "Lahore", 7.0f, WorkTypes.REMOTE,
                List.of("Java 21", "Spring WebFlux", "Project Reactor", "R2DBC", "Apache Kafka", "PostgreSQL", "Prometheus"),
                "Performance-focused backend specialist skilled in non-blocking reactive architectures, JVM garbage collection tuning, and high-frequency telemetry ingestion.",
                "Lead Systems Engineer at Motive (2020 - Present): Rewrote GPS telemetry ingestion service using Spring WebFlux and R2DBC, cutting cloud compute costs by 55% at 50k requests/sec.\nJava Engineer at Arbisoft (2017 - 2020): Tuned JVM G1GC pause times for real-time bidding APIs.",
                "CQRS Event Sourcing Engine (Java 21, Virtual Threads, Kafka): Built out-of-order fleet dispatch reconciliation engine with deterministic replay.",
                "BS Computer Engineering - GIKI (2017)"
        });

        data.add(new Object[]{
                "Bilal Farooq", "bilal_farooq", "bilal.farooq@techhire.io",
                "Java Spring Boot Backend Developer", "Faisalabad", 4.0f, WorkTypes.HYBRID,
                List.of("Java 17", "Spring Boot", "Hibernate", "PostgreSQL", "Flyway", "Redis", "Docker", "JUnit 5"),
                "Backend engineer proficient in REST API design, transactional database modeling, Flyway schema versioning, and containerized deployments.",
                "Software Engineer at Techlogix (2021 - Present): Engineered automated merchant payout reconciliation engine using Spring Batch and PostgreSQL pessimistic locking.\nJunior Java Developer at Softech Systems (2020 - 2021): Maintained inventory REST endpoints and wrote integration tests with Testcontainers.",
                "Flash-Sale Inventory Reservation API (Spring Boot, Redis, PostgreSQL): Handled 5,000 concurrent checkout stock locks without overselling.",
                "BS Computer Science - FAST Faisalabad (2020)"
        });

        data.add(new Object[]{
                "Usman Ghani", "usman_ghani", "usman.ghani@techhire.io",
                "Junior Java & Spring AI Backend Developer", "Gujranwala", 0.5f, WorkTypes.REMOTE,
                List.of("Java 21", "Spring Boot", "Spring AI", "PostgreSQL", "pgvector", "Docker", "Git", "REST APIs"),
                "Junior backend engineer with strong OOP and data structures foundation, building AI-integrated Spring Boot APIs with PostgreSQL and pgvector.",
                "Backend Engineering Intern at Gujranwala Software House (2025 - 2026): Developed REST controllers, DTO validation layers, and JUnit 5 unit tests for HR management modules.",
                "TechHire AI Talent Search API (Java 21, Spring Boot, Spring AI, pgvector): Built hybrid semantic and keyword resume search engine with Reciprocal Rank Fusion.",
                "BS Computer Science - University of the Punjab Gujranwala Campus (2026)"
        });

        data.add(new Object[]{
                "Fatima Noor", "fatima_noor", "fatima.noor@techhire.io",
                "Associate Java Software Engineer", "Lahore", 1.5f, WorkTypes.HYBRID,
                List.of("Java 17", "Spring Boot", "Spring Security", "MySQL", "PostgreSQL", "Hibernate", "Docker"),
                "Associate backend developer focused on clean layered architecture, JWT authentication flows, and relational database design.",
                "Associate Software Engineer at DevBatch (2024 - Present): Implemented role-based access control using Spring Security and built automated PDF invoice generators.",
                "University Course Registration Portal (Spring Boot, PostgreSQL, Docker): Built concurrency-safe seat enrollment service with email notifications.",
                "BS Information Technology - PUCIT Lahore (2024)"
        });

        data.add(new Object[]{
                "Daniyal Waseem", "daniyal_waseem", "daniyal.waseem@techhire.io",
                "Entry-Level Java Backend Engineer", "Rawalpindi", 0.0f, WorkTypes.REMOTE,
                List.of("Java", "Data Structures", "Algorithms", "Spring Boot", "PostgreSQL", "Git", "Docker"),
                "Fresh computer science graduate with 350+ solved algorithmic problems on LeetCode and hands-on Spring Boot backend capstone experience.",
                "Undergraduate Teaching Assistant at NUST (2025 - 2026): Mentored 120 first-year students in Java OOP, SOLID principles, and memory allocation.",
                "Smart Campus Routing & Cafeteria API (Spring Boot, PostGIS, Docker): Built shortest-path campus navigation backend and pre-order queue API.",
                "BS Computer Science - NUST Rawalpindi (2026)"
        });

        data.add(new Object[]{
                "Ibrahim Khalid", "ibrahim_khalid", "ibrahim.khalid@techhire.io",
                "Junior Backend Java Developer", "Islamabad", 2.0f, WorkTypes.ON_SITE,
                List.of("Java 17", "Spring Boot", "Spring Data JPA", "PostgreSQL", "Postman", "Maven", "Linux"),
                "Backend developer experienced in building third-party webhook integrations, scheduled background jobs, and OpenAPI documentation.",
                "Junior Software Engineer at Bentley Systems (2024 - Present): Maintained asset telemetry ingestion endpoints and migrated legacy XML configurations to Spring Boot.",
                "Automated Subscription Renewal Engine (Spring Boot, Quartz Scheduler, PostgreSQL): Handled recurring billing retries and dunning email alerts.",
                "BS Software Engineering - COMSATS Islamabad (2024)"
        });

        data.add(new Object[]{
                "Zainab Qasim", "zainab_qasim", "zainab.qasim@techhire.io",
                "Java Microservices Developer", "Karachi", 3.0f, WorkTypes.REMOTE,
                List.of("Java 21", "Spring Boot", "Spring Cloud Gateway", "PostgreSQL", "Kafka", "Docker", "Redis"),
                "Backend engineer experienced in API gateway routing, distributed rate limiting with Redis, and asynchronous event processing.",
                "Software Engineer at Contour Software (2023 - Present): Built centralized API gateway with token-bucket rate limiting and dynamic tenant routing.",
                "Logistics Shipment Tracker (Spring Boot, Kafka, PostgreSQL): Event-driven parcel milestone tracker serving 40,000 daily tracking queries.",
                "BS Computer Science - NED University Karachi (2023)"
        });

        // 11 - 18: Python / AI / RAG / Machine Learning / Computer Vision
        data.add(new Object[]{
                "Shahbaz Alam", "shahbaz_alam", "shahbaz.alam@techhire.io",
                "Lead AI & Enterprise RAG Architect", "Islamabad", 8.0f, WorkTypes.REMOTE,
                List.of("Python", "PyTorch", "LangChain", "FastAPI", "Qdrant", "pgvector", "PostgreSQL", "Docker", "vLLM"),
                "AI systems architect specializing in production Retrieval-Augmented Generation, cross-encoder reranking, LoRA fine-tuning, and low-latency LLM serving.",
                "Lead AI Engineer at Sarbex AI (2021 - Present): Engineered multi-stage hybrid RAG pipeline with HNSW vector search, BM25, and BGE reranking for legal contract auditing.\nSenior ML Scientist at Afiniti (2018 - 2021): Built real-time behavioral pairing models in Python and C++.",
                "Clinical Trial Evidence Extractor (Python, FastAPI, pgvector, Llama-3): Automated structured biomarker extraction from 50,000+ oncology research PDFs.",
                "PhD Artificial Intelligence - LUMS (2018)"
        });

        data.add(new Object[]{
                "Khurram Shahzad", "khurram_shahzad", "khurram.shahzad@techhire.io",
                "Senior MLOps & Inference Infrastructure Engineer", "Lahore", 5.5f, WorkTypes.HYBRID,
                List.of("Python", "FastAPI", "Triton Inference Server", "Kubernetes", "Docker", "MLflow", "AWS", "PyTorch"),
                "MLOps engineer focused on deploying high-throughput deep learning models, GPU autoscaling, and automated model drift monitoring.",
                "Senior ML Engineer at Arbisoft (2020 - Present): Deployed real-time fraud scoring inference pipeline serving 3,500 requests/sec under an 18ms P95 latency SLA.\nML Engineer at Tkxel (2019 - 2020): Built automated CI/CD training pipelines using MLflow and GitHub Actions.",
                "GPU Autoscaling Model Router (Python, FastAPI, Kubernetes, Triton): Dynamically batched inference requests to cut NVIDIA A10G GPU spend by 40%.",
                "MS Computer Science - FAST-NUCES Lahore (2019)"
        });

        data.add(new Object[]{
                "Maryam Javed", "maryam_javed", "maryam.javed@techhire.io",
                "Senior NLP & Document Intelligence Engineer", "Karachi", 4.5f, WorkTypes.REMOTE,
                List.of("Python", "HuggingFace", "spaCy", "FastAPI", "PostgreSQL", "OCR", "Tesseract", "Docker"),
                "NLP specialist building custom Named Entity Recognition models, OCR layout parsers, and semantic document classification pipelines.",
                "Senior Data Scientist at Daraz (2021 - Present): Built multilingual product catalog deduplication and attribute extraction models across 4 million listings.\nNLP Engineer at Folio3 (2020 - 2021): Built automated invoice OCR parsing API.",
                "Multi-Layout Resume Parser Engine (Python, LayoutLM, FastAPI): Extracted structured work history and entities from complex multi-column PDFs.",
                "BS Computer Science - IBA Karachi (2020)"
        });

        data.add(new Object[]{
                "Omer Farooq", "omer_farooq", "omer.farooq@techhire.io",
                "Computer Vision & Edge AI Engineer", "Islamabad", 6.0f, WorkTypes.ON_SITE,
                List.of("Python", "PyTorch", "OpenCV", "YOLOv8", "TensorRT", "C++", "Docker", "CUDA"),
                "Computer vision engineer experienced in real-time object detection, TensorRT quantization, and NVIDIA Jetson edge hardware deployment.",
                "Lead CV Engineer at National Center of AI (2019 - Present): Optimized YOLOv8 defect detection pipelines using FP16 TensorRT quantization for manufacturing lines.",
                "Highway ANPR Toll Analytics (Python, C++, TensorRT, OpenCV): Real-time license plate recognition system running at 60 FPS on edge cameras.",
                "MS Electrical Engineering - NUST Islamabad (2018)"
        });

        data.add(new Object[]{
                "Anum Tariq", "anum_tariq", "anum.tariq@techhire.io",
                "Python AI & FastAPI Backend Developer", "Lahore", 2.0f, WorkTypes.HYBRID,
                List.of("Python", "FastAPI", "OpenAI API", "PostgreSQL", "pgvector", "Redis", "Docker"),
                "Python backend engineer building LLM-powered workflow automations, async FastAPI microservices, and semantic search endpoints.",
                "AI Developer at TechVentures (2024 - Present): Built customer support ticket auto-triage and semantic knowledge base retrieval endpoints using FastAPI and pgvector.",
                "Policy Compliance Assistant (Python, FastAPI, PostgreSQL, pgvector): Grounded Q&A engine with citation verification for internal HR handbooks.",
                "BS Software Engineering - COMSATS Lahore (2024)"
        });

        data.add(new Object[]{
                "Sadia Mir", "sadia_mir", "sadia.mir@techhire.io",
                "Applied Machine Learning & Recommendation Engineer", "Lahore", 5.0f, WorkTypes.REMOTE,
                List.of("Python", "PyTorch", "Scikit-learn", "LightGBM", "Redis", "PostgreSQL", "Airflow"),
                "Machine learning engineer specializing in two-tower retrieval models, collaborative filtering, and real-time feature stores.",
                "ML Engineer at Dubizzle Labs (2021 - Present): Engineered personalized property and job recommendation ranking models improving click-through rate by 19%.",
                "Two-Tower Candidate-Job Matcher (PyTorch, Faiss, Redis): Learned dense dual-encoder embeddings matching candidate histories with job specs.",
                "MS Data Science - ITU Lahore (2021)"
        });

        data.add(new Object[]{
                "Waseem Akram", "waseem_akram", "waseem.akram@techhire.io",
                "Speech & Conversational AI Engineer", "Islamabad", 4.0f, WorkTypes.HYBRID,
                List.of("Python", "Whisper", "PyTorch", "FastAPI", "WebSockets", "Redis", "Docker"),
                "AI engineer focused on real-time streaming speech-to-text, voice activity detection, and low-latency conversational voice agents.",
                "AI Engineer at Nayatel (2022 - Present): Built Urdu and English call-center transcription and automated quality assurance scoring pipeline.",
                "Real-Time Streaming Voice Agent (Python, FastAPI, WebSockets, Whisper): Sub-600ms turn-taking voice assistant for automated appointment booking.",
                "BS Computer Science - FAST Islamabad (2022)"
        });

        data.add(new Object[]{
                "Hira Salman", "hira_salman", "hira.salman@techhire.io",
                "Junior Python & Data Science Developer", "Multan", 1.0f, WorkTypes.REMOTE,
                List.of("Python", "Pandas", "NumPy", "Scikit-learn", "FastAPI", "SQL", "Git"),
                "Junior data scientist with strong statistical modeling skills, data cleaning pipelines, and REST API deployment experience.",
                "Junior Data Analyst at Pak Elektron (2025 - Present): Built demand forecasting regression models and automated weekly inventory dashboards.",
                "Customer Churn Early Warning API (Python, LightGBM, FastAPI): Predicted telecom subscriber churn risk with 84% precision.",
                "BS Computer Science - BZU Multan (2025)"
        });

        // 19 - 26: DevOps / Cloud / Kubernetes / SRE
        data.add(new Object[]{
                "Taimoor Hassan", "taimoor_hassan", "taimoor.hassan@techhire.io",
                "Lead Cloud Infrastructure & Kubernetes Architect", "Karachi", 7.5f, WorkTypes.REMOTE,
                List.of("Kubernetes", "Terraform", "AWS", "Docker", "Helm", "ArgoCD", "Prometheus", "Grafana", "Linux"),
                "Principal DevOps architect designing multi-region AWS EKS clusters, GitOps continuous delivery pipelines, and infrastructure-as-code modules.",
                "Lead Cloud Architect at VentureDive (2020 - Present): Standardized ArgoCD GitOps deployments across 12 production Kubernetes clusters and cut AWS EC2 costs by 34%.\nDevOps Engineer at Gaditek (2018 - 2020): Migrated bare-metal Linux workloads to Terraform-managed AWS VPCs.",
                "Zero-Downtime Canary Deployment Controller (Kubernetes, Argo Rollouts, Prometheus): Automated progressive traffic shifting with instant metric-based rollback.",
                "BS Computer Science - FAST Karachi (2018)"
        });

        data.add(new Object[]{
                "Kamran Akram", "kamran_akram", "kamran.akram@techhire.io",
                "Senior Site Reliability Engineer (SRE)", "Lahore", 6.0f, WorkTypes.HYBRID,
                List.of("Linux", "Kubernetes", "PostgreSQL", "Patroni", "Ansible", "Datadog", "Python", "Bash"),
                "Site reliability engineer specialized in 99.99% high-availability database clusters, distributed tracing, and automated incident remediation.",
                "Senior SRE at Careem (2020 - Present): Managed multi-terabyte PostgreSQL Patroni clusters with automated failover and zero data loss during regional outages.",
                "Chaos Engineering Failover Validator (Python, Kubernetes, Ansible): Automated fault-injection framework testing pod evictions and network partitions.",
                "BS Computer Engineering - UET Lahore (2020)"
        });

        data.add(new Object[]{
                "Haris Noman", "haris_noman", "haris.noman@techhire.io",
                "DevSecOps & Cloud Security Engineer", "Islamabad", 4.5f, WorkTypes.REMOTE,
                List.of("Docker", "Kubernetes", "AWS IAM", "HashiCorp Vault", "Trivy", "Terraform", "GitHub Actions"),
                "DevSecOps specialist automating container vulnerability scanning, dynamic secrets injection, and SOC2 cloud compliance guardrails.",
                "DevSecOps Engineer at 10Pearls (2021 - Present): Built automated CI/CD container image signing and CVE gating across 40 engineering repositories.",
                "Dynamic Database Credential Injector (HashiCorp Vault, Kubernetes, PostgreSQL): Eliminated static DB passwords by issuing short-lived 1-hour database roles.",
                "BS Software Engineering - FAST Islamabad (2021)"
        });

        data.add(new Object[]{
                "Noman Bashir", "noman_bashir", "noman.bashir@techhire.io",
                "AWS Cloud & Terraform Infrastructure Engineer", "Faisalabad", 3.5f, WorkTypes.HYBRID,
                List.of("AWS", "Terraform", "Docker", "ECS Fargate", "PostgreSQL RDS", "GitHub Actions", "Bash"),
                "Cloud engineer experienced in provisioning secure multi-account AWS landing zones, ECS container platforms, and automated disaster recovery.",
                "Cloud Engineer at Techlogix (2022 - Present): Designed reusable Terraform modules for VPC networking, RDS Aurora PostgreSQL, and CloudWatch alerting.",
                "Automated AWS Cost & Idle Resource Reaper (Python, Boto3, AWS Lambda): Scheduled serverless auditor terminating unattached EBS snapshots and idle staging clusters.",
                "BS Information Technology - UAF Faisalabad (2022)"
        });

        data.add(new Object[]{
                "Asim Majeed", "asim_majeed", "asim.majeed@techhire.io",
                "Junior Linux & DevOps Engineer", "Lahore", 1.0f, WorkTypes.ON_SITE,
                List.of("Linux", "Docker", "Nginx", "Bash", "GitHub Actions", "PostgreSQL", "Git"),
                "Junior DevOps engineer proficient in Linux server hardening, Docker Compose deployments, Nginx reverse proxies, and SSL automation.",
                "Junior System Administrator at Systems Limited (2025 - Present): Administered Ubuntu staging servers, configured Nginx load balancers, and automated daily pg_dump backups.",
                "Self-Hosted CI/CD Runner & Monitoring Stack (Docker, Prometheus, Grafana): Deployed containerized observability stack monitoring 25 internal microservices.",
                "BS Computer Science - PUCIT Lahore (2025)"
        });

        data.add(new Object[]{
                "Faraz Ahmed", "faraz_ahmed", "faraz.ahmed@techhire.io",
                "Oracle Cloud & Hybrid Infrastructure Specialist", "Gujranwala", 5.0f, WorkTypes.REMOTE,
                List.of("OCI", "AWS", "Docker", "Kubernetes", "Terraform", "Linux", "Nginx", "PostgreSQL"),
                "Cloud infrastructure engineer experienced in Oracle Cloud Infrastructure (OCI) ARM compute clusters, hybrid VPN networking, and containerized backends.",
                "Cloud Infrastructure Engineer at Gujranwala Cloud Ops (2021 - Present): Architected low-cost high-memory ARM container clusters running Spring Boot and PostgreSQL workloads.",
                "Multi-Cloud Automated Backup Mesh (Terraform, OCI Object Storage, AWS S3): Cross-cloud encrypted backup replication for mission-critical relational databases.",
                "BS Computer Science - GIFT University Gujranwala (2021)"
        });

        data.add(new Object[]{
                "Rizwan Ullah", "rizwan_ullah", "rizwan.ullah@techhire.io",
                "Platform & Observability Engineer", "Peshawar", 4.0f, WorkTypes.REMOTE,
                List.of("OpenTelemetry", "Prometheus", "Grafana", "Jaeger", "Kubernetes", "Go", "Docker"),
                "Observability engineer focused on OpenTelemetry instrumentation, distributed trace correlation, and SLO error-budget alerting.",
                "Platform Engineer at KP IT Board (2022 - Present): Unified logs, metrics, and distributed traces across 30 services using OpenTelemetry Collector and Grafana Loki.",
                "Automated SLO Burn-Rate Alerter (Prometheus, Alertmanager, Go): Reduced false-positive on-call pager alerts by 65% using multi-window burn-rate rules.",
                "BS Computer Systems Engineering - UET Peshawar (2022)"
        });

        data.add(new Object[]{
                "Salman Tariq", "salman_tariq", "salman.tariq@techhire.io",
                "Azure Cloud & AKS DevOps Engineer", "Karachi", 5.5f, WorkTypes.HYBRID,
                List.of("Azure", "AKS", "Terraform", "Docker", "Azure DevOps", "Helm", "Linux"),
                "Cloud engineer specializing in Microsoft Azure Kubernetes Service (AKS), Azure Active Directory workload identity, and Bicep/Terraform IaC.",
                "Senior DevOps Engineer at Maison Consulting (2020 - Present): Migrated enterprise ERP workloads onto Azure AKS with private endpoints and Azure Front Door WAF.",
                "Azure Multi-Region Disaster Recovery Blueprint (Terraform, Azure SQL, AKS): Automated active-passive failover achieving an RPO under 30 seconds.",
                "BS Software Engineering - Bahria University Karachi (2020)"
        });

        // 27 - 34: Frontend & Mobile (React, Next.js, TypeScript, Flutter, iOS)
        data.add(new Object[]{
                "Waqas Younas", "waqas_younas", "waqas.younas@techhire.io",
                "Staff Frontend & Next.js Architect", "Lahore", 8.0f, WorkTypes.REMOTE,
                List.of("React", "Next.js", "TypeScript", "TailwindCSS", "GraphQL", "Redux Toolkit", "Playwright"),
                "Staff frontend engineer specializing in high-performance Next.js applications, Core Web Vitals optimization, and accessible multi-brand design systems.",
                "Staff Frontend Engineer at Arbisoft (2019 - Present): Led frontend architecture for a global travel platform serving 2.5M monthly users, improving LCP by 42%.\nSenior UI Engineer at Tkxel (2018 - 2019): Built real-time collaborative analytics dashboards.",
                "Accessible Enterprise Design System (React 19, TypeScript, Storybook): Published 45 WCAG AAA compliant UI primitives consumed by 14 product teams.",
                "BS Computer Science - FAST-NUCES Lahore (2018)"
        });

        data.add(new Object[]{
                "Hassan Raza", "hassan_raza", "hassan.raza@techhire.io",
                "Senior Flutter Cross-Platform Mobile Engineer", "Islamabad", 5.5f, WorkTypes.REMOTE,
                List.of("Flutter", "Dart", "Bloc", "SQLite", "Firebase", "Clean Architecture", "REST APIs"),
                "Mobile architect with 6 production Flutter apps across iOS and Android, specializing in offline-first SQLite synchronization and smooth 120fps animations.",
                "Senior Mobile Engineer at Dplit (2020 - Present): Built consumer digital wallet app processing 300k daily transactions with biometric auth and offline queue sync.",
                "Offline-First Retail POS Terminal (Flutter, Dart, SQLite, WebSockets): Enabled merchant checkout and inventory sync during intermittent internet outages.",
                "BS Software Engineering - COMSATS Islamabad (2020)"
        });

        data.add(new Object[]{
                "Sara Malik", "sara_malik", "sara.malik@techhire.io",
                "Senior React & TypeScript UI Engineer", "Karachi", 4.5f, WorkTypes.HYBRID,
                List.of("React", "TypeScript", "Next.js", "TanStack Query", "TailwindCSS", "Zustand", "Jest"),
                "Frontend engineer skilled in complex state management, real-time WebSocket data grids, and modular TypeScript architectures.",
                "Senior Frontend Developer at Folio3 (2021 - Present): Engineered live supply-chain fleet map and high-density virtualized tables rendering 50,000 rows smoothly.",
                "Collaborative Kanban & Sprint Planner (React, TypeScript, Zustand, WebSockets): Built drag-and-drop workspace with optimistic UI updates and undo/redo history.",
                "BS Computer Science - NED University Karachi (2021)"
        });

        data.add(new Object[]{
                "Junaid Iqbal", "junaid_iqbal", "junaid.iqbal@techhire.io",
                "React & Next.js Frontend Developer", "Rawalpindi", 3.0f, WorkTypes.REMOTE,
                List.of("React", "Next.js", "TypeScript", "JavaScript", "TailwindCSS", "React Hook Form", "Zod"),
                "Frontend developer focused on type-safe form workflows, server-side rendering, SEO optimization, and responsive layouts.",
                "Frontend Engineer at Elixir Technologies (2023 - Present): Rebuilt multi-step enterprise onboarding wizard using React Hook Form and Zod, reducing drop-off by 24%.",
                "Multi-Currency Storefront Platform (Next.js App Router, TypeScript, Stripe): Built fast SSR e-commerce storefront with dynamic edge caching.",
                "BS Computer Science - NUST Rawalpindi (2023)"
        });

        data.add(new Object[]{
                "Mahnoor Tariq", "mahnoor_tariq", "mahnoor.tariq@techhire.io",
                "Junior React & TailwindCSS Frontend Developer", "Lahore", 1.0f, WorkTypes.ON_SITE,
                List.of("React", "JavaScript", "TypeScript", "TailwindCSS", "HTML5", "CSS3", "Git"),
                "Junior frontend engineer translating Figma wireframes into responsive, accessible React components with clean CSS architecture.",
                "Junior Frontend Developer at DevBatch (2025 - Present): Implemented reusable modal, table, and filter-pill UI components for recruitment dashboards.",
                "TechHire Candidate Portal UI (React, TypeScript, TailwindCSS): Built interactive resume upload dropzone and real-time job search filter interface.",
                "BS Software Engineering - Kinnaird College Lahore (2025)"
        });

        data.add(new Object[]{
                "Bilal Ahmed", "bilal_ahmed_ios", "bilal.ahmed@techhire.io",
                "Senior Native iOS Engineer (Swift & SwiftUI)", "Lahore", 6.0f, WorkTypes.REMOTE,
                List.of("Swift", "SwiftUI", "UIKit", "Combine", "CoreData", "iOS", "Xcode"),
                "Native iOS engineer building responsive SwiftUI applications, Apple Pay integrations, and background CoreData sync engines.",
                "Senior iOS Developer at Tintash (2020 - Present): Architected flagship healthcare telehealth iOS app with WebRTC video consultations and HealthKit integration.",
                "Offline Field Inspection iOS App (SwiftUI, CoreData, CloudKit): Enabled civil engineers to capture annotated site photos offline with automatic conflict resolution.",
                "BS Computer Science - LUMS Lahore (2020)"
        });

        data.add(new Object[]{
                "Nida Yasir", "nida_yasir", "nida.yasir@techhire.io",
                "Senior Angular & Enterprise UI Engineer", "Islamabad", 5.0f, WorkTypes.HYBRID,
                List.of("Angular", "TypeScript", "RxJS", "NgRx", "HTML5", "SCSS", "Jasmine"),
                "Enterprise frontend engineer specialized in large-scale Angular monorepos, reactive RxJS streams, and complex financial dashboards.",
                "Senior Angular Developer at Bentley Systems (2021 - Present): Built CAD asset management portal using Angular, NgRx state store, and custom WebGL viewers.",
                "Enterprise Treasury Analytics Console (Angular 18, RxJS, TypeScript): Real-time liquidity forecasting dashboard with role-based widget permissions.",
                "BS Software Engineering - COMSATS Islamabad (2021)"
        });

        data.add(new Object[]{
                "Taha Siddiqui", "taha_siddiqui", "taha.siddiqui@techhire.io",
                "Native Android Engineer (Kotlin & Jetpack Compose)", "Karachi", 4.0f, WorkTypes.REMOTE,
                List.of("Kotlin", "Jetpack Compose", "Android", "Coroutines", "Room", "Hilt", "Retrofit"),
                "Android developer building modern declarative UIs with Jetpack Compose, structured concurrency with Kotlin Coroutines, and offline Room caching.",
                "Android Developer at Bazaar Technologies (2022 - Present): Developed merchant B2B ordering app used by 100,000+ retailers across Pakistan.",
                "Voice-Assisted Inventory Scanner (Kotlin, Jetpack Compose, ML Kit): Built barcode and receipt OCR scanner for rapid warehouse stock intake.",
                "BS Computer Science - FAST Karachi (2022)"
        });

        // 35 - 40: Full-Stack Engineers
        data.add(new Object[]{
                "Farhan Saeed", "farhan_saeed", "farhan.saeed@techhire.io",
                "Senior Full-Stack Engineer (Spring Boot & React)", "Islamabad", 6.5f, WorkTypes.REMOTE,
                List.of("Java 21", "Spring Boot", "React", "Next.js", "TypeScript", "PostgreSQL", "Docker", "AWS"),
                "End-to-end full-stack architect delivering complete vertical slices from PostgreSQL schema design and Spring Boot APIs to Next.js frontends.",
                "Senior Full-Stack Engineer at Afiniti (2020 - Present): Built executive workforce analytics portal combining Spring Boot REST services with interactive React visualizations.",
                "Geospatial Fleet Command Center (Spring Boot, PostGIS, React, Mapbox): Live vehicle geofencing and route replay platform.",
                "BS Computer Science - FAST Islamabad (2019)"
        });

        data.add(new Object[]{
                "Sohail Ahmed", "sohail_ahmed", "sohail.ahmed@techhire.io",
                "Senior Full-Stack Node.js & TypeScript Engineer", "Karachi", 5.5f, WorkTypes.HYBRID,
                List.of("TypeScript", "Node.js", "NestJS", "React", "PostgreSQL", "Prisma", "Redis", "Docker"),
                "Full-stack TypeScript engineer building modular NestJS backends, GraphQL federations, and responsive React web applications.",
                "Lead Full-Stack Developer at Systems Limited (2020 - Present): Built digital loan origination platform with automated credit scoring and document workflows.",
                "Enterprise Document Vault (NestJS, React, PostgreSQL, AWS S3): Encrypted contract repository with granular RBAC and audit trails.",
                "BS Computer Science - UET Karachi (2020)"
        });

        data.add(new Object[]{
                "Rabia Basri", "rabia_basri", "rabia.basri@techhire.io",
                "Full-Stack Python & React Product Engineer", "Lahore", 4.0f, WorkTypes.REMOTE,
                List.of("Python", "FastAPI", "React", "TypeScript", "PostgreSQL", "Redis", "Docker", "TailwindCSS"),
                "Product-focused full-stack engineer shipping data-intensive SaaS applications with FastAPI backends and clean React interfaces.",
                "Full-Stack Software Engineer at 10Pearls (2022 - Present): Developed automated property valuation SaaS integrating MLS feeds and interactive market trend charts.",
                "AI Resume Screening & ATS Workspace (FastAPI, React, PostgreSQL, pgvector): End-to-end recruiter dashboard with semantic candidate ranking.",
                "BS Computer Science - PUCIT Lahore (2022)"
        });

        data.add(new Object[]{
                "Adnan Qureshi", "adnan_qureshi", "adnan.qureshi@techhire.io",
                "Full-Stack JavaScript & PostgreSQL Developer", "Multan", 3.0f, WorkTypes.HYBRID,
                List.of("JavaScript", "TypeScript", "React", "Node.js", "Express", "PostgreSQL", "MongoDB"),
                "Full-stack web developer experienced in building multi-vendor e-commerce platforms, Stripe webhook billing, and inventory dashboards.",
                "Full-Stack Developer at Digital Hub Multan (2023 - Present): Built B2B wholesale ordering portal and automated PDF invoice generation services.",
                "SaaS Subscription & Metering Engine (Node.js, React, PostgreSQL, Stripe): Usage-based API billing portal with automated webhook reconciliation.",
                "BS Computer Science - BZU Multan (2023)"
        });

        data.add(new Object[]{
                "Kashif Raza", "kashif_raza", "kashif.raza@techhire.io",
                "Junior Full-Stack Java & React Developer", "Peshawar", 1.5f, WorkTypes.REMOTE,
                List.of("Java", "Spring Boot", "React", "PostgreSQL", "Git", "Docker", "REST APIs"),
                "Junior full-stack engineer capable of building relational database tables, Spring Boot REST endpoints, and React frontend views.",
                "Associate Software Engineer at LMKT Peshawar (2024 - Present): Developed citizen complaint tracking portal with automated SMS status notifications.",
                "Regional Clinic Bed Tracker (Spring Boot, React, PostgreSQL): Real-time hospital ward occupancy dashboard for emergency dispatchers.",
                "BS Software Engineering - UET Peshawar (2024)"
        });

        data.add(new Object[]{
                "Yasir Mahmood", "yasir_mahmood", "yasir.mahmood@techhire.io",
                "Senior .NET Core & Angular Full-Stack Architect", "Lahore", 7.0f, WorkTypes.ON_SITE,
                List.of("C#", ".NET 8", "ASP.NET Core", "Angular", "TypeScript", "PostgreSQL", "SQL Server", "Docker"),
                "Enterprise full-stack engineer specializing in high-concurrency ASP.NET Core microservices, Entity Framework optimization, and Angular SPAs.",
                "Principal .NET Engineer at NetSol Technologies (2019 - Present): Architected global auto-finance origination platform serving European banking clients.",
                "High-Throughput Tax Calculation Engine (.NET 8, PostgreSQL, Redis): Stateless tax compliance API handling 12,000 calculations per second.",
                "BS Computer Science - FAST Lahore (2019)"
        });

        // 41 - 45: Data Engineering & Database Specialists
        data.add(new Object[]{
                "Muddasir Ali", "muddasir_ali", "muddasir.ali@techhire.io",
                "Principal Big Data & Streaming Architect", "Islamabad", 8.5f, WorkTypes.REMOTE,
                List.of("Apache Spark", "Apache Kafka", "Python", "SQL", "Airflow", "Snowflake", "Scala", "AWS"),
                "Big data architect designing petabyte-scale batch and streaming lakehouses using Apache Spark, Kafka, Airflow, and Snowflake.",
                "Principal Data Engineer at Teradata (2018 - Present): Engineered distributed ETL pipelines processing 4 billion daily telecom call detail records.",
                "Real-Time Telecom Network Traffic Lakehouse (Spark Streaming, Kafka, Snowflake): Sub-minute network congestion analytics platform.",
                "MS Computer Science - NUST Islamabad (2018)"
        });

        data.add(new Object[]{
                "Naveed Akhtar", "naveed_akhtar", "naveed.akhtar@techhire.io",
                "Senior Data Engineer (Kafka, Spark & dbt)", "Lahore", 5.5f, WorkTypes.HYBRID,
                List.of("Python", "SQL", "Apache Kafka", "Apache Spark", "dbt", "PostgreSQL", "ClickHouse", "Docker"),
                "Data engineer building reliable event ingestion pipelines, Avro schema registries, and dimensional warehouse models with dbt.",
                "Senior Data Engineer at Careem (2020 - Present): Built real-time ride pricing and surge analytics pipelines ingesting events into ClickHouse.",
                "Clickstream Funnel & Attribution Engine (Kafka, Spark, ClickHouse, dbt): Real-time user sessionization tracking conversion drop-offs across 5M daily sessions.",
                "BS Computer Science - FAST Lahore (2020)"
        });

        data.add(new Object[]{
                "Haleema Sadia", "haleema_sadia", "haleema.sadia@techhire.io",
                "Data Pipeline & Airflow Orchestration Engineer", "Karachi", 3.5f, WorkTypes.REMOTE,
                List.of("Python", "SQL", "Apache Airflow", "PostgreSQL", "Pandas", "Great Expectations", "Docker"),
                "Data engineer focused on automated Airflow DAG orchestration, data quality validation contracts, and financial ledger warehousing.",
                "Data Engineer at Avanza Solutions (2022 - Present): Automated daily interbank settlement ETL jobs with strict Great Expectations schema assertions.",
                "Automated Financial Data Quality Gatekeeper (Airflow, Python, PostgreSQL): Blocked corrupted upstream partner feeds before warehouse ingestion.",
                "BS Computer Science - NED University Karachi (2022)"
        });

        data.add(new Object[]{
                "Tariq Mehmood", "tariq_mehmood", "tariq.mehmood@techhire.io",
                "Principal PostgreSQL DBA & Vector Indexing Specialist", "Lahore", 9.5f, WorkTypes.ON_SITE,
                List.of("PostgreSQL", "pgvector", "HNSW", "PgBouncer", "Patroni", "Linux", "SQL Tuning", "Python"),
                "Principal database administrator specializing in PostgreSQL internals, HNSW vector index tuning, connection pooling, and declarative table partitioning.",
                "Principal DBA at Systems Limited (2017 - Present): Administered 90+ production PostgreSQL clusters, tuning shared_buffers, WAL checkpoints, and GIN/HNSW indexes.",
                "Zero-Downtime PostgreSQL Partition & Vector Archiver (PL/pgSQL, PgBouncer): Automated monthly time-series partitioning cutting index bloat by 42%.",
                "BS Computer Engineering - UET Lahore (2016)"
        });

        data.add(new Object[]{
                "Zeeshan Baig", "zeeshan_baig", "zeeshan.baig@techhire.io",
                "Junior Data & ETL Engineer", "Islamabad", 1.0f, WorkTypes.REMOTE,
                List.of("Python", "SQL", "PostgreSQL", "Pandas", "Airflow", "Git", "Docker"),
                "Junior data engineer skilled in writing complex analytical SQL queries, Python data extraction pipelines, and automated reporting.",
                "Junior Data Engineer at Jazz (2025 - Present): Built automated subscriber cohort SQL transformations and Python ETL ingestion scripts.",
                "Tech Job Market Salary & Skill Aggregator (Python, PostgreSQL, Airflow): Crawled and normalized 50,000 tech job postings for quarterly market analytics.",
                "BS Information Technology - Quaid-i-Azam University Islamabad (2025)"
        });

        // 46 - 50: QA Automation, AppSec & Systems C++
        data.add(new Object[]{
                "Rehan Siddiqui", "rehan_siddiqui", "rehan.siddiqui@techhire.io",
                "Lead QA Automation & SDET Architect", "Lahore", 7.0f, WorkTypes.REMOTE,
                List.of("Java", "Playwright", "Selenium", "TestContainers", "RestAssured", "Docker", "CI/CD", "JUnit 5"),
                "Lead SDET architecting parallel end-to-end test frameworks, ephemeral TestContainers database suites, and contract testing pipelines.",
                "Lead QA Architect at NetSol Technologies (2019 - Present): Built containerized Playwright and RestAssured regression suite executing 1,500 tests in 11 minutes.",
                "Ephemeral Microservice Integration Harness (Java, TestContainers, PostgreSQL, Kafka): Spun up isolated DB and broker containers per CI pull request.",
                "BS Software Engineering - FAST Lahore (2019)"
        });

        data.add(new Object[]{
                "Adeel Munir", "adeel_munir", "adeel.munir@techhire.io",
                "Senior SDET & Performance Load Engineer", "Islamabad", 4.5f, WorkTypes.REMOTE,
                List.of("Java", "Playwright", "JMeter", "k6", "RestAssured", "PostgreSQL", "Docker", "Git"),
                "Software development engineer in test specialized in k6/JMeter high-concurrency load testing, API automation, and bottleneck profiling.",
                "Senior SDET at Bentley Systems (2021 - Present): Simulated 25,000 concurrent API users using k6 to uncover HikariCP connection pool exhaustion before launch.",
                "Automated API Latency & Regression Gatekeeper (k6, Java, GitHub Actions): Blocked pull requests introducing >15% P95 response time degradation.",
                "BS Computer Science - COMSATS Islamabad (2021)"
        });

        data.add(new Object[]{
                "Danish Shakeel", "danish_shakeel", "danish.shakeel@techhire.io",
                "Principal Application Security & Cryptography Architect", "Islamabad", 8.0f, WorkTypes.REMOTE,
                List.of("Spring Security", "OAuth2", "OIDC", "Penetration Testing", "Cryptography", "Burp Suite", "Java"),
                "Cybersecurity architect specializing in white-box code audits, OAuth2/OIDC zero-trust implementations, and envelope encryption.",
                "Principal Security Architect at Trillium Security (2019 - Present): Audited banking Spring Boot backends and remediated critical IDOR, SSRF, and injection flaws.",
                "Hardware-Backed Envelope Encryption Vault (Java, Spring Security, AWS KMS): Implemented per-tenant AES-256-GCM key rotation for sensitive PII documents.",
                "MS Information Security - NUST Islamabad (2018)"
        });

        data.add(new Object[]{
                "Saad Bin Khalid", "saad_bin_khalid", "saad.binkhalid@techhire.io",
                "Senior C++20 & Low-Latency Systems Engineer", "Lahore", 6.0f, WorkTypes.ON_SITE,
                List.of("C++20", "C", "Linux Kernel", "Multithreading", "Lock-Free Programming", "CMake", "GDB"),
                "Low-level systems engineer proficient in modern C++20, lock-free ring buffers, POSIX sockets, and deterministic memory allocation.",
                "Senior Systems Engineer at Siemens EDA (2020 - Present): Optimized multi-threaded hardware simulation engine, increasing throughput by 28%.",
                "Ultra-Low Latency Order Matching Engine (C++20, Lock-Free Queues, Linux epoll): Processed 1.2 million limit-order book matches per second with sub-microsecond jitter.",
                "BS Computer Engineering - UET Lahore (2020)"
        });

        data.add(new Object[]{
                "Jamshed Bokhari", "jamshed_bokhari", "jamshed.bokhari@techhire.io",
                "VP of Engineering & Enterprise Systems Architect", "Lahore", 12.0f, WorkTypes.HYBRID,
                List.of("System Architecture", "Java", "Spring Cloud", "PostgreSQL", "Kafka", "Kubernetes", "Engineering Leadership"),
                "Engineering executive with 12 years scaling engineering teams from 8 to 85 engineers and modernizing mission-critical core banking architectures.",
                "VP of Engineering at FinScale Technologies (2019 - Present): Led 85 engineers across 10 squads delivering cloud-native lending and payment platforms.\nDirector of Engineering at Systems Limited (2014 - 2019): Directed enterprise digital transformation programs.",
                "Core Banking Mainframe Modernization (Java, Spring Boot, Kafka, PostgreSQL): Migrated legacy batch ledger to real-time event-driven microservices with zero downtime.",
                "MS Computer Science - LUMS Lahore (2014)"
        });

        return data;
    }
}
