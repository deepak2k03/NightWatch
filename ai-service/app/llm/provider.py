from abc import ABC, abstractmethod

import httpx
import ollama
from langchain_core.messages import AIMessage, BaseMessage, HumanMessage, SystemMessage
from langchain_ollama import ChatOllama


class LLMProvider(ABC):
    """Abstraction over LLM providers (Ollama default; enterprise providers extensible)."""

    @property
    @abstractmethod
    def model_name(self) -> str:
        raise NotImplementedError

    @abstractmethod
    async def generate_json(self, messages: list[BaseMessage]) -> str:
        raise NotImplementedError

    @abstractmethod
    async def is_reachable(self) -> bool:
        raise NotImplementedError


class OllamaLLMProvider(LLMProvider):
    """Local Ollama provider using LangChain ChatOllama in JSON mode."""

    def __init__(
        self,
        base_url: str,
        model: str,
        temperature: float = 0.1,
        timeout_seconds: float = 40.0,
    ) -> None:
        self._base_url = base_url.rstrip("/")
        self._model = model
        self._temperature = temperature
        self._timeout = timeout_seconds
        self._chat = ChatOllama(
            base_url=self._base_url,
            model=self._model,
            temperature=temperature,
            format="json",
            num_ctx=4096,
            num_predict=400,
            client_kwargs={"timeout": timeout_seconds},
        )

    @property
    def model_name(self) -> str:
        return self._model

    async def generate_json(self, messages: list[BaseMessage]) -> str:
        # Qwen3 thinking models require explicit think=False to avoid CPU latency spikes
        if self._model.lower().startswith("qwen3"):
            client = ollama.AsyncClient(host=self._base_url, timeout=self._timeout)
            ollama_msgs = [self._to_ollama_message(m) for m in messages]
            res = await client.chat(
                model=self._model,
                messages=ollama_msgs,
                stream=False,
                think=False,
                format="json",
                options={
                    "temperature": self._temperature,
                    "num_ctx": 4096,
                    "num_predict": 400,
                },
            )
            return res.message.content or ""

        response = await self._chat.ainvoke(messages)
        content = response.content
        return content if isinstance(content, str) else str(content)

    @staticmethod
    def _to_ollama_message(msg: BaseMessage) -> dict[str, str]:
        if isinstance(msg, SystemMessage):
            role = "system"
        elif isinstance(msg, HumanMessage):
            role = "user"
        elif isinstance(msg, AIMessage):
            role = "assistant"
        else:
            role = "user"
        return {"role": role, "content": str(msg.content)}

    async def is_reachable(self) -> bool:
        try:
            async with httpx.AsyncClient(timeout=2.5) as client:
                resp = await client.get(f"{self._base_url}/api/tags")
                return resp.status_code == 200
        except httpx.HTTPError:
            return False
