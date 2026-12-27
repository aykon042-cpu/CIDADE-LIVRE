# NEXUS Android agent integration

## What is integrated

The Android automation client is pinned as a Git submodule at `android/llmdroid`:
- Upstream: https://github.com/Zabuddia/llmdroid
- Pinned upstream commit: `fd82d7c3ff8212ef6968d58f8d412c464b95e66c`
- Upstream license: GPL-3.0-only (see upstream LICENSE). Keep the license and attribution when redistributing modified builds.

This is a separate Android app project inside the NEXUS repository. It has not yet replaced the existing `android/` app, and its upstream launcher label remains LLMDroid until a branded fork is prepared.

## NEXUS gateway compatibility

The gateway exposes `POST /v1/chat/completions` for the agent client. It accepts the device token as `Authorization: Bearer <NEXUS_CLIENT_TOKEN>`, validates it on the server, and calls the configured OpenAI provider using the server-side `OPENAI_API_KEY`. The OpenAI secret is never placed in the APK.

The adapter ignores client-supplied system messages and enforces the NEXUS system prompt from Render. It uses the configured `OPENAI_MODEL` on the server; the model field sent by the Android app is informational.

## Configure the Android client

In LLMDroid > Settings:
1. Server URL: `https://nexus-gateway-5ws9.onrender.com`
2. API Key: the existing `NEXUS_CLIENT_TOKEN` value from Render. Never paste the OpenAI API key here.
3. Model: `nexus` (the gateway chooses the actual model).
4. Tap Test API.
5. Enable the Accessibility Service and grant microphone and overlay permissions only if you want those features.

Do not commit the device token into GitHub or share screenshots that reveal it.

## Portuguese voice status

- The agent's chat and system prompt are configured for Brazilian Portuguese at the gateway.
- The upstream wake phrase and bundled Vosk model are English-oriented. Wake-word detection and Vosk speech recognition are not Portuguese-ready out of the box.
- The app includes a Whisper-compatible STT option. The NEXUS gateway now proxies `/v1/audio/transcriptions` to OpenAI using the server-side key and forces Portuguese (`pt`). In LLMDroid Settings choose Whisper, set Whisper URL to `https://nexus-gateway-5ws9.onrender.com`, model to `whisper-1`, and keep the API Key set to the NEXUS device token. This enables Portuguese manual voice transcription; the always-on wake phrase detector remains English-oriented.
- Android TextToSpeech uses the voice/language installed on the phone; select Portuguese (Brazil) in Android text-to-speech settings if available.

## Build

GitHub Actions checks the backend and builds both Android projects. The LLMDroid build artifact is named `NEXUS-agent-base-debug-apk`. The upstream wrapper uses Gradle 9.2.1 while its Android Gradle Plugin is 8.13.0; CI uses Gradle 8.13 to match the AGP line. Build success is only confirmed after the workflow completes successfully.

The submodule is pinned, not tracking upstream automatically. To update it, intentionally move the gitlink to a reviewed upstream commit.
