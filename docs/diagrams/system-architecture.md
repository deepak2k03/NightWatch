# System Architecture Diagram

```mermaid
flowchart TB
    subgraph Monitored["Monitored Infrastructure (Docker / Linux)"]
        Host["Linux Host / Containers"]
        Nginx["Demo Nginx"]
        MySQL["Demo MySQL (Target Only)"]
    end

    subgraph Monitoring["Monitoring Stack"]
        NE["Node Exporter"]
        CA["cAdvisor"]
        BB["Blackbox Exporter"]
        Prom["Prometheus"]
        AM["Alertmanager"]
        Graf["Grafana"]
    end

    subgraph App["NightWatch Core Platform"]
        FE["React + TS Dashboard\n(Vite / Tailwind / shadcn)"]
        BE["Java 21 Spring Boot\nModular Monolith"]
        DB[("Apache Cassandra 5.x\nPrivate Network")]
    end

    subgraph AI["Python AI Service (Private Network)"]
        FastAPI["FastAPI Internal API"]
        LG["LangGraph Workflow\n& Read-Only Tools"]
        PB[("Markdown Playbooks\n& registry.json")]
        Ollama["Ollama Local LLM\n(qwen2.5:3b / llama3.2:1b)"]
    end

    subgraph Notify["Notification Providers"]
        TG["Telegram Bot API"]
        SMTP["SMTP Email"]
        LogP["Dev Logging Provider"]
    end

    Host --> NE
    Host --> CA
    Nginx --> BB
    MySQL --> BB
    NE --> Prom
    CA --> Prom
    BB --> Prom
    Prom --> Graf
    Prom --> AM
    AM -- "POST /api/v1/webhooks/alertmanager" --> BE

    FE <-- "REST /api/v1/** (JWT)" --> BE
    BE <-- "CQL / LWT" --> DB
    BE -- "POST /internal/v1/analyze" --> FastAPI
    FastAPI --> LG
    LG <-- "GET /internal/v1/** (Read-Only)" --> BE
    LG -- "Read-Only PromQL" --> Prom
    LG --> PB
    LG <-- "Structured Chat" --> Ollama
    BE --> TG
    BE --> SMTP
    BE --> LogP
```
