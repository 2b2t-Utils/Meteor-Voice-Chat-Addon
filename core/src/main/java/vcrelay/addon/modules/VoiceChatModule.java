package vcrelay.addon.modules;

import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.DoubleSetting;
import meteordevelopment.meteorclient.settings.EnumSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.KeybindSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.StringSetting;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.misc.Keybind;
import meteordevelopment.orbit.EventHandler;
import vcrelay.addon.VcAddon;
import vcrelay.addon.voice.VoiceClient;
import vcrelay.addon.voice.VoiceConfig;

public class VoiceChatModule extends Module {
    public enum TalkMode { PushToTalk, OpenMic }

    private static final int KEY_V = 86, KEY_B = 66, KEY_M = 77, KEY_N = 78;

    private final SettingGroup sgGeneral = settings.getDefaultGroup();
    private final SettingGroup sgKeys = settings.createGroup("Keys");
    private final SettingGroup sgAudio = settings.createGroup("Audio");

    public final Setting<TalkMode> talkMode = sgGeneral.add(new EnumSetting.Builder<TalkMode>()
            .name("talk-mode")
            .description("Push to talk: hold a key to talk. Open mic: transmits whenever your mic hears you.")
            .defaultValue(TalkMode.PushToTalk)
            .build());

    public final Setting<Double> threshold = sgGeneral.add(new DoubleSetting.Builder()
            .name("threshold")
            .description("Open mic opens above this level, in dB. Lower = more sensitive.")
            .defaultValue(-45)
            .range(-90, 0)
            .sliderRange(-90, 0)
            .visible(() -> talkMode.get() == TalkMode.OpenMic)
            .build());

    public final Setting<Boolean> muted = sgGeneral.add(new BoolSetting.Builder()
            .name("muted")
            .description("Microphone off (the device is released).")
            .defaultValue(false)
            .build());

    public final Setting<Boolean> deafened = sgGeneral.add(new BoolSetting.Builder()
            .name("deafened")
            .description("You hear nobody and nobody hears you.")
            .defaultValue(false)
            .build());

    public final Setting<Boolean> statusMessages = sgGeneral.add(new BoolSetting.Builder()
            .name("status-messages")
            .description("Relay status lines in chat. Errors are always shown.")
            .defaultValue(true)
            .build());

    public final Setting<Keybind> pushToTalk = sgKeys.add(new KeybindSetting.Builder()
            .name("push-to-talk")
            .description("Hold to talk.")
            .defaultValue(Keybind.fromKey(KEY_V))
            .build());

    public final Setting<Keybind> whisper = sgKeys.add(new KeybindSetting.Builder()
            .name("whisper")
            .description("Hold to talk at whisper range (24 blocks), in either mode.")
            .defaultValue(Keybind.fromKey(KEY_B))
            .build());

    public final Setting<Keybind> muteKey = sgKeys.add(new KeybindSetting.Builder()
            .name("mute-key")
            .description("Toggles Muted.")
            .defaultValue(Keybind.fromKey(KEY_M))
            .build());

    public final Setting<Keybind> deafenKey = sgKeys.add(new KeybindSetting.Builder()
            .name("deafen-key")
            .description("Toggles Deafened.")
            .defaultValue(Keybind.fromKey(KEY_N))
            .build());

    public final Setting<Integer> micVolume = sgAudio.add(new IntSetting.Builder()
            .name("mic-volume")
            .description("Microphone gain, in percent.")
            .defaultValue(100)
            .range(0, 400)
            .sliderRange(0, 400)
            .build());

    public final Setting<Integer> volume = sgAudio.add(new IntSetting.Builder()
            .name("volume")
            .description("Volume of everyone you hear, in percent.")
            .defaultValue(100)
            .range(0, 200)
            .sliderRange(0, 200)
            .build());

    public final Setting<Boolean> stereo = sgAudio.add(new BoolSetting.Builder()
            .name("stereo")
            .description("Pan voices left/right by where the speaker is. Off = mono, voices only get quieter with distance.")
            .defaultValue(false)
            .build());

    public final Setting<String> microphone = sgAudio.add(new StringSetting.Builder()
            .name("microphone")
            .description("Input device, empty = system default. Pick one with .vc mics / .vc mic <n>.")
            .defaultValue("")
            .build());

    public final Setting<String> speaker = sgAudio.add(new StringSetting.Builder()
            .name("speaker")
            .description("Output device, empty = system default. Pick one with .vc speakers / .vc speaker <n>.")
            .defaultValue("")
            .build());

    private boolean lastMuteDown;
    private boolean lastDeafenDown;

    public VoiceChatModule() {
        super(VcAddon.CATEGORY, "voice-chat", "Proximity voice chat on 2b2t (2b2tvc.fun relay).");
    }

    private static VoiceClient voice() {
        return VcAddon.VOICE.client();
    }

    @Override
    public void onActivate() {
        syncSettings();
        voice().setActive(true);
    }

    @Override
    public void onDeactivate() {
        VoiceClient client = voice();
        client.setPushToTalk(false);
        client.setWhisperKey(false);
        client.setActive(false);
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        syncSettings();
        boolean free = mc.player != null && !VcAddon.VOICE.screenOpen();
        VoiceClient client = voice();
        client.setPushToTalk(free && talkMode.get() == TalkMode.PushToTalk && pushToTalk.get().isPressed());
        client.setWhisperKey(free && whisper.get().isPressed());
        if (free) {
            boolean muteDown = muteKey.get().isPressed();
            if (muteDown && !lastMuteDown) muted.set(!muted.get());
            lastMuteDown = muteDown;
            boolean deafenDown = deafenKey.get().isPressed();
            if (deafenDown && !lastDeafenDown) deafened.set(!deafened.get());
            lastDeafenDown = deafenDown;
        }
        client.onTick();
    }

    private void syncSettings() {
        VoiceConfig config = VcAddon.VOICE.config();
        VoiceClient client = voice();
        config.activation = talkMode.get() == TalkMode.OpenMic ? VoiceConfig.Activation.VOICE : VoiceConfig.Activation.PTT;
        config.vadThresholdDb = threshold.get();
        config.micGain = micVolume.get() / 100.0;
        config.volume = volume.get() / 100.0;
        config.directional = stereo.get();
        config.statusMessages = statusMessages.get();

        String mic = microphone.get().trim();
        String out = speaker.get().trim();
        if (!mic.equals(config.micDevice) || !out.equals(config.speakerDevice)) {
            config.micDevice = mic;
            config.speakerDevice = out;
            client.restartAudio();
        }
        client.setMuted(muted.get());
        client.setDeafened(deafened.get());
    }

    @Override
    public String getInfoString() {
        return switch (voice().status()) {
            case CONNECTED -> talkMode.get() == TalkMode.PushToTalk ? "PTT" : "Open";
            case CONNECTING, JOINING_VOICE -> "...";
            case OFFLINE -> "offline";
            case OFF -> null;
        };
    }
}
