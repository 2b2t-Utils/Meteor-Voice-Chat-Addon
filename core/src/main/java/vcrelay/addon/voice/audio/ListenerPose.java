package vcrelay.addon.voice.audio;

import java.util.Map;
import java.util.UUID;

public record ListenerPose(double x, double y, double z, float yaw, Map<UUID, double[]> heads) {
}
