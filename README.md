# SmartHub — AI-Powered Smart Logistics Operations Center

Hệ thống trung tâm điều hành logistics tích hợp AI cho RikkeiExpress.

## 🏗️ Kiến trúc

```
┌─────────────────────────────────────────────────────────────┐
│                      CLIENT LAYER                            │
│  (Web UI / Postman / Swagger UI / OpenAPI Client / Tests)  │
└──────────────────────────┬──────────────────────────────────┘
                           │ HTTP REST API / JSON
                           ▼
┌─────────────────────────────────────────────────────────────┐
│                 SPRING BOOT BACKEND                          │
│  ┌─────────────┐  ┌─────────────┐  ┌─────────────┐         │
│  │ Module 1:   │  │ Module 2:   │  │ Module 3:   │         │
│  │ RAG Q&A     │  │ Agent Ops   │  │ MCP Client  │         │
│  └──────┬──────┘  └──────┬──────┘  └──────┬──────┘         │
│         │                │                │                 │
│         └────────────────┼────────────────┘                 │
│                          ▼                                  │
│              ┌─────────────────────┐                        │
│              │ Spring AI ChatClient│                        │
│              │ (LLM: OpenAI/Gemini)│                        │
│              └──────────┬──────────┘                        │
└─────────────────────────┼───────────────────────────────────┘
                          │
        ┌─────────────────┼─────────────────┐
        ▼                 ▼                 ▼
┌───────────────┐ ┌───────────────┐ ┌───────────────┐
│  PostgreSQL   │ │  Langfuse     │ │  MCP Server   │
│  + Pgvector   │ │  (OTel)       │ │  (Stdio)      │
└───────────────┘ └───────────────┘ └───────────────┘
```

## 📦 Modules

| Module | Mô tả | Endpoints |
|--------|-------|-----------|
| **RAG** | Tra cứu quy chế từ tài liệu vector | `GET /api/v1/rag/ask` |
| **Agent** | Xử lý sự cố tự động qua Function Calling | `POST /api/v1/operations/chat` |
| **MCP** | Phân tích dữ liệu qua Model Context Protocol | `POST /api/v1/mcp/ask` |
| **LLMOps** | Giám sát trace, token, chi phí qua Langfuse | Tích hợp tự động |

## 🚀 Quick Start

### Yêu cầu
- Java 21+
- Maven 3.9+
- Docker & Docker Compose
- PostgreSQL 16 + pgvector (hoặc dùng Docker)

### 1. Khởi động Database
```bash
docker-compose up -d
```

### 2. Cấu hình Environment
```bash
cp .env.example .env
# Chỉnh sửa .env với API keys thực tế
```

### 3. Build & Run
```bash
# Build all modules
mvn clean install -DskipTests

# Chạy ứng dụng chính
cd smarthub
mvn spring-boot:run

# Chạy MCP Server (terminal riêng)
cd mcp-server
mvn spring-boot:run
```

### 4. Test API
```bash
# RAG - Tra cứu quy chế
curl "http://localhost:8080/api/v1/rag/ask?question=Quy định bồi thường hư hỏng là gì?"

# Agent - Xử lý sự cố
curl -X POST http://localhost:8080/api/v1/operations/chat \
  -H "Content-Type: application/json" \
  -d '{"message": "Đơn RK-2026-001 bị ướt hỏng tại kho HN-01"}'

# MCP - Phân tích dữ liệu
curl -X POST http://localhost:8080/api/v1/mcp/ask \
  -H "Content-Type: application/json" \
  -d '{"question": "Tổng hợp đơn giao trễ bưu cục HN-01 tuần qua"}'
```

## 🔧 Cấu hình chính

| Biến môi trường | Mô tả | Mặc định |
|----------------|-------|----------|
| `OPENAI_API_KEY` | OpenAI API Key | - |
| `GEMINI_API_KEY` | Google Gemini API Key | - |
| `LANGFUSE_PUBLIC_KEY` | Langfuse Public Key | - |
| `LANGFUSE_SECRET_KEY` | Langfuse Secret Key | - |
| `SPRING_DATASOURCE_URL` | PostgreSQL JDBC URL | `jdbc:postgresql://localhost:5432/smarthub` |
| `RAG_CHUNK_SIZE` | Kích thước chunk | 500 |
| `RAG_SIMILARITY_THRESHOLD` | Ngưỡng similarity | 0.7 |
| `AGENT_MAX_ITERATIONS` | Max tool iterations | 6 |
| `MCP_SQL_MAX_LIMIT` | Max LIMIT cho SQL | 100 |

## 📚 API Documentation

Sau khi chạy, truy cập Swagger UI:
```
http://localhost:8080/swagger-ui.html
```

## 🧪 Testing

```bash
# Chạy tất cả test
mvn test

# Chạy test với Testcontainers (cần Docker)
mvn test -Dspring.profiles.active=test
```

## 📊 Langfuse Dashboard

Truy cập Langfuse Cloud để xem:
- **Traces**: Cây vết chạy phân cấp (Client → LLM → Tools → DB)
- **Spans**: Độ trễ từng bước
- **Tokens**: Prompt/Completion/Total tokens
- **Cost**: Ước tính chi phí USD

## 🔒 Bảo mật

- ✅ Không hardcode secrets (dùng `.env`)
- ✅ Stdio isolation: tất cả log → stderr
- ✅ SQL Injection prevention: SafeSqlValidator (chỉ SELECT, LIMIT 100)
- ✅ Zero Crash Policy: try-catch toàn bộ I/O
- ✅ Max iterations ≤ 6: ngăn chặn vòng lặp vô hạn

## 📁 Cấu trúc dự án

```
ss14/
├── pom.xml                          # Parent POM
├── docker-compose.yml               # PostgreSQL + Pgvector
├── .env.example                     # Template environment
├── init-pgvector.sql                # Init script cho Docker
├── mcp-server/                      # MCP Server module (Stdio)
│   ├── src/main/java/.../mcp/server/
│   │   ├── McpServerApplication.java
│   │   ├── tools/HubAnalyticsTool.java
│   │   ├── tools/ReportGeneratorTool.java
│   │   └── validator/SafeSqlValidator.java
│   └── pom.xml
└── src/main/java/com/rikkei/smarthub/
    ├── SmarthubApplication.java
    ├── config/                      # Ai, DB, Langfuse, MCP, Security
    ├── rag/                         # Module 1: RAG Q&A
    │   ├── controller/RagController.java
    │   ├── service/DocumentIngestionService.java
    │   ├── service/RagQueryService.java
    │   ├── advisor/QuestionAnswerAdvisor.java
    │   └── model/
    ├── agent/                       # Module 2: Agent Ops
    │   ├── controller/OperationsController.java
    │   ├── service/IncidentProcessingService.java
    │   ├── tool/CreateIncidentTool.java
    │   ├── tool/UpdateDeliveryStatusTool.java
    │   └── model/
    ├── mcp/                         # Module 3: MCP Client
    │   ├── client/McpClientConfig.java
    │   └── client/McpAnalyticsService.java
    ├── observability/               # Module 4: LLMOps
    │   ├── advisor/LangfuseAdvisor.java
    │   └── util/TokenCostCalculator.java
    ├── delivery/                    # JPA Entities & Repositories
    │   ├── entity/Delivery.java
    │   ├── entity/Incident.java
    │   ├── entity/VectorStore.java
    │   └── repository/
    └── common/                      # Shared
        ├── exception/GlobalExceptionHandler.java
        ├── model/ApiResponse.java
        └── constants/AppConstants.java
```

## 🎯 Acceptance Criteria (SRS)

| Module | Tiêu chí | Trọng số |
|--------|----------|----------|
| **RAG** | Ingestion thành công; trả lời chính xác kèm trích dẫn; chống ảo tưởng | 25% |
| **Agent** | Nhận diện đúng ý định; trích xuất chính xác 4 thực thể; tự động ghi CSDL | 25% |
| **MCP** | Stdio ổn định; không Stdio pollution; Safe SQL; báo cáo Markdown | 25% |
| **LLMOps** | Trace đầy đủ trên Langfuse; Latency + Token rõ ràng; Max iterations guard | 25% |

## 📝 License

Internal project for RikkeiExpress AI Research.