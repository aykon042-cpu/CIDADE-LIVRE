# Arquitetura NEXUS

Android Compose -> HTTPS POST /v1/chat -> FastAPI -> provedor -> resposta JSON -> app.

Provedores: Gemini, OpenAI e endpoint customizado compatível com OpenAI Chat Completions. O modo auto usa fallback sequencial, não votação/consenso.

Próximas etapas: autenticação e rate limit; persistência local com opção de apagar; voz com consentimento do microfone; envio de imagens; avaliação de modelo local; testes instrumentados no dispositivo.

Segurança: não embutir chaves no APK; usar HTTPS; restringir CORS; não registrar conversas ou segredos em logs; exigir confirmação para ações sensíveis.
