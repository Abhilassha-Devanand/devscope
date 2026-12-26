import httpx
from utils.config import settings


class LLMClient:
    """
    Provider-agnostic LLM adapter supporting:
      - openai            (OpenAI Chat Completions API)
      - openai_compatible (Groq, OpenRouter, Together, Ollama, vLLM, etc.)
      - gemini            (Google Gemini REST API)
      - mock              (Offline deterministic mode)
    """

    def __init__(self) -> None:
        self.provider = settings.llm_provider
        self.model = settings.llm_model
        self.api_key = settings.llm_api_key
        self.base_url = settings.llm_base_url.rstrip("/")
        self.timeout = settings.llm_timeout_seconds

    @property
    def is_live_configured(self) -> bool:
        return self.provider in {"openai", "openai_compatible", "gemini"} and bool(self.api_key)

    def get_provider_summary(self) -> dict[str, str | bool]:
        return {
            "provider": self.provider,
            "configured": self.is_live_configured,
            "model": self.model or ("smart-local-engine" if not self.is_live_configured else "default"),
        }

    async def chat(
        self,
        system_prompt: str,
        history: list[dict[str, str]],
        user_message: str,
    ) -> str | None:
        if not self.is_live_configured:
            return None

        try:
            if self.provider in {"openai", "openai_compatible"}:
                url = (
                    f"{self.base_url}/chat/completions"
                    if self.base_url
                    else "https://api.openai.com/v1/chat/completions"
                )
                model = self.model or "gpt-4o-mini"
                messages = [{"role": "system", "content": system_prompt}]
                for turn in history[-10:]:
                    role = "assistant" if turn.get("role") == "assistant" else "user"
                    messages.append({"role": role, "content": turn.get("content", "")})
                if not messages or messages[-1]["content"] != user_message:
                    messages.append({"role": "user", "content": user_message})

                async with httpx.AsyncClient(timeout=self.timeout) as client:
                    resp = await client.post(
                        url,
                        headers={
                            "Authorization": f"Bearer {self.api_key}",
                            "Content-Type": "application/json",
                        },
                        json={"model": model, "messages": messages, "temperature": 0.5},
                    )
                    resp.raise_for_status()
                    data = resp.json()
                    return data["choices"][0]["message"]["content"].strip()

            if self.provider == "gemini":
                model = self.model or "gemini-3.5-flash-lite"
                url = f"https://generativelanguage.googleapis.com/v1beta/models/{model}:generateContent"
                contents = []
                for turn in history[-10:]:
                    role = "model" if turn.get("role") == "assistant" else "user"
                    contents.append({"role": role, "parts": [{"text": turn.get("content", "")}]})
                if not contents or contents[-1]["parts"][0]["text"] != user_message:
                    contents.append({"role": "user", "parts": [{"text": user_message}]})

                async with httpx.AsyncClient(timeout=self.timeout) as client:
                    resp = await client.post(
                        url,
                        headers={"x-goog-api-key": self.api_key, "Content-Type": "application/json"},
                        json={
                            "system_instruction": {"parts": [{"text": system_prompt}]},
                            "contents": contents,
                            "generationConfig": {"temperature": 0.5},
                        },
                    )
                    resp.raise_for_status()
                    data = resp.json()
                    return data["candidates"][0]["content"]["parts"][0]["text"].strip()
        except Exception as exc:
            print(f"[LLMClient] {self.provider} call failed: {type(exc).__name__}")
            return None

        return None


llm_client = LLMClient()
