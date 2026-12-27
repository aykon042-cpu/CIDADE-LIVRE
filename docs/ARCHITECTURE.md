# Arquitetura NEXUS

## Aplicativo Android
Kotlin, Jetpack Compose e Material 3. A interface apresenta núcleo animado, estado de escuta/pensamento/fala, conversa e acesso a configurações.

## Backend
FastAPI atua como gateway. O aplicativo conversa apenas com o backend; as chaves dos provedores ficam em variáveis de ambiente no servidor.

## Multi-IA
Adaptadores independentes por provedor, seleção automática por disponibilidade/capacidade e fallback. Comparação/consenso será implementado em etapa posterior, com limites de custo e tempo.

## Privacidade e permissões
Microfone e câmera só serão usados após ação e permissão explícitas. Memória local terá opção de limpar. Nenhuma automação poderá contornar bloqueios ou permissões do Android.

## Modos planejados
- NEXUS: assistente geral.
- LEGION: delegação/comparação multi-modelo.
- VISION: análise de imagem.
- OFFLINE: funções locais quando houver modelo instalado.
