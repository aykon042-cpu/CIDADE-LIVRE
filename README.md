# NEXUS — Assistente Pessoal Multi-IA

Aplicativo Android Kotlin/Jetpack Compose e gateway FastAPI. O objetivo é adaptar o motor OpenJarvis para uso pelo NEXUS, mantendo o projeto original separado.

## Estado atual
- Interface Android NEXUS em Jetpack Compose.
- Entrada por voz em português: permissão de microfone solicitada somente quando o usuário toca no botão MICROFONE.
- Chat por texto ligado ao gateway FastAPI.
- Gateway com adaptador para API OpenJarvis compatível com OpenAI Chat Completions, Gemini, OpenAI e endpoint customizado.
- Memória SQLite isolada por identificador de instalação/conversa, testes automatizados e status de provedores.
- Respostas faladas via Android TextToSpeech (TTS).
- Modo auto prioriza OpenJarvis quando configurado; depois tenta Gemini, OpenAI e custom.
- GitHub Actions compila APK debug e publica artefato por 14 dias.
- A entrada por voz preenche o campo de texto; a resposta pode ser lida em voz alta pelo TTS.
- Memória de conversas no servidor é isolada por conversation_id. Persistência entre deploys exige disco/DB persistente configurado.

## Motor OpenJarvis
O projeto original é https://github.com/open-jarvis/OpenJarvis. Ele oferece um servidor API compatível com OpenAI. Execute o servidor OpenJarvis separadamente e configure no ambiente do backend NEXUS:
- OPENJARVIS_BASE_URL: URL base do servidor, incluindo /v1 (por exemplo, https://seu-servidor/v1).
- OPENJARVIS_MODEL: identificador exato listado por GET /v1/models.
- OPENJARVIS_API_KEY: opcional; use quando o servidor OpenJarvis exigir autenticação.

O NEXUS chama POST /chat/completions no endereço base informado. O motor não é embutido no APK: ele roda no servidor ou computador que hospeda OpenJarvis.

## Backend
Na pasta backend: `pip install -r requirements.txt` e `uvicorn main:app --host 0.0.0.0 --port 8000`.
Configure as chaves e URLs no ambiente do servidor. Nunca coloque chaves no app ou no Git.

## Render
Conecte o repositório no Render usando a branch `nexus-jarvis-rebuild` e o `render.yaml`. Configure as variáveis em Environment e copie a URL HTTPS.

## APK
Cadastre os secrets `NEXUS_API_URL` (URL HTTPS do backend) e `NEXUS_CLIENT_TOKEN` no GitHub. O workflow executa testes do backend antes de compilar o APK. Sem esses secrets, o APK pode compilar, mas não autenticará/conversará com o gateway.

## Segurança e permissões
- Não embutir chaves de provedores no APK.
- Usar HTTPS entre Android, gateway e OpenJarvis.
- O microfone é solicitado somente quando o usuário ativa a entrada por voz.
- Não solicitar câmera, contatos, localização ou acessibilidade nesta etapa.
- Exigir confirmação explícita antes de qualquer ação que altere dados, envie mensagens ou controle outros aplicativos.


## Limitações antes de disponibilizar
- O token estático compilado no APK serve apenas para testes privados e pode ser extraído. Antes de distribuição pública, implementar cadastro de dispositivo/usuário com credenciais revogáveis.
- O backend é apenas um adaptador para API OpenAI-compatível; não inclui o runtime completo do OpenJarvis.
- SQLite só é persistente se o caminho estiver em disco persistente. O filesystem gratuito de muitos hosts é efêmero.
- Câmera, visão, automações e ações no sistema Android ainda não foram implementadas; não há permissões excessivas solicitadas.
- Veja `backend/README.md` e `docs/ANDROID_SECURITY_AND_ROADMAP.md`.


NEXUS local AI build: LiteRT-LM integration is under CI validation.


## NEXUS Android AI routing

The Android app routes chat through the authenticated NEXUS Gateway. Experimental on-device Qwen download mode was removed because it was not a verified supported runtime; provider availability is reported by the gateway.


## Android agent base

The separate LLMDroid automation client is pinned at [`android/llmdroid`](android/llmdroid). See [the integration and setup guide](docs/LLMDROID_INTEGRATION.md) before installing or distributing it.
