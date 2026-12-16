package vcrelay.addon.voice;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.User;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.phys.Vec3;
import vcrelay.addon.VcAddon;
import vcrelay.addon.voice.audio.ListenerPose;
import vcrelay.addon.voice.codec.ControlPayload;
import vcrelay.addon.voice.relay.SafeText;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Minecraft 1.21.4 side of {@link GameBridge} (Mojang mappings via remapping Loom). */
final class McBridge implements GameBridge {

    private final Minecraft mc = Minecraft.getInstance();
    private final VoiceConfig config;

    McBridge(VoiceConfig config) {
        this.config = config;
    }

    @Override
    public String currentServerHost() {
        ServerData server = mc.getCurrentServer();
        return server == null ? null : server.ip;
    }

    @Override
    public void joinServer(String serverId) throws Exception {
        User user = mc.getUser();
        mc.getMinecraftSessionService().joinServer(user.getProfileId(), user.getAccessToken(), serverId);
    }

    @Override
    public String username() {
        return mc.getUser().getName();
    }

    @Override
    public List<ControlPayload.Seen> visiblePlayers(int cap) {
        LocalPlayer self = mc.player;
        ClientLevel level = mc.level;
        if (self == null || level == null) {
            return null;
        }
        List<ControlPayload.Seen> seen = new ArrayList<>();
        for (AbstractClientPlayer other : level.players()) {
            if (other == self) {
                continue;
            }
            float distance = self.distanceTo(other);
            if (Float.isFinite(distance)) {
                seen.add(new ControlPayload.Seen(other.getUUID(), distance));
            }
        }
        seen.sort(Comparator.comparingDouble(ControlPayload.Seen::distance));
        return seen.size() > cap ? List.copyOf(seen.subList(0, cap)) : seen;
    }

    @Override
    public ListenerPose listenerPose() {
        ClientLevel level = mc.level;
        Camera camera = mc.gameRenderer.getMainCamera();
        if (level == null || camera == null || !camera.isInitialized()) {
            return null;
        }
        Map<UUID, double[]> heads = new HashMap<>();
        for (AbstractClientPlayer p : level.players()) {
            heads.put(p.getUUID(), new double[]{p.getX(), p.getEyeY(), p.getZ()});
        }
        Vec3 pos = camera.getPosition();
        return new ListenerPose(pos.x, pos.y, pos.z, camera.getYRot(), heads);
    }

    @Override
    public String playerName(UUID id) {
        ClientPacketListener connection = mc.getConnection();
        PlayerInfo info = connection == null ? null : connection.getPlayerInfo(id);
        return info == null ? null : info.getProfile().getName();
    }

    @Override
    public void chat(String text, boolean error) {
        if (!error && !config.statusMessages) {
            return;
        }
        mc.execute(() -> {
            if (mc.player != null) {
                mc.player.displayClientMessage(line(text, error), false);
            }
        });
    }

    @Override
    public void actionBar(String text) {
        mc.execute(() -> {
            if (mc.player != null) {
                mc.player.displayClientMessage(line(text, false), true);
            }
        });
    }

    @Override
    public boolean screenOpen() {
        return mc.screen != null;
    }

    static MutableComponent line(String text, boolean error) {
        return Component.empty()
                .append(Component.literal("[").withStyle(ChatFormatting.GRAY))
                .append(Component.literal("VC").withColor(VcAddon.ACCENT))
                .append(Component.literal("] ").withStyle(ChatFormatting.GRAY))
                .append(Component.literal(SafeText.forChat(text))
                        .withStyle(error ? ChatFormatting.RED : ChatFormatting.WHITE));
    }
}
