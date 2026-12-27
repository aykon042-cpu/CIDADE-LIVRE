from fastapi import FastAPI
from pydantic import BaseModel

app = FastAPI(title="NEXUS Gateway", version="0.1.0")

class ChatRequest(BaseModel):
    message: str
    mode: str = "auto"

class ChatResponse(BaseModel):
    reply: str
    provider: str
    configured: bool

@app.get("/health")
def health():
    return {"status": "ok", "service": "nexus-gateway"}

@app.post("/v1/chat", response_model=ChatResponse)
def chat(payload: ChatRequest):
    # Integração de provedores será adicionada após configurar credenciais seguras.
    return ChatResponse(
        reply="O gateway NEXUS está ativo, mas nenhum provedor de IA foi configurado ainda.",
        provider="none",
        configured=False
    )
