# NEXUS Android integration notes

## Current permissions

The app requests microphone permission only when the user taps the microphone control. Android speech recognition uses the system recognizer. Camera, contacts, location, SMS, accessibility and background microphone permissions are not requested.

## Security limitation before public release

A static `NEXUS_CLIENT_TOKEN` compiled into an APK can be extracted. It is not a secure per-user identity. Before public distribution, implement device enrollment or user sign-in that issues revocable per-install credentials, store them in Android Keystore, and add server-side revocation and abuse controls. Never ship provider API keys in the APK.

## Remaining Android work

- Persist a random installation ID and send it as `conversation_id` (identifier for memory separation only, not authentication).
- Add server connection/provider status and memory controls to settings.
- Add clear-memory confirmation.
- Add camera permission only alongside a user-activated camera feature.
- Add confirmation UI before external or destructive operations.
- Add physical-device instrumentation tests.
- Configure secure release signing before publishing a release APK.

## OpenJarvis

OpenJarvis is a separate local-first AI framework. NEXUS currently has an adapter for an OpenAI-compatible API; it does not yet embed the complete original framework or all of its agents/tools.
