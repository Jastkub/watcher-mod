package pl.jastk.watcher.client;

import pl.jastk.watcher.network.packet.SyncHorrorPacket;

public final class ClientHorrorState {
    public static int fear;
    public static int anger;
    public static int huntTicks;
    public static int huntPhase;
    public static boolean huntActive;
    public static int anomalyFlashTicks;
    public static float worldMute;

    private ClientHorrorState() {
    }

    public static void apply(SyncHorrorPacket packet) {
        fear = packet.fear();
        anger = packet.anger();
        huntTicks = packet.huntTicks();
        huntPhase = packet.huntPhase();
        huntActive = packet.huntActive();
        worldMute = packet.worldMute();
        if (packet.anomalyFlash()) {
            anomalyFlashTicks = 18;
        }
        if (!huntActive && huntTicks <= 0) {
            huntPhase = 0;
        }
    }

    public static void clientTick() {
        if (huntTicks > 0) {
            huntTicks--;
        }
        if (anomalyFlashTicks > 0) {
            anomalyFlashTicks--;
        }
        if (!huntActive && huntTicks <= 0) {
            worldMute = Math.max(0.0F, worldMute - 0.05F);
        }
    }
}
