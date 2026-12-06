# Recoder

Fabric client mod for Minecraft 1.21.11. Records Simple Voice Chat PCM into a standard WAV file.

## Requirements
- Minecraft 1.21.11
- Fabric Loader 0.18.1+
- Fabric API 0.141.1+1.21.11
- Java 21
- Simple Voice Chat Fabric 1.21.11 / API 2.6.25

## Commands
- `/recorder start` — start a combined recording.
- `/recorder stop` — finalize the WAV file.
- `/recorder status` — show recorder state.

Files are saved to `voice-recordings/` in the Minecraft game directory. A red REC indicator is shown while recording.

## Audio behavior
The mod captures the local microphone's outgoing PCM event and incoming decoded player-voice events exposed by the Simple Voice Chat API. It mixes them into one 48 kHz, 16-bit mono WAV file. It does not capture arbitrary Android system audio or audio from unrelated apps.

## Build
Use JDK 21 and run `gradle clean build`. The JAR is written to `build/libs/`.

## Consent
Inform everyone in the voice conversation and obtain their agreement before recording. Keep the visible REC indicator enabled and stop if anyone withdraws consent.

## License
GPL-3.0-or-later. See `LICENSE` and `NOTICE`. The initial design was informed by the GPL-licensed Simple Voice Chat Recording project; upstream attribution and license terms are retained.
