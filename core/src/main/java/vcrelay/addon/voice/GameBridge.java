package vcrelay.addon.voice;

import vcrelay.addon.voice.audio.ListenerPose;
import vcrelay.addon.voice.codec.ControlPayload;
import vcrelay.addon.voice.relay.ProfileKeys;

import java.util.List;
import java.util.UUID;

public interface GameBridge {
    String currentServerHost();

    void joinServer(String serverId) throws Exception;

    String username();

    List<ControlPayload.Seen> visiblePlayers(int cap);

    ListenerPose listenerPose();

    String playerName(UUID id);

    void chat(String text, boolean error);

    void actionBar(String text);

    /** True while a screen/GUI is open, so held keys don't key the mic while you're typing. */
    boolean screenOpen();

    ProfileKeys profileKeys();
}
