# NEXUS — Assistente Pessoal Multi-IA

Aplicativo Android Kotlin/Jetpack Compose e gateway FastAPI. O objetivo é adaptar o motor OpenJarvis para uso pelo NEXUS, mantendo o projeto original separado.

## Estado atual
- Interface Android NEXUS em Jetpack Compose.
- Entrada por voz em português: permissão de microfone solicitada somente quando o usuário toca no botão MICROFONE.
- Chat por texto ligado ao gateway FastAPI.
- Gateway com adaptador para API OpenJarvis compatível com OpenAI Chat Completions, Gemini, OpenAI e endpoint customizado.
- Modo auto prioriza OpenJarvis quando configurado; depois tenta Gemini, OpenAI e custom.
- GitHub Actions compila APK debug e publica artefato por 14 dias.
- A entrada por voz preenche o campo de texto; a resposta falada, visão, memória persistente e automações Android ainda não estão implementadas.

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
Cadastre o secret `NEXUS_API_URL` no GitHub com a URL HTTPS do backend. O workflow roda em push ou manualmente em Actions > Android APK > Run workflow. Sem URL, o APK compila mas não conversa com IA.

## Segurança e permissões
- Não embutir chaves de provedores no APK.
- Usar HTTPS entre Android, gateway e OpenJarvis.
- O microfone é solicitado somente quando o usuário ativa a entrada por voz.
- Não solicitar câmera, contatos, localização ou acessibilidade nesta etapa.
- Exigir confirmação explícita antes de qualquer ação que altere dados, envie mensagens ou controle outros aplicativos.
