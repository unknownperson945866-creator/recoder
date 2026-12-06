# Recoder — Simple Voice Chat Recorder

A Fabric client-side recorder for Minecraft 1.21.11 and Simple Voice Chat API 2.6.25, designed to run in desktop and Android Java launchers such as Zalith.

## Current implementation

- Uses the Simple Voice Chat client API.
- Captures local microphone PCM frames and received player voice PCM frames.
- Combines both sources into one 48 kHz, 16-bit mono WAV timeline.
- Uses a visible in-game recording indicator.
- Local commands: `/recorder start`, `/recorder stop`, and `/recorder status`.
- Saves files under `.minecraft/voice-recordings/`.

## Important

This is an early port/reimplementation stage. It has not yet been validated in Zalith or against a live server. Do not treat the first CI build as proof of runtime audio compatibility. Recording other players should only be used with their knowledge and consent; the in-game indicator is always shown while recording.

## Build

Requires JDK 21 and Gradle 8.14.3 or compatible.

```bash
gradle build
```

The remapped mod jar will be in `build/libs/`.

## Credits and licensing

The recording design was informed by the GPL-3.0 project [simple-voice-chat-recording](https://github.com/AnimalRacional/simple-voice-chat-recording) by owmiao and Nalien. This repository preserves the upstream copyright notice and GPL-3.0 license. This initial Fabric client implementation is a new integration and does not copy the original NeoForge implementation files.
