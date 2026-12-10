# NightWatch — Implementation Roadmap

| Phase | Name | Scope & Exit Criteria | Status |
| :---: | :--- | :--- | :--- |
| **0** | **Project Foundation** | Workspace audit, repo structure, `AGENTS.md`, `.agents/rules/` & `.agents/skills/`, `contracts/`, Cassandra query design, ADRs, diagrams, `ROADMAP.md`, `IMPLEMENTATION_STATUS.md`, prerequisite audit. | **Completed (Pending Review)** |
| **1** | **Infrastructure Foundation** | `docker-compose.yml` (profiles), Cassandra 5.x container, Prometheus, Node Exporter, cAdvisor, Blackbox Exporter, Alertmanager, Grafana, demo Nginx/MySQL, verified real metric scraping & alert firing. | Pending (Blocked on Docker runtime) |
| **2** | **Java Backend Foundation** | Spring Boot 3.4 / Java 21 app, Cassandra connectivity & `V001` migrations, webhook collector, deduplication, `IncidentStateMachine`, audit logging, durable LWT lease scheduler, JUnit + Testcontainers suite. | Pending |
| **3** | **Python AI Service** | FastAPI internal service, deterministic playbook registry & initial 3 playbooks (`high_cpu`, `disk_full`, `service_down`), read-only tools, LangGraph workflow, Ollama integration, Pydantic guardrails, Java ↔ Python integration. | Pending |
| **4** | **Ownership & Notifications** | Resource registry, engineer assignment, JWT auth & RBAC (`ADMIN`/`ENGINEER`/`VIEWER`), `NotificationProvider` (`Telegram`, `SMTP`, dev `Log`), delivery tracking & retry tests. | Pending |
| **5** | **Frontend Application** | Design system tokens, layout shell, login, Overview, Incidents list, Incident Details (timeline + AI recs + ack/resolve), Resources, Playbooks, Team, Audit Logs, Settings, Vitest suite. | Pending |
| **6** | **System Integration** | End-to-end live alert → Cassandra → Ollama analysis → notification → frontend → recovery verification across all failure scenarios. | Pending |
| **7** | **Quality, CI/CD & Docs** | GitHub Actions workflows, full automated suites, security & resource audit, fault-injection demo scripts, final documentation polish. | Pending |
