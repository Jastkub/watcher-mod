package pl.jastk.watcher.core;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;

public final class WatcherAngerSystem {
    private static final Map<UUID, Float> ANGER = new HashMap<>();

    private WatcherAngerSystem() {
    }

    public static float get(ServerPlayer player) {
        return ANGER.getOrDefault(player.getUUID(), 0.0F);
    }

    public static void add(ServerPlayer player, float amount) {
        ANGER.put(player.getUUID(), Math.min(100.0F, get(player) + amount));
    }

    public static void tick(ServerPlayer player) {
        float current = get(player);
        if (current <= 0.0F) {
            return;
        }
        ANGER.put(player.getUUID(), Math.max(0.0F, current - 0.01F));
    }

    public static float huntChanceMultiplier(ServerPlayer player) {
        return 1.0F + get(player) / 50.0F;
    }

    public static float aggressionMultiplier(ServerPlayer player) {
        return 1.0F + get(player) / 45.0F;
    }

    public static void remove(ServerPlayer player) {
        ANGER.remove(player.getUUID());
    }
}
