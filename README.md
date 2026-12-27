# NEXUS — Assistente Pessoal Multi-IA

Aplicativo Android Kotlin/Jetpack Compose e gateway FastAPI para conversar com provedores de IA.

## Estado
- App Android com interface NEXUS e envio de mensagens ao gateway.
- Backend com Gemini, OpenAI e endpoint compatível com OpenAI.
- Modo auto usa fallback sequencial (Gemini -> OpenAI -> custom), não consenso entre modelos.
- GitHub Actions compila APK debug e publica artefato por 14 dias.
- Voz, visão, memória persistente, automações Android e modo offline ainda não implementados.

## Backend
Na pasta backend: `pip install -r requirements.txt` e `uvicorn main:app --host 0.0.0.0 --port 8000`.
Configure no ambiente do servidor `GEMINI_API_KEY`, `OPENAI_API_KEY` ou o trio `CUSTOM_API_KEY`, `CUSTOM_BASE_URL`, `CUSTOM_MODEL`. Nunca coloque chaves no app ou no Git.

## Render
Conecte o repositório no Render usando a branch `nexus-jarvis-rebuild` e o `render.yaml`. Configure as chaves em Environment e copie a URL HTTPS.

## APK
Cadastre o secret `NEXUS_API_URL` no GitHub com a URL HTTPS do backend. O workflow roda em push ou manualmente em Actions > Android APK > Run workflow. Sem URL, o APK compila mas não conversa com IA.

## Segurança
O gateway inicial ainda não tem autenticação de aplicativo nem rate limit. Não o divulgue publicamente com credenciais até adicionar essas proteções. Serviços gratuitos podem suspender ou alterar limites.
