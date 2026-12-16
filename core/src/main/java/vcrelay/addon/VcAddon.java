package vcrelay.addon;

import com.mojang.logging.LogUtils;
import meteordevelopment.meteorclient.addons.GithubRepo;
import meteordevelopment.meteorclient.addons.MeteorAddon;
import meteordevelopment.meteorclient.commands.Commands;
import meteordevelopment.meteorclient.systems.hud.Hud;
import meteordevelopment.meteorclient.systems.hud.HudGroup;
import meteordevelopment.meteorclient.systems.modules.Category;
import meteordevelopment.meteorclient.systems.modules.Modules;
import org.slf4j.Logger;
import vcrelay.addon.commands.VoiceCommand;
import vcrelay.addon.hud.VoiceHud;
import vcrelay.addon.modules.VoiceChatModule;
import vcrelay.addon.voice.VoiceManager;

public class VcAddon extends MeteorAddon {
    public static final Logger LOG = LogUtils.getLogger();
    public static final Category CATEGORY = new Category("2b2tVC");
    public static final HudGroup HUD_GROUP = new HudGroup("2b2tVC");
    public static final int ACCENT = 0xE11919;

    public static final VoiceManager VOICE = new VoiceManager();

    @Override
    public void onInitialize() {
        LOG.info("Initializing 2b2tVC");

        VOICE.init();

        // Modules
        Modules.get().add(new VoiceChatModule());

        // Commands
        Commands.add(new VoiceCommand());

        // HUD
        Hud.get().register(VoiceHud.INFO);
    }

    @Override
    public void onRegisterCategories() {
        Modules.registerCategory(CATEGORY);
    }

    @Override
    public String getPackage() {
        return "vcrelay.addon";
    }

    @Override
    public GithubRepo getRepo() {
        return new GithubRepo("2b2t-Utils", "2b2t-voice-chat");
    }
}
