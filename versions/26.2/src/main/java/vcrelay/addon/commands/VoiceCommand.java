package vcrelay.addon.commands;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import meteordevelopment.meteorclient.commands.Command;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.systems.modules.Modules;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientSuggestionProvider;
import vcrelay.addon.VcAddon;
import vcrelay.addon.modules.VoiceChatModule;
import vcrelay.addon.voice.VoiceClient;
import vcrelay.addon.voice.VoiceConfig;
import vcrelay.addon.voice.audio.AudioDevices;
import vcrelay.addon.voice.relay.SafeText;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

import static com.mojang.brigadier.arguments.IntegerArgumentType.getInteger;
import static com.mojang.brigadier.arguments.IntegerArgumentType.integer;
import static com.mojang.brigadier.arguments.StringArgumentType.getString;
import static com.mojang.brigadier.arguments.StringArgumentType.word;

public class VoiceCommand extends Command {
    public VoiceCommand() {
        super("vc", "Voice chat status, per-player volume and audio devices.");
    }

    @Override
    public void build(LiteralArgumentBuilder<ClientSuggestionProvider> builder) {
        builder.executes(ctx -> status());

        builder.then(literal("status").executes(ctx -> status()));

        builder.then(literal("debug").executes(ctx -> debug()));

        builder.then(literal("mute").then(argument("player", word())
                .executes(ctx -> playerVolume(getString(ctx, "player"), 0))));
        builder.then(literal("unmute").then(argument("player", word())
                .executes(ctx -> playerVolume(getString(ctx, "player"), 100))));
        builder.then(literal("volume").then(argument("player", word())
                .then(argument("percent", integer(0, 200))
                        .executes(ctx -> playerVolume(getString(ctx, "player"), getInteger(ctx, "percent"))))));

        builder.then(literal("mics").executes(ctx ->
                list("microphones", AudioDevices.microphones(), module().microphone.get())));
        builder.then(literal("mic")
                .then(literal("default").executes(ctx -> device(module().microphone, "", "microphone")))
                .then(argument("n", integer(1)).executes(ctx ->
                        pick(AudioDevices.microphones(), getInteger(ctx, "n"), module().microphone, "microphone"))));

        builder.then(literal("speakers").executes(ctx ->
                list("speakers", AudioDevices.speakers(), module().speaker.get())));
        builder.then(literal("speaker")
                .then(literal("default").executes(ctx -> device(module().speaker, "", "speaker")))
                .then(argument("n", integer(1)).executes(ctx ->
                        pick(AudioDevices.speakers(), getInteger(ctx, "n"), module().speaker, "speaker"))));

        builder.then(literal("reconnect").executes(ctx -> {
            if (!module().isActive()) {
                error("turn the VoiceChat module on first");
                return SINGLE_SUCCESS;
            }
            voice().reconnect();
            info("reconnecting voice");
            return SINGLE_SUCCESS;
        }));
    }

    private static VoiceChatModule module() {
        return Modules.get().get(VoiceChatModule.class);
    }

    private static VoiceClient voice() {
        return VcAddon.VOICE.client();
    }

    // why you can or can't be heard, why each player can or can't be heard, and this PC's clock against the relay's
    private int debug() {
        if (!module().isActive()) {
            info("voice chat is off: turn on the VoiceChat module (2b2tVC category)");
            return SINGLE_SUCCESS;
        }
        voice().debug((text, problem) -> Minecraft.getInstance().execute(() -> {
            if (problem) {
                error("%s", text);
            } else {
                info("%s", text);
            }
        }));
        return SINGLE_SUCCESS;
    }

    private int status() {
        VoiceChatModule module = module();
        VoiceClient voice = voice();
        VoiceConfig config = VcAddon.VOICE.config();
        if (!module.isActive()) {
            info("voice chat is off: turn on the VoiceChat module (2b2tVC category)");
            return SINGLE_SUCCESS;
        }
        VoiceClient.Status status = voice.status();
        info("relay " + voice.relayHost() + ": " + status.name().toLowerCase(Locale.ROOT).replace('_', ' ')
                + (status == VoiceClient.Status.CONNECTED ? " (" + voice.voiceServer() + ")" : ""));
        String mode = module.talkMode.get() == VoiceChatModule.TalkMode.PushToTalk
                ? "push to talk" : "open mic, " + Math.round(module.threshold.get()) + " dB";
        info("mode " + mode + (module.muted.get() ? ", muted" : "") + (module.deafened.get() ? ", deafened" : ""));
        if (voice.micRunning()) {
            info("mic level " + Math.round(voice.micLevelDb()) + " dB, mic " + module.micVolume.get()
                    + "%, volume " + module.volume.get() + "%");
        }
        int muted = config.mutedPlayers();
        if (muted > 0) {
            info(muted + " player" + (muted == 1 ? "" : "s") + " muted (.vc unmute <player>)");
        }
        info("mic: " + deviceName(module.microphone.get()) + "  speaker: " + deviceName(module.speaker.get()));
        String problem = voice.problem();
        if (problem != null) {
            error("problem: " + problem);
        }
        return SINGLE_SUCCESS;
    }

    private int playerVolume(String name, int percent) {
        UUID id = voice().findPlayer(name);
        if (id == null) {
            error("no player called " + SafeText.clean(name, 32) + " nearby");
            return SINGLE_SUCCESS;
        }
        VcAddon.VOICE.config().setPlayerVolume(id, percent / 100.0);
        VcAddon.VOICE.saveVolumes();
        String shown = voice().nameOf(id);
        info(percent == 0 ? shown + " muted" : percent == 100 ? shown + " at normal volume" : shown + " at " + percent + "%");
        return SINGLE_SUCCESS;
    }

    private int list(String what, List<String> names, String current) {
        if (names.isEmpty()) {
            error("no " + what + " found");
            return SINGLE_SUCCESS;
        }
        info(what + " (use the number):");
        for (int i = 0; i < names.size(); i++) {
            String mark = names.get(i).equals(current) ? "  <- selected" : "";
            info("  " + (i + 1) + ". " + SafeText.clean(names.get(i), 64) + mark);
        }
        return SINGLE_SUCCESS;
    }

    private int pick(List<String> names, int n, Setting<String> setting, String what) {
        if (n > names.size()) {
            error("no " + what + " #" + n + ", see .vc " + what + "s");
            return SINGLE_SUCCESS;
        }
        return device(setting, names.get(n - 1), what);
    }

    private int device(Setting<String> setting, String name, String what) {
        setting.set(name);
        info(what + ": " + deviceName(name));
        return SINGLE_SUCCESS;
    }

    private static String deviceName(String name) {
        return name == null || name.isBlank() ? "system default" : SafeText.clean(name, 64);
    }
}
