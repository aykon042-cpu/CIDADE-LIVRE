import os, json
from typing import Literal
from urllib.request import Request, urlopen
from urllib.error import HTTPError, URLError
from fastapi import FastAPI, HTTPException
from fastapi.middleware.cors import CORSMiddleware
from pydantic import BaseModel, Field

app=FastAPI(title="NEXUS Gateway",version="0.2.0")
app.add_middleware(CORSMiddleware,allow_origins=os.getenv("CORS_ORIGINS","*").split(","),allow_credentials=False,allow_methods=["GET","POST"],allow_headers=["Content-Type","Authorization"])

class ChatRequest(BaseModel):
 message:str=Field(min_length=1,max_length=12000)
 mode:Literal["auto","gemini","openai","custom"]="auto"
class ChatResponse(BaseModel):
 reply:str
 provider:str
 configured:bool

def post_json(url,payload,headers=None):
 req=Request(url,data=json.dumps(payload).encode(),headers={"Content-Type":"application/json",**(headers or {})},method="POST")
 try:
  with urlopen(req,timeout=55) as response: return json.loads(response.read().decode())
 except HTTPError as exc: raise HTTPException(status_code=502,detail="Erro do provedor: "+exc.read().decode(errors="replace")[:800])
 except (URLError,TimeoutError) as exc: raise HTTPException(status_code=502,detail=f"Falha de conexão: {exc}")

def gemini(message):
 key=os.getenv("GEMINI_API_KEY","").strip()
 if not key: raise RuntimeError("GEMINI_API_KEY ausente")
 model=os.getenv("GEMINI_MODEL","gemini-2.0-flash")
 url=f"https://generativelanguage.googleapis.com/v1beta/models/{model}:generateContent?key={key}"
 data=post_json(url,{"contents":[{"parts":[{"text":message}]}]})
 try: return data["candidates"][0]["content"]["parts"][0]["text"]
 except (KeyError,IndexError,TypeError): raise HTTPException(status_code=502,detail="Resposta inesperada do Gemini")

def compatible(message,provider):
 if provider=="openai":
  key=os.getenv("OPENAI_API_KEY","").strip(); base=os.getenv("OPENAI_BASE_URL","https://api.openai.com/v1").rstrip("/"); model=os.getenv("OPENAI_MODEL","gpt-4o-mini")
 else:
  key=os.getenv("CUSTOM_API_KEY","").strip(); base=os.getenv("CUSTOM_BASE_URL","").rstrip("/"); model=os.getenv("CUSTOM_MODEL","").strip()
 if not key or not base or not model: raise RuntimeError(f"Configuração de {provider} ausente")
 data=post_json(base+"/chat/completions",{"model":model,"messages":[{"role":"user","content":message}]},{"Authorization":"Bearer "+key})
 try: return data["choices"][0]["message"]["content"]
 except (KeyError,IndexError,TypeError): raise HTTPException(status_code=502,detail=f"Resposta inesperada de {provider}")

@app.get("/")
def root(): return {"service":"NEXUS Gateway","health":"/health","docs":"/docs"}
@app.get("/health")
def health(): return {"status":"ok","service":"nexus-gateway","version":app.version}
@app.get("/v1/providers")
def providers():
 return {"gemini":bool(os.getenv("GEMINI_API_KEY")),"openai":bool(os.getenv("OPENAI_API_KEY")),"custom":bool(os.getenv("CUSTOM_API_KEY") and os.getenv("CUSTOM_BASE_URL") and os.getenv("CUSTOM_MODEL"))}
@app.post("/v1/chat",response_model=ChatResponse)
def chat(payload:ChatRequest):
 order=[payload.mode] if payload.mode!="auto" else ["gemini","openai","custom"]
 errors=[]
 for name in order:
  try:
   answer=gemini(payload.message) if name=="gemini" else compatible(payload.message,name)
   return ChatResponse(reply=answer,provider=name,configured=True)
  except RuntimeError as exc: errors.append(str(exc))
 if payload.mode=="auto": raise HTTPException(status_code=503,detail="Nenhum provedor configurado. "+"; ".join(errors))
 raise HTTPException(status_code=503,detail="Provedor indisponível. "+"; ".join(errors))
