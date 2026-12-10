# ADR-006: Recommendation-First Remediation (No Autonomous Mutations in MVP)

- **Status:** Accepted
- **Context:** Allowing an LLM-driven agent to execute arbitrary terminal commands or mutate live infrastructure introduces severe safety, security, and prompt-injection risks during the MVP stage.
- **Decision:** Restrict the Python AI agent to strictly read-only tools and require every analysis response to ground recommendations in versioned Markdown playbooks with `requires_human_intervention: true`.
- **Alternatives Considered:** Automated remediation via SSH/Ansible/Docker API triggered directly by the AI service.
- **Consequences:** Eliminates automated blast-radius risk from LLM hallucinations or malicious alert payloads while delivering immediate diagnostic value to engineers.
- **Trade-offs:** Engineers must execute remediation steps manually and record resolution in the UI until a future human-approved execution workflow is designed.
