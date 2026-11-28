# AI Customer Support Platform

An AI-powered customer support platform that enables companies to provide AI-assisted support to their customers.

The platform processes company-specific documents and uses them as a knowledge source for generating relevant answers to customer questions.

## Current Status

### Phase 4 — Microservices Architecture ✅

The application has evolved from a modular monolith into a distributed microservices architecture, with independently managed services and clearly defined domain boundaries.

#### Architecture

```text
                         Client
                           |
                      API Gateway
                           |
              +------------+------------+
              |            |            |
         Chat Service  Company Service  Company
                                      Document Service
              |            |            |
              +------------+------------+
                           |
                  Service Discovery
                           |
                   Config Server
```

#### Implemented

- Domain boundaries and service ownership
- Modular monolith refactoring
- Microservice extraction
- Independent database ownership
- REST service-to-service communication
- Inter-service DTOs
- API Gateway and request routing
- Externalized configuration
- Service discovery
- Timeout, retry and circuit breaker patterns
- Correlation ID propagation
- Microservice integration testing

### Phase 3 — Redis ✅

- Redis response caching
- Cache TTL and invalidation
- Conversation memory

### Phase 2 — RAG + PGVector ✅

- Document upload and processing
- Text extraction and chunking
- Embedding generation
- PGVector similarity search
- Company-specific RAG

### Phase 1 — Spring AI Integration ✅

- Spring AI `ChatClient` integration
- LLM communication
- Prompt configuration
- Chat API and DTOs
- Exception handling

## API

### Chat

```http
GET /api/chat

Headers:
  companyId: <company-id>
  username: <username>

Query:
  message=<question>
```

### Document Upload

```http
POST /api/company/document/upload
Content-Type: multipart/form-data

Parts:
  document: <file>
  documentInfo: <metadata>
```

## Technology Stack

- Java 25
- Spring Boot
- Spring AI
- Spring Cloud
- Spring Cloud Gateway
- Spring Cloud Config
- Netflix Eureka
- PostgreSQL
- PGVector
- Redis
- LLM
- Embedding Model
- Testcontainers

## Roadmap

- [x] Phase 1 — Spring Boot + Spring AI
- [x] Phase 2 — RAG + PGVector
- [x] Phase 3 — Redis
- [x] Phase 4 — Microservices
- [ ] Phase 5 — Kafka
- [ ] Phase 6 — Security + Multi-Tenancy
- [ ] Phase 7 — Observability + AI Evaluation
- [ ] Phase 8 — Docker + Deployment

## AI Architecture

```text
Company Documents
       |
Document Processing
       |
Text Splitting
       |
Embeddings
       |
    PGVector
       |
Similarity Search
       |
Relevant Context
       |
Spring AI ChatClient
       |
      LLM
       |
  AI Response
```

Redis provides response caching and conversation memory capabilities.

## Project Structure

```text
API Gateway
    |
    +-- Chat Service
    |
    +-- Company Service
    |
    +-- Company Document Service
    |
    +-- Config Server
    |
    +-- Service Discovery
```

Each microservice owns its domain logic and data, communicating with other services through REST APIs.