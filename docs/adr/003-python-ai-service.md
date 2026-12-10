# ADR-003: Independent Python FastAPI + LangGraph AI Service

- **Status:** Accepted
- **Context:** LLM orchestration, structured output validation, tool calling, and LangGraph state machines evolve fastest in Python, whereas NightWatch's core incident persistence and enterprise APIs are standardized on Java 21 Spring Boot. Using Spring AI would scatter AI logic into the Java monolith and forego LangGraph's explicit workflow graph.
- **Decision:** Run `ai-service/` as an independent Python 3.12 FastAPI service using LangChain, LangGraph, Pydantic v2, HTTPX, and Ollama. Prohibit Spring AI in the Java backend.
- **Alternatives Considered:** Implementing AI orchestration directly in Java via Spring AI or embedding Python subprocesses.
- **Consequences:** Clean language-native AI tooling, isolated failure domain (if `ai-service` or Ollama goes down, Java still ingests alerts and notifies engineers), and independent scaling/model swaps.
- **Trade-offs:** Introduces an internal network hop (`POST /internal/v1/analyze`) requiring token auth, correlation IDs, timeouts, and shared JSON schemas in `contracts/`.
