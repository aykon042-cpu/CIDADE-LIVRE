# NEXUS — Assistente Pessoal Multi-IA

**NEXUS** (Neural EXecutive Unified System) é o nome do projeto do assistente Android inspirado em interfaces holográficas de ficção científica, com identidade visual azul e vermelha.

## Objetivo
Criar um assistente Android com conversa por texto e voz, memória local, visão por imagem e integração multi-IA por um backend seguro.

## Estado atual
Este repositório inicia a reconstrução do projeto. O código do jogo Cidade Livre será substituído nesta nova linha de desenvolvimento; a branch `main` permanece preservada como cópia de segurança.

## Estrutura
- `android/`: aplicativo Android Kotlin + Jetpack Compose.
- `backend/`: gateway FastAPI para provedores de IA.
- `docs/`: arquitetura, segurança e plano de testes.

## Segurança
- Nunca coloque chaves de provedores no APK.
- Configure segredos apenas no ambiente do backend.
- Não publique tokens reais no GitHub.
- O modo offline dependerá de um modelo local compatível e da capacidade do dispositivo.

## Próximos marcos
1. MVP Android com interface NEXUS e conversa.
2. Backend seguro e primeiro provedor gratuito disponível.
3. Voz, memória e análise de imagens.
4. Testes no Samsung Galaxy S20 FE.
5. Build APK via GitHub Actions.
