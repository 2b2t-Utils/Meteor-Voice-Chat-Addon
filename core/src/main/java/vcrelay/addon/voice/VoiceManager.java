package vcrelay.addon.voice;

import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.events.game.GameJoinedEvent;
import meteordevelopment.meteorclient.events.game.GameLeftEvent;
import meteordevelopment.orbit.EventHandler;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import java.util.UUID;

public final class VoiceManager {
    private final VoiceConfig config = new VoiceConfig();
    private VoiceClient client;
    private GameBridge game;
    private final Path volumesFile = MeteorClient.FOLDER.toPath().resolve("2b2tVC").resolve("volumes.properties");

    public void init() {
        game = new McBridge(config);
        client = new VoiceClient(config, game, "2b2tVC/0.1.0");
        loadVolumes();
        MeteorClient.EVENT_BUS.subscribe(this);
    }

    public VoiceConfig config() {
        return config;
    }

    public VoiceClient client() {
        return client;
    }

    /** True while a screen/GUI is open (per-version, via the bridge). */
    public boolean screenOpen() {
        return game != null && game.screenOpen();
    }

    @EventHandler
    private void onGameJoined(GameJoinedEvent event) {
        client.onSessionStart();
        client.onJoin();
    }

    @EventHandler
    private void onGameLeft(GameLeftEvent event) {
        client.onDisconnect();
    }

    private void loadVolumes() {
        Map<UUID, Float> map = new HashMap<>();
        try {
            if (Files.exists(volumesFile)) {
                Properties p = new Properties();
                try (InputStream in = Files.newInputStream(volumesFile)) {
                    p.load(in);
                }
                for (String key : p.stringPropertyNames()) {
                    try {
                        int percent = Integer.parseInt(p.getProperty(key).trim());
                        map.put(UUID.fromString(key), Math.max(0, Math.min(200, percent)) / 100f);
                    } catch (RuntimeException ignored) {
                        // skip a malformed entry
                    }
                }
            }
        } catch (IOException e) {
            VcLog.LOG.warn("couldn't read voice volumes", e);
        }
        config.loadPlayerVolumes(map);
    }

    public void saveVolumes() {
        Properties p = new Properties();
        config.playerVolumes().forEach((id, v) -> p.setProperty(id.toString(), Integer.toString(Math.round(v * 100))));
        try {
            Files.createDirectories(volumesFile.getParent());
            try (OutputStream out = Files.newOutputStream(volumesFile)) {
                p.store(out, "2b2tVC per-player volumes (uuid=percent)");
            }
        } catch (IOException e) {
            VcLog.LOG.warn("couldn't save voice volumes", e);
        }
    }
}
