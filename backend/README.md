# NEXUS Gateway

FastAPI gateway that connects the Android client to an OpenAI-compatible OpenJarvis API server and optional cloud providers.

## Run locally

```bash
python -m venv .venv
. .venv/bin/activate
pip install -r requirements.txt
export NEXUS_CLIENT_TOKEN="$(python -c 'import secrets; print(secrets.token_urlsafe(32))')"
export NEXUS_MEMORY_DB="./data/nexus_memory.sqlite3"
uvicorn main:app --host 127.0.0.1 --port 8000
```

Set provider credentials as environment variables. Never commit secrets or put provider API keys in the Android app.

## OpenJarvis connection

NEXUS does not embed OpenJarvis inside Android. Run the official OpenJarvis stack separately on a trusted computer/server, expose its documented OpenAI-compatible API over HTTPS, then set `OPENJARVIS_BASE_URL` (API base including `/v1`), `OPENJARVIS_MODEL` (exact model ID returned by `GET /v1/models`) and `OPENJARVIS_API_KEY` if required.

The gateway calls `POST {OPENJARVIS_BASE_URL}/chat/completions`. Confirm this endpoint and model ID against the installed OpenJarvis version. NEXUS is an adapter, not the full OpenJarvis agent stack.

## API

- `GET /health`: liveness only.
- `GET /v1/status`: provider configuration and memory status (no secrets).
- `GET /v1/providers`: configured provider flags.
- `POST /v1/chat`: JSON `{ "message": "...", "mode": "auto", "conversation_id": "device-install-id" }`; requires `X-Nexus-Token`.
- `GET /v1/memory?conversation_id=...`: count and last timestamp.
- `DELETE /v1/memory?conversation_id=...`: delete only that conversation.

Conversation IDs are validated and memory is isolated per ID. They are not authentication credentials. Production still needs per-device enrollment/authentication and shared rate limiting.

## Memory persistence

Set `NEXUS_MEMORY_DB` to a persistent mounted disk path. Container-local filesystems can be ephemeral; SQLite history may be lost after restart/redeploy without a persistent disk. Back up the database and restrict disk access.

## Tests

```bash
python -m unittest discover -s tests -v
```

## JARVIS 3.2 provider compatibility

The Android client follows the JARVIS-style provider selector and fallback pattern while keeping provider credentials on the gateway. Supported modes: auto, Gemini, Groq, OpenJarvis-compatible, OpenAI-compatible, and custom OpenAI-compatible endpoint. In auto mode, Gemini and Groq are attempted before the other configured providers. Add keys only as Render environment secrets; never put them in the APK or Git.

For a no-cost starting point, create a provider key in Google AI Studio or Groq Console and add `GEMINI_API_KEY` or `GROQ_API_KEY` to the existing Render web service. Provider free tiers, availability, and quotas are controlled by the provider. JARVIS desktop/Android Rust and Tauri modules are not copied wholesale into this FastAPI gateway; only compatible provider behavior is adapted here.
