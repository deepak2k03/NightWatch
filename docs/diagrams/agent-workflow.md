# LangGraph AI Agent Workflow Diagram

```mermaid
flowchart TD
    Start(["START: POST /internal/v1/analyze"]) --> Validate["Validate Request Schema\n(Pydantic + Token Auth)"]
    Validate -->|Invalid| Reject["Return 422 Validation Error"]
    Validate -->|Valid| Context["Collect Incident & Resource Context\n(Read-Only Java Internal API)"]
    Context --> Playbook["Deterministic Playbook Retrieval\n(playbooks/registry.json -> Markdown)"]
    Playbook --> Metrics["Retrieve Additional Metrics\n(Read-Only Prometheus PromQL)"]
    Metrics --> Analyze["Analyze Incident & Draft Prompt\n(Untrusted Data Delimited)"]
    Analyze --> Generate["Generate Structured Recommendations\n(Ollama via LLMProvider)"]
    Generate --> ValidateOut{"Validate Structured Output\n(Pydantic + Grounding + Playbook Ref)"}
    ValidateOut -->|Valid| ReturnOk(["Return ANALYSIS_COMPLETED\n(requires_human_intervention=true)"])
    ValidateOut -->|Invalid & retries < max| Retry["Increment Retry Counter\n& Repair Prompt"]
    Retry --> Generate
    ValidateOut -->|Retries exhausted or LLM down| Escalate(["Return ANALYSIS_ESCALATED\nwith Playbook Reference Fallback"])
```
