import hmac
import json
import os
import re
import time
import secrets
from collections import defaultdict, deque
from typing import Literal
from urllib.error import HTTPError, URLError
from urllib.request import Request, urlopen

from fastapi import FastAPI, File, Form, Header, HTTPException, Request as FastAPIRequest, UploadFile
from fastapi.middleware.cors import CORSMiddleware
from pydantic import BaseModel, Field

from memory_store import (
    clear_memory,
    memory_status,
    normalize_conversation_id,
    recent_messages,
    save_exchange,
)

app = FastAPI(title="NEXUS Gateway", version="0.6.0")
app.add_middleware(
    CORSMiddleware,
    allow_origins=[v.strip() for v in os.getenv("CORS_ORIGINS", "").split(",") if v.strip()],
    allow_credentials=False,
    allow_methods=["GET", "POST", "DELETE"],
    allow_headers=["Content-Type", "Authorization", "X-Nexus-Token"],
)

SYSTEM_PROMPT = os.getenv(
    "NEXUS_SYSTEM_PROMPT",
    "Você é NEXUS, um assistente pessoal em português do Brasil. "
    "Seja claro, prestativo e honesto. Nunca afirme que executou ações que não executou. "
    "Peça confirmação antes de ações externas, destrutivas, compras, mensagens ou alterações de dados. "
    "Não solicite nem revele senhas, tokens ou chaves. Quando não souber, diga isso claramente.",
)

class ChatRequest(BaseModel):
    message: str = Field(min_length=1, max_length=12000)
    mode: Literal["auto", "openjarvis", "gemini", "groq", "openai", "custom"] = "auto"
    conversation_id: str = Field(default="default", min_length=1, max_length=80)

class ChatResponse(BaseModel):
    reply: str
    provider: str
    configured: bool
    conversation_id: str

class CompatibleMessage(BaseModel):
    role: Literal["system", "user", "assistant"]
    content: str = Field(min_length=1, max_length=12000)

class CompatibleChatRequest(BaseModel):
    model: str = "nexus"
    messages: list[CompatibleMessage] = Field(min_length=1, max_length=40)
    stream: bool = False

_requests = defaultdict(deque)
RATE_LIMIT = int(os.getenv("NEXUS_RATE_LIMIT", "20"))
RATE_WINDOW = 60

def authorize_and_limit(request: FastAPIRequest, supplied_token: str | None):
    expected = os.getenv("NEXUS_CLIENT_TOKEN", "").strip()
    if not expected:
        raise HTTPException(status_code=503, detail="Gateway sem NEXUS_CLIENT_TOKEN configurado.")
    if not supplied_token or not hmac.compare_digest(supplied_token, expected):
        raise HTTPException(status_code=401, detail="Acesso não autorizado.")
    ip = request.client.host if request.client else "unknown"
    now = time.monotonic()
    bucket = _requests[ip]
    while bucket and now - bucket[0] > RATE_WINDOW:
        bucket.popleft()
    if len(bucket) >= RATE_LIMIT:
        raise HTTPException(status_code=429, detail="Limite temporário de solicitações atingido.")
    bucket.append(now)

def post_json(url, payload, headers=None):
    req = Request(
        url,
        data=json.dumps(payload).encode("utf-8"),
        headers={"Content-Type": "application/json", **(headers or {})},
        method="POST",
    )
    try:
        with urlopen(req, timeout=55) as response:
            return json.loads(response.read().decode("utf-8"))
    except HTTPError as exc:
        # Avoid returning provider response bodies, which can contain sensitive details.
        raise RuntimeError(f"provedor respondeu HTTP {exc.code}") from exc
    except (URLError, TimeoutError, json.JSONDecodeError) as exc:
        raise RuntimeError("falha de conexão ou resposta inválida do provedor") from exc

def gemini(message, history=None):
    key = os.getenv("GEMINI_API_KEY", "").strip()
    if not key:
        raise RuntimeError("Gemini não configurado")
    model = os.getenv("GEMINI_MODEL", "gemini-2.0-flash")
    url = f"https://generativelanguage.googleapis.com/v1beta/models/{model}:generateContent?key={key}"
    contents = []
    for item in history or []:
        contents.append({
            "role": "user" if item["role"] == "user" else "model",
            "parts": [{"text": item["content"]}],
        })
    contents.append({"role": "user", "parts": [{"text": message}]})
    data = post_json(url, {
        "system_instruction": {"parts": [{"text": SYSTEM_PROMPT}]},
        "contents": contents,
    })
    try:
        return data["candidates"][0]["content"]["parts"][0]["text"]
    except (KeyError, IndexError, TypeError):
        raise RuntimeError("resposta inesperada do Gemini")

def compatible(message, provider, history=None):
    if provider == "openjarvis":
        key = os.getenv("OPENJARVIS_API_KEY", "").strip()
        base = os.getenv("OPENJARVIS_BASE_URL", "").rstrip("/")
        model = os.getenv("OPENJARVIS_MODEL", "").strip()
        if not base or not model:
            raise RuntimeError("OpenJarvis não configurado")
        headers = {"Authorization": "Bearer " + key} if key else {}
    elif provider == "groq":
        key = os.getenv("GROQ_API_KEY", "").strip()
        base = "https://api.groq.com/openai/v1"
        model = os.getenv("GROQ_MODEL", "llama-3.3-70b-versatile").strip()
        if not key:
            raise RuntimeError("Groq não configurado")
        headers = {"Authorization": "Bearer " + key}
    elif provider == "openai":
        key = os.getenv("OPENAI_API_KEY", "").strip()
        base = os.getenv("OPENAI_BASE_URL", "https://api.openai.com/v1").rstrip("/")
        model = os.getenv("OPENAI_MODEL", "gpt-4o-mini")
        if not key:
            raise RuntimeError("OpenAI não configurado")
        headers = {"Authorization": "Bearer " + key}
    else:
        key = os.getenv("CUSTOM_API_KEY", "").strip()
        base = os.getenv("CUSTOM_BASE_URL", "").rstrip("/")
        model = os.getenv("CUSTOM_MODEL", "").strip()
        if not key or not base or not model:
            raise RuntimeError("provedor customizado não configurado")
        headers = {"Authorization": "Bearer " + key}

    messages = [{"role": "system", "content": SYSTEM_PROMPT}]
    messages.extend({"role": item["role"], "content": item["content"]} for item in (history or []))
    messages.append({"role": "user", "content": message})
    data = post_json(base + "/chat/completions", {
        "model": model,
        "messages": messages,
        "stream": False,
    }, headers)
    try:
        content = data["choices"][0]["message"]["content"]
        if isinstance(content, list):
            content = "".join(part.get("text", "") for part in content if isinstance(part, dict))
        if not isinstance(content, str) or not content.strip():
            raise ValueError("empty content")
        return content
    except (KeyError, IndexError, TypeError, ValueError):
        raise RuntimeError(f"resposta inesperada de {provider}")

def configured_providers():
    return {
        "openjarvis": bool(os.getenv("OPENJARVIS_BASE_URL", "").strip() and os.getenv("OPENJARVIS_MODEL", "").strip()),
        "gemini": bool(os.getenv("GEMINI_API_KEY", "").strip()),
        "groq": bool(os.getenv("GROQ_API_KEY", "").strip()),
        "openai": bool(os.getenv("OPENAI_API_KEY", "").strip()),
        "custom": bool(os.getenv("CUSTOM_API_KEY", "").strip() and os.getenv("CUSTOM_BASE_URL", "").strip() and os.getenv("CUSTOM_MODEL", "").strip()),
    }

def validate_conversation(value):
    try:
        return normalize_conversation_id(value)
    except ValueError as exc:
        raise HTTPException(status_code=422, detail=str(exc)) from exc

@app.get("/")
def root():
    return {"service": "NEXUS Gateway", "health": "/health", "api_version": app.version}

@app.get("/health")
def health():
    return {"status": "ok", "service": "nexus-gateway", "version": app.version}

@app.get("/v1/status")
def status():
    providers = configured_providers()
    configured = [name for name, enabled in providers.items() if enabled]
    return {
        "service": "NEXUS Gateway",
        "version": app.version,
        "memory_enabled": os.getenv("NEXUS_MEMORY_ENABLED", "true").strip().lower() == "true",
        "providers": providers,
        "configured_provider_names": configured,
        "any_provider_configured": bool(configured),
        "recommended_setup": None if providers["openai"] else "Configure OPENAI_API_KEY in Render Environment. NEXUS uses OpenAI GPT as its only automatic provider.",
    }

@app.get("/v1/providers")
def providers():
    return configured_providers()

@app.get("/v1/memory")
def get_memory(
    request: FastAPIRequest,
    conversation_id: str = "default",
    nexus_token: str | None = Header(default=None, alias="X-Nexus-Token"),
):
    authorize_and_limit(request, nexus_token)
    return memory_status(validate_conversation(conversation_id))

@app.delete("/v1/memory")
def delete_memory(
    request: FastAPIRequest,
    conversation_id: str = "default",
    nexus_token: str | None = Header(default=None, alias="X-Nexus-Token"),
):
    authorize_and_limit(request, nexus_token)
    return clear_memory(validate_conversation(conversation_id))

@app.post("/v1/chat", response_model=ChatResponse)
def chat(
    payload: ChatRequest,
    request: FastAPIRequest,
    nexus_token: str | None = Header(default=None, alias="X-Nexus-Token"),
):
    authorize_and_limit(request, nexus_token)
    conversation_id = validate_conversation(payload.conversation_id)
    memory_enabled = os.getenv("NEXUS_MEMORY_ENABLED", "true").lower() == "true"
    history = recent_messages(limit=12, conversation_id=conversation_id) if memory_enabled else []
    order = [payload.mode] if payload.mode != "auto" else ["openai"]
    failures = []
    for name in order:
        try:
            answer = gemini(payload.message, history) if name == "gemini" else compatible(payload.message, name, history)
            if memory_enabled:
                save_exchange(payload.message, answer, conversation_id)
            return ChatResponse(
                reply=answer,
                provider=name,
                configured=True,
                conversation_id=conversation_id,
            )
        except RuntimeError as exc:
            failures.append(f"{name}: {str(exc)[:160]}")
            if payload.mode != "auto":
                raise HTTPException(status_code=503, detail=f"Motor {name} indisponível: {exc}") from exc
    providers_now = configured_providers()
    if not any(providers_now.values()):
        detail = (
            "Nenhum provedor de IA está configurado no Render. "
            "Adicione GEMINI_API_KEY ou GROQ_API_KEY (opção inicial) ou configure OPENJARVIS_BASE_URL + OPENJARVIS_MODEL, "
            "OPENAI_API_KEY ou CUSTOM_API_KEY + CUSTOM_BASE_URL + CUSTOM_MODEL."
        )
    else:
        detail = "Os provedores configurados não responderam: " + "; ".join(failures)
    raise HTTPException(status_code=503, detail=detail)

 
@app.post("/v1/chat/completions")
def compatible_chat_completions(
    payload: CompatibleChatRequest,
    request: FastAPIRequest,
    authorization: str | None = Header(default=None, alias="Authorization"),
):
    """OpenAI-compatible adapter for the Android LLMDroid client.

    The Android app sends the NEXUS device token as a Bearer credential.
    The real OpenAI key remains only on the Render server.
    """
    scheme, _, supplied_token = (authorization or "").partition(" ")
    if scheme.lower() != "bearer":
        supplied_token = ""
    authorize_and_limit(request, supplied_token)

    messages = [item.model_dump() for item in payload.messages]
    history = [
        {"role": item["role"], "content": item["content"]}
        for item in messages if item["role"] in ("user", "assistant")
    ]
    current_index = next(
        (i for i in range(len(history) - 1, -1, -1) if history[i]["role"] == "user"),
        None,
    )
    if current_index is None:
        raise HTTPException(status_code=422, detail="A conversa precisa conter uma mensagem do usuário.")
    current = history[current_index]["content"]
    prior = history[:current_index]
    answer = compatible(current, "openai", prior)

    conversation_id = "llmdroid-default"
    if os.getenv("NEXUS_MEMORY_ENABLED", "true").strip().lower() == "true":
        save_exchange(current, answer, conversation_id)

    return {
        "id": "nexus-chat-completion",
        "object": "chat.completion",
        "created": int(time.time()),
        "model": os.getenv("OPENAI_MODEL", "gpt-4o-mini"),
        "choices": [{
            "index": 0,
            "message": {"role": "assistant", "content": answer},
            "finish_reason": "stop",
        }],
    }

 
@app.post("/v1/audio/transcriptions")
def nexus_audio_transcription(
    request: FastAPIRequest,
    file: UploadFile = File(...),
    model: str = Form(default="whisper-1"),
    authorization: str | None = Header(default=None, alias="Authorization"),
):
    """Portuguese speech-to-text proxy; the OpenAI key stays on Render."""
    scheme, _, supplied_token = (authorization or "").partition(" ")
    if scheme.lower() != "bearer":
        supplied_token = ""
    authorize_and_limit(request, supplied_token)

    audio = file.file.read(25 * 1024 * 1024 + 1)
    if not audio or len(audio) > 25 * 1024 * 1024:
        raise HTTPException(status_code=413, detail="Áudio vazio ou maior que 25 MB.")
    key = os.getenv("OPENAI_API_KEY", "").strip()
    if not key:
        raise HTTPException(status_code=503, detail="Transcrição não configurada no servidor.")

    boundary = "----NEXUS" + secrets.token_hex(16)
    filename = (file.filename or "audio.wav").replace('"', "")
    content_type = file.content_type or "audio/wav"
    parts = [
        f"--{boundary}\r\nContent-Disposition: form-data; name=\"model\"\r\n\r\nwhisper-1\r\n".encode(),
        f"--{boundary}\r\nContent-Disposition: form-data; name=\"language\"\r\n\r\npt\r\n".encode(),
        (
            f"--{boundary}\r\nContent-Disposition: form-data; name=\"file\"; "
            f"filename=\"{filename}\"\r\nContent-Type: {content_type}\r\n\r\n"
        ).encode() + audio + b"\r\n",
        f"--{boundary}--\r\n".encode(),
    ]
    req = Request(
        "https://api.openai.com/v1/audio/transcriptions",
        data=b"".join(parts),
        headers={
            "Authorization": "Bearer " + key,
            "Content-Type": "multipart/form-data; boundary=" + boundary,
        },
        method="POST",
    )
    try:
        with urlopen(req, timeout=90) as response:
            result = json.loads(response.read().decode("utf-8"))
    except HTTPError as exc:
        raise HTTPException(status_code=502, detail=f"Serviço de transcrição respondeu HTTP {exc.code}.") from exc
    except (URLError, TimeoutError, json.JSONDecodeError) as exc:
        raise HTTPException(status_code=502, detail="Falha ao transcrever o áudio.") from exc
    text = result.get("text")
    if not isinstance(text, str) or not text.strip():
        raise HTTPException(status_code=502, detail="A transcrição retornou vazia.")
    return {"text": text}
