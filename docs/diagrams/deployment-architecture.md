# Deployment Architecture Diagram (Docker Compose Profiles)

```mermaid
flowchart LR
    subgraph User["Developer / Operator Workstation"]
        Browser["Browser\nhttp://localhost:5173"]
        GrafUI["Grafana UI\nhttp://localhost:3000"]
    end

    subgraph Compose["Docker Compose Networks"]
        subgraph PublicNet["frontend-edge network"]
            FE["frontend\n:5173 / :80"]
            BE["java-backend\n:8080"]
            Graf["grafana\n:3000"]
        end

        subgraph InternalNet["nightwatch-internal network (Private)"]
            Cass["cassandra (5.0.x)\n:9042 internal"]
            AI["python-ai-service\n:8001 internal"]
            Oll["ollama\n:11434 internal"]
            Prom["prometheus\n:9090"]
            AM["alertmanager\n:9093"]
            Exp["node-exporter / cadvisor / blackbox"]
            Demo["demo-nginx / demo-mysql"]
        end
    end

    Browser --> FE
    Browser --> BE
    GrafUI --> Graf
    FE --> BE
    BE --> Cass
    BE --> AI
    AI --> Oll
    AI --> Prom
    Prom --> Exp
    Exp --> Demo
    Prom --> AM
    AM --> BE
    Graf --> Prom
```
