# SmartHub — Implementation Plan

## 1. SRS Analysis Summary

### Functional Requirements (FRs)
| ID | Module | Requirement |
|----|--------|-------------|
| FR-1.1 | RAG | Ingest PDF/Markdown documents into `vector_store` with chunking & embedding |
| FR-1.2 | RAG | GET `/api/v1/rag/ask?question=...` with citations & anti-hallucination |
| FR-2.1 | Agent | POST `/api/v1/operations/chat` - parse natural language incident reports |
| FR-2.2 | Agent | Extract 4 entities: trackingCode, incidentType, hubCode, severity |
| FR-2.3 | Agent | `createIncidentTool` → insert into `incidents` (status=OPEN) |
| FR-2.4 | Agent | `updateDeliveryStatusTool` → update `deliveries` status to DAMAGED/DELAYED |
| FR-2.5 | Agent | Defensive: handle missing trackingCode, invalid data gracefully |
| FR-3.1 | MCP | MCP Server (Stdio) exposing tools for hub analytics & Markdown reports |
| FR-3.2 | MCP | Spring Boot Client via `McpSyncClient` → auto-convert to FunctionCallbacks |
| FR-3.3 | MCP | Stdio isolation: logback config to stderr, disable Spring banner |
| FR-3.4 | MCP | Safe SQL Validator: only SELECT, LIMIT 100, reject DROP/DELETE/UPDATE/ALTER |
| FR-4.1 | LLMOps | Langfuse/OpenTelemetry integration for all LLM & Tool calls |
| FR-4.2 | LLMOps | Hierarchical Trace/Span visualization with latency |
| FR-4.3 | LLMOps | Token usage (prompt/completion/total) + USD cost estimation |
| FR-4.4 | LLMOps | Max iterations ≤ 6 to prevent infinite loops |

### Non-Functional Requirements (NFRs)
| ID | Category | Requirement |
|----|----------|-------------|
| NFR-1 | Performance | RAG query < 3s; Agent tool call < 5s |
| NFR-2 | Security | No hardcoded secrets; env vars only; least privilege DB access |
| NFR-3 | Security | Stdio pollution prevention: all logs → stderr |
| NFR-4 | Reliability | Zero crash policy: try-catch all I/O, tools, network |
| NFR-5 | Reliability | Max iterations ≤ 6 enforced |

### Database Schema
- **deliveries**: id, tracking_code(UNIQUE), customer_name, hub_code, status, cod_amount, created_at
- **incidents**: id, tracking_code, incident_type(HỎNG_HÓC/GIAO_TRỄ/THẤT_LẠC), hub_code, severity(LOW/MEDIUM/CRITICAL), description, status(OPEN/IN_PROGRESS/RESOLVED), created_at
- **vector_store**: id(UUID), content, metadata(JSONB), embedding(vector(1536))

### Tech Stack
- Java 21, Spring Boot 3.3.x, Spring AI
- PostgreSQL + Pgvector (Supabase or local)
- OpenAI gpt-4o-mini / Gemini 1.5-flash + text-embedding-3-small
- MCP (Stdio transport), Langfuse (OpenTelemetry)

---

## 2. Project Structure

```
ss14/
├── doc/
│   └── SRS_SmartHub_Mini_Project.docx.md
├── src/
│   ├── main/
│   │   ├── java/com/rikkei/smarthub/
│   │   │   ├── SmarthubApplication.java
│   │   │   ├── config/
│   │   │   │   ├── AiConfig.java              # Spring AI ChatClient, EmbeddingModel
│   │   │   │   ├── DatabaseConfig.java          # DataSource, PgVector setup
│   │   │   │   ├── LangfuseConfig.java          # OpenTelemetry/Langfuse
│   │   │   │   ├── McpConfig.java               # McpSyncClient, Stdio transport
│   │   │   │   └── SecurityConfig.java          # CORS, basic security
│   │   │   ├── rag/
│   │   │   │   ├── controller/RagController.java
│   │   │   │   ├── service/DocumentIngestionService.java
│   │   │   │   ├── service/RagQueryService.java
│   │   │   │   ├── advisor/QuestionAnswerAdvisor.java
│   │   │   │   ├── model/RagRequest.java
│   │   │   │   ├── model/RagResponse.java
│   │   │   │   └── model/SourceDocument.java
│   │   │   ├── agent/
│   │   │   │   ├── controller/OperationsController.java
│   │   │   │   ├── service/IncidentProcessingService.java
│   │   │   │   ├── tool/CreateIncidentTool.java
│   │   │   │   ├── tool/UpdateDeliveryStatusTool.java
│   │   │   │   ├── model/ChatRequest.java
│   │   │   │   ├── model/ChatResponse.java
│   │   │   │   ├── model/IncidentEntity.java
│   │   │   │   └── exception/EntityNotFoundException.java
│   │   │   ├── mcp/
│   │   │   │   ├── server/McpServerApplication.java        # Separate MCP Server
│   │   │   │   ├── server/tools/HubAnalyticsTool.java
│   │   │   │   ├── server/tools/ReportGeneratorTool.java
│   │   │   │   ├── server/validator/SafeSqlValidator.java
│   │   │   │   ├── client/McpClientConfig.java
│   │   │   │   └── client/McpAnalyticsService.java
│   │   │   ├── observability/
│   │   │   │   ├── config/LangfuseObservationConfig.java
│   │   │   │   ├── advisor/LangfuseAdvisor.java
│   │   │   │   └── util/TokenCostCalculator.java
│   │   │   ├── common/
│   │   │   │   ├── exception/GlobalExceptionHandler.java
│   │   │   │   ├── model/ApiResponse.java
│   │   │   │   └── constants/AppConstants.java
│   │   │   └── delivery/
│   │   │       ├── entity/Delivery.java
│   │   │       ├── entity/Incident.java
│   │   │       ├── entity/VectorStore.java
│   │   │       ├── repository/DeliveryRepository.java
│   │   │       ├── repository/IncidentRepository.java
│   │   │       └── repository/VectorStoreRepository.java
│   │   └── resources/
│   │       ├── application.yml
│   │       ├── application-dev.yml
│   │       ├── application-prod.yml
│   │       ├── logback-spring.xml
│   │       ├── db/migration/
│   │       │   ├── V1__init_schema.sql
│   │       │   └── V2__pgvector_extension.sql
│   │       └── documents/
│   │           └── logistics_policy.md           # Sample policy document
│   └── test/
│       ├── java/com/rikkei/smarthub/
│       │   ├── rag/RagIntegrationTest.java
│       │   ├── agent/AgentIntegrationTest.java
│       │   ├── mcp/McpIntegrationTest.java
│       │   └── observability/LangfuseIntegrationTest.java
│       └── resources/
│           └── application-test.yml
├── mcp-server/                    # Separate MCP Server module
│   ├── src/main/java/...
│   └── pom.xml
├── pom.xml                        # Parent pom with modules
├── docker-compose.yml             # PostgreSQL + Pgvector
├── .env.example
└── README.md
```

---

## 3. Milestones & Tasks

### Milestone 0: Foundation & Infrastructure
- [ ] **Task 0.1**: Create parent `pom.xml` with Spring Boot 3.3.x, Spring AI, dependencies
- [ ] **Task 0.2**: Create module structure (main app + mcp-server)
- [ ] **Task 0.3**: Configure `application.yml` profiles (dev/prod/test) with env var placeholders
- [ ] **Task 0.4**: Create `docker-compose.yml` for PostgreSQL + Pgvector
- [ ] **Task 0.5**: Write Flyway migrations (V1: schema, V2: pgvector extension)
- [ ] **Task 0.6**: Configure `logback-spring.xml` for Stdio isolation (stderr only, no banner)
- [ ] **Task 0.7**: Create JPA entities (Delivery, Incident, VectorStore) + repositories
- [ ] **Task 0.8**: Implement `GlobalExceptionHandler` + `ApiResponse` wrapper
- [ ] **Task 0.9**: Create `AiConfig` with ChatClient, EmbeddingModel, Advisors (Langfuse, RAG)

### Milestone 1: RAG Module (Chuyên đề 1)
- [ ] **Task 1.1**: Implement `DocumentIngestionService` - chunking strategies (size/overlap configurable)
- [ ] **Task 1.2**: Implement `VectorStoreRepository` with pgvector similarity search
- [ ] **Task 1.3**: Implement `QuestionAnswerAdvisor` with anti-hallucination prompt
- [ ] **Task 1.4**: Implement `RagQueryService` orchestrating retrieval + generation
- [ ] **Task 1.5**: Implement `RagController` with GET `/api/v1/rag/ask`
- [ ] **Task 1.6**: Create sample policy document & ingestion endpoint/script
- [ ] **Task 1.7**: Write integration tests for RAG accuracy & citation verification

### Milestone 2: Agent Module (Chuyên đề 2)
- [ ] **Task 2.1**: Define `IncidentEntity` DTO with validation (4 core entities)
- [ ] **Task 2.2**: Implement `CreateIncidentTool` with defensive DB checks
- [ ] **Task 2.3**: Implement `UpdateDeliveryStatusTool` with status transition validation
- [ ] **Task 2.4**: Implement `IncidentProcessingService` with FunctionCalling flow
- [ ] **Task 2.5**: Implement `OperationsController` with POST `/api/v1/operations/chat`
- [ ] **Task 2.6**: Configure max-iterations ≤ 6 in ChatClient
- [ ] **Task 2.7**: Write integration tests for entity extraction & DB mutation

### Milestone 3: MCP Module (Chuyên đề 3)
- [ ] **Task 3.1**: Create separate `mcp-server` module with Stdio transport
- [ ] **Task 3.2**: Implement `SafeSqlValidator` (SELECT only, LIMIT 100, reject DDL/DML)
- [ ] **Task 3.3**: Implement `HubAnalyticsTool` (query deliveries/incidents by hub/date)
- [ ] **Task 3.4**: Implement `ReportGeneratorTool` (Markdown output)
- [ ] **Task 3.5**: Implement `McpClientConfig` with `McpSyncClient` in main app
- [ ] **Task 3.6**: Implement `McpAnalyticsService` exposing MCP tools as FunctionCallbacks
- [ ] **Task 3.7**: Write integration tests for Stdio stability & SQL safety

### Milestone 4: LLMOps Observability (Chuyên đề 4)
- [ ] **Task 4.1**: Configure OpenTelemetry + Langfuse exporter in `LangfuseConfig`
- [ ] **Task 4.2**: Implement `LangfuseAdvisor` for automatic trace/span collection
- [ ] **Task 4.3**: Implement `TokenCostCalculator` for USD estimation
- [ ] **Task 4.4**: Verify hierarchical traces on Langfuse dashboard (RAG, Agent, MCP)
- [ ] **Task 4.5**: Write integration test verifying trace collection

### Milestone 5: Integration & Polish
- [ ] **Task 5.1**: End-to-end integration test across all 4 modules
- [ ] **Task 5.2**: Performance tuning (connection pools, caching, query optimization)
- [ ] **Task 5.3**: Security review (env vars, least privilege, SQL injection prevention)
- [ ] **Task 5.4**: Documentation: API docs (OpenAPI), architecture decision records
- [ ] **Task 5.5**: Final verification against Acceptance Matrix (25% each module)

---

## 4. Definition of Done (DoD) per Task
- Code compiles (`mvn compile`) and passes static analysis
- Unit/integration tests written and passing (`mvn test`)
- No hardcoded secrets; all config via env vars
- Error handling with meaningful messages (no stack traces to client)
- Logging to stderr only (verify with `docker-compose logs`)
- Git commit with conventional message

---

## 5. Dependencies & Ordering
```
Milestone 0 → Milestone 1 → Milestone 2 → Milestone 3 → Milestone 4 → Milestone 5
     │            │            │            │            │            │
     └────────────┴────────────┴────────────┴────────────┴────────────┘
          Each milestone depends on previous; tasks within milestone sequential
```

---

## 6. Checkpoint 1 - Awaiting Approval
**Please review this plan and confirm "Tiến hành" to begin Milestone 0 Task 0.1.**