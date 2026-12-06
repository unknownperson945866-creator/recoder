# Recoder

Clean rebuild for Minecraft Fabric 1.21.11, Java 21 bytecode, and Simple Voice Chat 2.6.25.

## Intended features
- Capture the local microphone stream through the Simple Voice Chat client API.
- Capture received player voice through the Simple Voice Chat client API.
- Mix both streams into a WAV recording.
- Show a visible in-game recording indicator.
- Provide start, stop, and status controls.
- Save recordings in the game's `voice-recordings` directory.

## Build environment
- Minecraft 1.21.11
- Fabric Loader 0.18.1
- Fabric API 0.141.1+1.21.11
- Simple Voice Chat 2.6.25
- Java bytecode target 21
- Loom 1.19.2 / Gradle 9.8 build runtime

## Status
This repository is being rebuilt from a clean source tree. A CI build only verifies compilation and packaging; microphone capture, incoming audio, audio mixing, and Android/Zalith operation must be tested in-game before the mod is called ready.

Recording other players should only be done with their knowledge and consent. The recording indicator is intended to remain visible while recording.

## Upstream credit and licence
The project was informed by the GPL-3.0 project [simple-voice-chat-recording](https://github.com/AnimalRacional/simple-voice-chat-recording) by owmiao and Nalien. See `LICENSE` and `NOTICE`. Future adapted upstream code must retain its copyright notices and comply with GPL-3.0.
