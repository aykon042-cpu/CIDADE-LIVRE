# Arquitetura NEXUS

Android Compose -> HTTPS POST /v1/chat -> FastAPI gateway -> OpenJarvis / Gemini / OpenAI / custom -> resposta JSON -> app.

## Motor OpenJarvis
O adaptador NEXUS usa a API oficial compatível com OpenAI Chat Completions do OpenJarvis:
- Base URL configurável por OPENJARVIS_BASE_URL (normalmente terminando em /v1).
- Modelo definido por OPENJARVIS_MODEL, obtido em GET /v1/models.
- Chave opcional em OPENJARVIS_API_KEY quando o servidor exigir autenticação.
- O gateway envia POST /chat/completions com stream=false.
- Modo auto tenta OpenJarvis primeiro e faz fallback para Gemini, OpenAI e custom.

O OpenJarvis permanece um serviço separado. O APK Android não executa diretamente o runtime Python nem baixa modelos grandes para o celular.

## Permissões
A permissão RECORD_AUDIO está declarada no Manifest. O Android só solicita autorização quando a pessoa toca no botão MICROFONE. Nesta fase, reconhecimento de fala usa o serviço de reconhecimento disponível no dispositivo e preenche o campo de mensagem. Não há gravação contínua em segundo plano.

## Próximas etapas
1. Validar compilação e fluxo de voz no APK.
2. Conectar um servidor OpenJarvis real e validar GET /health, GET /v1/models e POST /v1/chat/completions.
3. Adicionar resposta falada (TextToSpeech) com controle de ativação.
4. Implementar memória persistente com opção de visualizar e apagar.
5. Adicionar visão/câmera somente após consentimento contextual.
6. Adicionar automações Android via APIs oficiais e confirmações por ação.

## Segurança
Não embutir chaves no APK; usar HTTPS; restringir CORS; não registrar conversas ou segredos em logs; exigir confirmação para ações sensíveis. Não habilitar Accessibility Service ou permissões amplas sem uma função definida e consentimento explícito.
