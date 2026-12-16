package vcrelay.addon.hud;

import meteordevelopment.meteorclient.systems.hud.HudElement;
import meteordevelopment.meteorclient.systems.hud.HudElementInfo;
import meteordevelopment.meteorclient.systems.hud.HudRenderer;
import meteordevelopment.meteorclient.utils.render.color.Color;
import vcrelay.addon.VcAddon;
import vcrelay.addon.voice.VoiceClient;
import vcrelay.addon.voice.VoiceConfig;
import vcrelay.addon.voice.audio.Playback;

import java.util.ArrayList;
import java.util.List;

public class VoiceHud extends HudElement {
    public static final HudElementInfo<VoiceHud> INFO = new HudElementInfo<>(
            VcAddon.HUD_GROUP, "voice", "Voice chat status and who's talking.", VoiceHud::new);

    private static final int MAX_ROWS = 8;
    private static final Color BG = new Color(20, 20, 20, 160);
    private static final Color HEADER = new Color(255, 255, 255);
    private static final Color GRAY = new Color(160, 160, 160);
    private static final Color GREEN = new Color(80, 220, 120);
    private static final Color YELLOW = new Color(230, 210, 90);
    private static final Color RED = new Color(230, 80, 80);
    private static final Color ORANGE = new Color(235, 150, 70);
    private static final Color ROW = new Color(210, 210, 210);
    private static final Color SELF = new Color(225, 25, 25);

    public VoiceHud() {
        super(INFO);
    }

    @Override
    public void render(HudRenderer renderer) {
        VoiceClient voice = VcAddon.VOICE.client();
        VoiceConfig config = VcAddon.VOICE.config();
        boolean editor = isInEditor();
        VoiceClient.Status status = voice == null ? VoiceClient.Status.OFF : voice.status();
        boolean live = voice != null && voice.active() && status != VoiceClient.Status.OFF;
        if (!live && !editor) {
            setSize(0, 0);
            return;
        }

        String chip;
        Color chipColor;
        if (!live) {
            chip = "off";
            chipColor = ORANGE;
        } else {
            switch (status) {
                case CONNECTING -> { chip = "connecting"; chipColor = GRAY; }
                case JOINING_VOICE -> { chip = "joining"; chipColor = YELLOW; }
                case OFFLINE -> { chip = "offline"; chipColor = RED; }
                default -> {
                    if (config.disabled) { chip = "deafened"; chipColor = ORANGE; }
                    else if (config.muted) { chip = "muted"; chipColor = RED; }
                    else { chip = config.activation == VoiceConfig.Activation.PTT ? "ptt" : "voice"; chipColor = GREEN; }
                }
            }
        }

        List<String> rows = new ArrayList<>();
        if (live) {
            if (voice.transmitting()) {
                rows.add(voice.whispering() ? "> You (whisper)" : "> You");
            }
            List<Playback.Talker> talking = voice.talking();
            for (int i = 0; i < talking.size(); i++) {
                if (rows.size() >= MAX_ROWS) {
                    rows.add("+" + (talking.size() - i) + " more");
                    break;
                }
                Playback.Talker talker = talking.get(i);
                rows.add("- " + voice.nameOf(talker.id()) + (talker.whisper() ? " (whisper)" : ""));
            }
        }

        double pad = 3;
        double lineH = renderer.textHeight();
        double chipW = renderer.textWidth(chip);
        double width = renderer.textWidth("Voice") + 8 + chipW;
        for (String row : rows) {
            width = Math.max(width, renderer.textWidth(row));
        }
        width += pad * 2;
        width = Math.max(width, 90);
        double height = pad + lineH + (rows.isEmpty() ? 0 : 2 + rows.size() * (lineH + 1)) + pad;

        renderer.quad(x, y, width, height, BG);
        renderer.text("Voice", x + pad, y + pad, HEADER, true);
        renderer.text(chip, x + width - pad - chipW, y + pad, chipColor, true);

        double rowY = y + pad + lineH + 2;
        for (String row : rows) {
            renderer.text(row, x + pad, rowY, row.startsWith(">") ? SELF : ROW, true);
            rowY += lineH + 1;
        }

        setSize(width, height);
    }
}
