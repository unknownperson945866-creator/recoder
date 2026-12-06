# Recoder — Fabric Simple Voice Chat Recorder

Recoder is a client-side Fabric mod targeting **Minecraft 1.21.11**, **Java 21**, and **Simple Voice Chat 2.6.25**. It is intended for desktop and Android Java launchers, including Zalith Launcher.

## Recording features

- Captures the local microphone audio from Simple Voice Chat's client microphone event.
- Captures incoming player voice from Simple Voice Chat's client receive events.
- Mixes the PCM streams into one 48 kHz, 16-bit mono WAV file.
- Uses a background writer thread so file I/O does not run inside voice-chat callbacks.
- Displays a persistent `● REC` HUD indicator while recording.
- Commands: `/recorder start`, `/recorder stop`, and `/recorder status`.
- Saves recordings to `.minecraft/voice-recordings/`.

## Compatibility

| Component | Target |
|---|---|
| Minecraft | 1.21.11 |
| Java bytecode | 21 |
| Fabric Loader | 0.18.1 or newer |
| Fabric API | 0.141.1+1.21.11 |
| Simple Voice Chat | Fabric 1.21.11 — 2.6.25 |
| Loom | 1.14.10 |
| Gradle | 9.2.0 |

## Build

Use JDK 21 and Gradle 9.2.0:

```bash
gradle clean build --no-daemon
```

The remapped mod JAR is produced in `build/libs/`.

## Notes and limitations

- Simple Voice Chat provides unencoded signed 16-bit PCM to the client events. The recorder currently writes that audio to a single mixed WAV timeline.
- The WAV writer assumes the standard 48 kHz voice-chat stream and 20 ms audio frames. Actual operation must still be verified in-game with the exact 2.6.25 Fabric client.
- The in-game indicator is visible during recording. Tell other players before recording their voices and follow server rules.
- A successful CI build verifies compilation and packaging only; it does not prove that microphone capture, received audio, or Android audio routing works at runtime.
- Android system audio outside Simple Voice Chat is not captured by this mod.

## Credits and licensing

The recording design was informed by [simple-voice-chat-recording](https://github.com/AnimalRacional/simple-voice-chat-recording) by owmiao and Nalien. Its upstream GPL-3.0 notice is retained in this repository. This implementation is a new Fabric-side integration; any future code adapted from the upstream project must preserve its copyright notices and remain GPL-3.0 compliant.
