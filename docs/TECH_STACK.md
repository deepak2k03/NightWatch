# NightWatch — Technology Stack

| Layer | Technology | Target Version / Constraint | Notes |
| :--- | :--- | :--- | :--- |
| **Frontend** | React, TypeScript, Vite | React 18+, TS 5.x (strict), Vite 5/6 | SPA dashboard |
| **UI & Charts** | Tailwind CSS, shadcn/ui, Lucide Icons, Recharts | Current stable | High-density enterprise UI |
| **Client State** | TanStack Query, React Router | Query v5, Router v6/v7 | Polling via `VITE_POLL_INTERVAL_MS` |
| **Backend** | Java, Spring Boot | Java 21 LTS, Spring Boot 3.4.x | Modular monolith |
| **Backend Modules** | Spring Data Cassandra, Security, Validation, Scheduler, Actuator, SpringDoc OpenAPI | Spring Boot managed BOM | No Spring AI |
| **Backend Testing** | JUnit 5, Mockito, Testcontainers (`cassandra`) | Current stable | Real Cassandra 5.x tests |
| **AI Service** | Python, FastAPI, Pydantic, HTTPX | Python 3.12, FastAPI 0.115+, Pydantic v2 | Internal REST service |
| **AI Orchestration** | LangChain, LangGraph, Ollama | Non-deprecated `StateGraph` APIs | `qwen2.5:3b` (std) / `llama3.2:1b` (lite) |
| **AI Quality** | Pytest, Ruff | Current stable | Mocked LLM unit + opt-in live tests |
| **Database** | Apache Cassandra | 5.0.x | Exclusive app DB; CQL migrations |
| **Monitoring** | Prometheus, Alertmanager, Node Exporter, cAdvisor, Blackbox Exporter, Grafana | Pinned stable image tags | Local-first metrics & alerting |
| **Demo Targets** | Nginx, MySQL (demo only) | Pinned stable image tags | Monitored workloads only |
| **CI/CD & Packaging** | Docker, Docker Compose v2, GitHub Actions | Compose profiles | Non-root, pinned versions |

> **Local Host Compatibility Note:** See [LOCAL_SETUP.md](LOCAL_SETUP.md) for current workstation toolchain findings (JDK 25 vs JDK 21, Python 3.13 vs Python 3.12, and Docker runtime prerequisite).
