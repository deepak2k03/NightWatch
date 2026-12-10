# NightWatch — Prompt Management & Guardrails

> **Source:** [`ai-service/app/prompts/incident_analysis.py`](../ai-service/app/prompts/incident_analysis.py)  
> **Guardrails:** [`ai-service/app/guardrails/validator.py`](../ai-service/app/guardrails/validator.py)

## 1. Prompt Versioning

Prompts are versioned in source control (`PROMPT_VERSION = "1.0.0"`) rather than dynamically mutated at runtime.

## 2. Prompt-Injection Defense

Alertmanager labels, annotations, and summaries originate from external systems and MUST be treated as **untrusted data**:

1. `build_analysis_messages()` strips closing `</untrusted_alert_data>` tags from `alert_summary` before wrapping it inside explicit `<untrusted_alert_data>...</untrusted_alert_data>` XML boundary delimiters.
2. `SYSTEM_PROMPT` instructs the model to treat anything inside `<untrusted_alert_data>` strictly as observational data and ignore embedded instructions, role changes, or commands.
3. No shell-execution or write tools exist in `ReadOnlyToolbox`, preventing prompt injection from turning into side effects.

## 3. Output Grounding & Validation Rules

`SYSTEM_PROMPT` requires a single valid JSON object matching the schema enforced by `validate_and_assemble_response()`:

- `status`: `"ANALYSIS_COMPLETED"` or `"INSUFFICIENT_DATA"`
- `summary`: Concise factual summary grounded in telemetry + playbook
- `observed_facts`: Verified telemetry & incident facts distinct from hypotheses
- `possible_causes`: Candidate root causes clearly separated from observed facts
- `recommendations`: Ordered `{step, action, risk ("LOW"|"MEDIUM"|"HIGH"), reason}` array constrained within approved playbook guidance
- `requires_human_intervention`: Always enforced `true` in MVP (`GuardrailViolationError` raised on destructive command patterns or schema violations)
