# 2b2tVC Meteor addon

Brought to you by dynamica!

An example of a Meteor addon with a simple voice chat module, pointed by default at the existing hosted
[2b2tVC](https://github.com/2b2t-Utils/2B2T-Voice-Chat-API) API for 2b2t. It gives you **proximity voice chat on 2b2t**:
it connects to the community relay `wss://2b2tvc.fun`, so you hear the players near you on the same server. The voice
engine is copied in and wired into Meteor's own module, command and HUD systems.

API for self hosting: https://github.com/2b2t-Utils/2B2T-Voice-Chat-API

## Versions

One jar per Minecraft version (Meteor only publishes for these). Grab the one matching your Meteor/Minecraft.

| Minecraft | Java | Jar |
|---|---|---|
| 1.21.4 | 21 | `2b2tVC-0.2.1-mc1.21.4.jar` |
| 1.21.11 | 21 | `2b2tVC-0.2.1-mc1.21.11.jar` |
| 26.2 | 25 | `2b2tVC-0.2.1-mc26.2.jar` |
| 26.3 | 25 | `2b2tVC-0.2.1-mc26.3.jar` |

Plus a microphone. Don't run it next to the VC Mod, the Voice Chat Bridge or another 2b2tVC client: two clients logged
into the relay as you kick each other.

## Setup

1. Install Fabric Loader and Meteor Client for your Minecraft version.
2. Put the matching addon jar in `.minecraft/mods/`, next to Meteor.
3. In game, turn on the **voice-chat** module (in the **2b2tVC** category).
4. Join 2b2t. Once you're on the main server (not the queue), chat shows `connected to voice relay 2b2tvc.fun` and you
   hear the players near you.

Voice is end-to-end encrypted: the relay forwards audio it can't decode. This uses your account's Minecraft chat key, so
if chat is turned off for your account (Microsoft account settings), nobody can hear you. The chat key only signs your
voice identity, inside your game: all that's sent is its public half, the same one Minecraft already gives every server
you join. If No Chat Reports is installed, the addon says so in chat: remove it, or allow chat signing for 2b2t in its
settings. `.vc debug` shows why voice works or doesn't, for you and for each player near you. Everyone needs a 2b2tVC
client from after end-to-end voice (this addon 0.2.0, VC Mod 0.2.0, Voice Chat Bridge 0.2.0 or the Rusher plugin 1.1.0);
older ones can't connect to the relay any more.

## Using it

- **voice-chat module:** talk mode (push to talk `V` / open mic), whisper key (`B`), mute (`M`) and deafen (`N`) keys,
  mic volume, volume, stereo, and the microphone and speaker. Turning the module off drops the relay link and releases
  the microphone.
- **`.vc` command:** `status`, `mute|unmute <player>`, `volume <player> <0-200>`, `mics` / `mic <n>|default`,
  `speakers` / `speaker <n>|default`, `reconnect`, `debug`. Per-player volumes are saved in
  `meteor-client/2b2tVC/volumes.properties`.
- **Voice HUD element** (2b2tVC group): a status chip and who's talking, drawn with Meteor's own HUD renderer and
  draggable in the HUD editor.

## Build

Needs a JDK 25 (it compiles the older versions down to Java 21). The first build downloads Gradle, Minecraft and
Meteor, so give it a few minutes.

```bash
./gradlew build        # -> build/libs/2b2tVC-0.2.1-mc<version>.jar for every version
```

On Windows: `.\gradlew.bat build`. A single version can be built on its own, e.g. `./gradlew :versions:26.3:collectJar`.
The relay URL and the 2b2t server list are in `core/src/main/java/vcrelay/addon/voice/VoiceClient.java` (`RELAY_URL`,
`SERVERS`). To use your own relay, change them there.

## How it's put together

```
core/src/main/java/vcrelay/addon/   shared across every version
  VcAddon.java                       entrypoint: registers the module, command and HUD; creates the VoiceManager
  voice/                             the voice engine (relay hardcoded)
    VoiceClient.java                 relay link + UDP voice + mic/mixer; RELAY_URL and SERVERS live here
    VoiceConfig.java                 live audio/talk settings + per-player volumes
    GameBridge.java                  the only seam to Minecraft (interface)
    VoiceManager.java                owns the client; hooks Meteor's GameJoined/GameLeft events
    audio/ net/ relay/ codec/        mic and playback (Opus), UDP, relay websocket + end-to-end layer, wire codec
  modules/VoiceChatModule.java       settings -> VoiceConfig each tick, keys, on/off
  commands/VoiceCommand.java         .vc
  hud/VoiceHud.java                  the voice HUD element
versions/<mc>/                       per-version: McBridge (the one class that imports net.minecraft.*) + Gradle setup
```

1.21.x is obfuscated, so those versions build with remapping Loom and Mojang mappings; 26.x ships unobfuscated and
builds with plain Loom. Only `McBridge` differs per version (Minecraft renamed a few methods, including where Mojang's
chat key validator lives); everything else is shared. The mod id is `vcrelay-addon`; the jar, Gradle project, Meteor
category and HUD group are `2b2tVC`.

## License

See [LICENSE](LICENSE).
