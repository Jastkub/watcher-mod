package pl.jastk.watcher.core;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.GameType;
import pl.jastk.watcher.entity.IllusionManager;
import pl.jastk.watcher.entity.WatcherEntity;
import pl.jastk.watcher.entity.WatcherQueries;
import pl.jastk.watcher.network.WatcherNetwork;
import pl.jastk.watcher.registry.ModSounds;
import pl.jastk.watcher.util.SoundUtil;
import pl.jastk.watcher.world.WorldHauntEffects;

public final class HuntTimerSystem {
    public static final int HUNT_DURATION_TICKS = 600;
    public static final int PHASE_MUTE = 1;
    public static final int PHASE_TIMER = 2;
    public static final int PHASE_HUNT = 3;

    private static final Map<UUID, Integer> REMAINING = new HashMap<>();
    private static final Map<UUID, Long> NEXT_HUNT_AT = new HashMap<>();
    private static final Map<UUID, Integer> PHASE = new HashMap<>();
    private static final Map<UUID, Integer> PHASE_TICKS = new HashMap<>();
    private static final Map<UUID, Float> WORLD_MUTE = new HashMap<>();
    private static final Map<UUID, Integer> ABDUCT_TICKS = new HashMap<>();
    private static final Map<UUID, BlockPos> ABDUCT_RETURN = new HashMap<>();
    private static final Map<UUID, Integer> TIME_DILATION_TICKS = new HashMap<>();

    private HuntTimerSystem() {
    }

    public static boolean isActive(ServerPlayer player) {
        return PHASE.getOrDefault(player.getUUID(), 0) > 0;
    }

    public static int getTicksRemaining(ServerPlayer player) {
        return REMAINING.getOrDefault(player.getUUID(), 0);
    }

    public static int getPhase(ServerPlayer player) {
        return PHASE.getOrDefault(player.getUUID(), 0);
    }

    public static float getWorldMute(ServerPlayer player) {
        return WORLD_MUTE.getOrDefault(player.getUUID(), 0.0F);
    }

    public static float getHuntSpeedMultiplier(ServerPlayer player) {
        int elapsed = HUNT_DURATION_TICKS - Math.max(0, getTicksRemaining(player));
        if (elapsed < 200) return 1.0F;
        if (elapsed < 400) return 1.2F;
        if (elapsed < 580) return 1.4F;
        return 1.7F;
    }

    public static void tick(ServerPlayer player, ServerLevel level) {
        // Time dilation tick
        int timeDilationLeft = TIME_DILATION_TICKS.getOrDefault(player.getUUID(), 0);
        if (timeDilationLeft > 0) {
            TIME_DILATION_TICKS.put(player.getUUID(), timeDilationLeft - 1);
            // Accelerate time: move dayTime forward by 3 instead of 1
            level.setDayTime(level.getDayTime() + 3);
        }

        int abductLeft = ABDUCT_TICKS.getOrDefault(player.getUUID(), 0);
        if (abductLeft > 0) {
            ABDUCT_TICKS.put(player.getUUID(), abductLeft - 1);
            if (abductLeft % 20 == 0) {
                SoundUtil.playHorror(level, player.blockPosition(), ModSounds.STATIC_NOISE, SoundEvents.AMBIENT_CAVE.value(), 0.8F, 0.25F);
            }
            if (abductLeft <= 1) {
                BlockPos pos = ABDUCT_RETURN.remove(player.getUUID());
                if (pos != null) {
                    // Clean up void platform
                    level.setBlock(player.blockPosition().below(2), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
                    level.setBlock(player.blockPosition().below(1), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
                    level.setBlock(player.blockPosition().below(), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);

                    // Return player
                    player.teleportTo(pos.getX() + 0.5D, pos.getY() + 1.0D, pos.getZ() + 0.5D);
                }
                ABDUCT_TICKS.put(player.getUUID(), 0);
            }
            return;
        }
        if (player.gameMode.getGameModeForPlayer() == GameType.CREATIVE || player.gameMode.getGameModeForPlayer() == GameType.SPECTATOR) {
            cleanup(player, true);
            return;
        }
        int phase = getPhase(player);
        if (phase == 0) {
            tryStartHunt(player, level);
            softResetVisual(player);
            return;
        }

        int phaseTicks = PHASE_TICKS.getOrDefault(player.getUUID(), 0) + 1;
        PHASE_TICKS.put(player.getUUID(), phaseTicks);

        if (phase == PHASE_MUTE) {
            float mute = Math.min(1.0F, getWorldMute(player) + 0.02F);
            WORLD_MUTE.put(player.getUUID(), mute);
            if (phaseTicks % 20 == 0) {
                SoundUtil.playHorror(level, player.blockPosition(), ModSounds.STATIC_NOISE, SoundEvents.AMBIENT_CAVE.value(), 0.5F + mute * 0.2F, 0.3F);
            }
            if (phaseTicks >= 100) {
                setPhase(player, PHASE_TIMER);
            }
            sync(player, false);
            return;
        }

        if (phase == PHASE_TIMER) {
            int ticks = getTicksRemaining(player);
            if (ticks <= 0) {
                setPhase(player, PHASE_HUNT);
                REMAINING.put(player.getUUID(), HUNT_DURATION_TICKS);
                phaseTicks = 0;
                PHASE_TICKS.put(player.getUUID(), 0);
                SoundUtil.playHorror(level, player.blockPosition(), ModSounds.HUNT_MUSIC, SoundEvents.WARDEN_NEARBY_CLOSE, 1.0F, 0.45F);
                sync(player, true);
                return;
            }
            REMAINING.put(player.getUUID(), ticks - 1);
            if (ticks % 20 == 0) {
                player.displayClientMessage(Component.literal("HUNT: " + (ticks / 20) + "s"), true);
            }
            if (ticks % 60 == 0) {
                SoundUtil.playHorror(level, player.blockPosition(), ModSounds.HEARTBEAT, SoundEvents.WARDEN_HEARTBEAT, 0.8F, 0.5F);
            }
            sync(player, false);
            return;
        }

        int ticks = getTicksRemaining(player);
        if (ticks <= 0) {
            finishHunt(player, level);
            return;
        }
        REMAINING.put(player.getUUID(), ticks - 1);
        if (ticks % 80 == 0) {
            WorldHauntEffects.triggerRandomHaunt(level, player, true);
        }
        if (ticks % 100 == 0) {
            WatcherEntity watcher = WatcherQueries.getRealWatcher(level);
            IllusionManager.spawnIllusionRing(level, player, watcher);
        }
        // Random time dilation event during hunt (10% chance every 60 ticks)
        if (ticks % 60 == 0 && level.random.nextInt(10) == 0) {
            startTimeDilation(player, 140 + level.random.nextInt(120));  // 7-13 seconds
        }
        if (ticks == 1) finishHunt(player, level);
        sync(player, false);
    }

    private static void tryStartHunt(ServerPlayer player, ServerLevel level) {
        WatcherEntity watcher = WatcherQueries.getRealWatcher(level);
        if (watcher == null || watcher.distanceTo(player) > 55.0D) {
            return;
        }

        long nextAt = NEXT_HUNT_AT.getOrDefault(player.getUUID(), 0L);
        if (level.getGameTime() < nextAt) {
            return;
        }

        float fear = FearSystem.get(player);
        int chance = fear > 35.0F ? 280 : 520;
        chance = Math.max(80, (int) (chance / WatcherAngerSystem.huntChanceMultiplier(player)));
        if (level.random.nextInt(chance) != 0) {
            return;
        }

        startHunt(player, level, watcher);
    }

    public static void startHunt(ServerPlayer player, ServerLevel level, WatcherEntity watcher) {
        REMAINING.put(player.getUUID(), HUNT_DURATION_TICKS);
        NEXT_HUNT_AT.put(player.getUUID(), level.getGameTime() + 9000L);
        setPhase(player, PHASE_MUTE);
        PHASE_TICKS.put(player.getUUID(), 0);
        WORLD_MUTE.put(player.getUUID(), 0.0F);
        FearSystem.onHuntStart(player);

        player.displayClientMessage(Component.literal("§7The world goes silent..."), true);
        SoundUtil.playHorror(level, player.blockPosition(), ModSounds.STATIC_NOISE, SoundEvents.AMBIENT_CAVE.value(), 0.6F, 0.3F);

        sync(player, true);
        IllusionManager.spawnIllusionRing(level, player, watcher);
    }

    private static void finishHunt(ServerPlayer player, ServerLevel level) {
        cleanup(player, false);
        WatcherEntity watcher = WatcherQueries.getRealWatcher(level);
        int outcome = level.random.nextInt(10);

        if (watcher == null) {
            sync(player, false);
            return;
        }

        switch (outcome) {
            case 0, 1, 2 -> {
                player.displayClientMessage(Component.literal("The watcher vanishes."), true);
                watcher.vanishAfterHunt(level);
            }
            case 3, 4 -> {
                player.displayClientMessage(Component.literal("RUSH!"), true);
                watcher.forceChargeAttack(player);
            }
            case 5 -> {
                player.displayClientMessage(Component.literal("Illusions surround you."), true);
                IllusionManager.spawnIllusionRing(level, player, watcher);
            }
            case 6 -> {
                player.displayClientMessage(Component.literal("Behind you."), true);
                watcher.teleportBehind(player);
            }
            case 7 -> {
                player.displayClientMessage(Component.literal("Attack!"), true);
                watcher.triggerJumpscare(28);
                watcher.forceChargeAttack(player);
            }
            default -> {
                // 20% chance for abduction on final hit
                if (level.random.nextInt(10) < 3) {
                    abductPlayer(level, player, watcher);
                } else {
                    watcher.triggerJumpscare(24);
                }
            }
        }
        sync(player, false);
    }

    private static void abductPlayer(ServerLevel level, ServerPlayer player, WatcherEntity watcher) {
        player.displayClientMessage(Component.literal("..."), true);
        BlockPos returnPos = player.blockPosition();

        // Teleport to void platform
        double platformX = player.getX();
        double platformZ = player.getZ();
        player.teleportTo(platformX, -200.0D, platformZ);

        // Create platform
        level.setBlock(player.blockPosition().below(2), net.minecraft.world.level.block.Blocks.OBSIDIAN.defaultBlockState(), 3);
        level.setBlock(player.blockPosition().below(1), net.minecraft.world.level.block.Blocks.OBSIDIAN.defaultBlockState(), 3);
        level.setBlock(player.blockPosition().below(), net.minecraft.world.level.block.Blocks.CRYING_OBSIDIAN.defaultBlockState(), 3);

        player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DARKNESS, 160, 0, false, false));

        // Spawn illusion ring in void
        if (watcher.isAlive()) {
            IllusionManager.spawnIllusionRing(level, player, watcher);
        }

        // Schedule return
        setPhase(player, 0);  // Reset hunt phase
        ABDUCT_RETURN.put(player.getUUID(), returnPos.immutable());
        ABDUCT_TICKS.put(player.getUUID(), 120 + level.random.nextInt(60));  // 6-9 seconds
    }

    private static void setPhase(ServerPlayer player, int phase) {
        PHASE.put(player.getUUID(), phase);
        PHASE_TICKS.put(player.getUUID(), 0);
    }

    private static void softResetVisual(ServerPlayer player) {
        WatcherNetwork.syncHorror(player, (int) FearSystem.get(player), (int) WatcherAngerSystem.get(player), 0, 0, false, false, 0.0F);
    }

    private static void cleanup(ServerPlayer player, boolean force) {
        REMAINING.put(player.getUUID(), 0);
        PHASE.put(player.getUUID(), 0);
        PHASE_TICKS.put(player.getUUID(), 0);
        if (force) {
            WORLD_MUTE.put(player.getUUID(), 0.0F);
        }
        ABDUCT_TICKS.put(player.getUUID(), 0);
        ABDUCT_RETURN.remove(player.getUUID());
        TIME_DILATION_TICKS.put(player.getUUID(), 0);  // Stop time dilation
    }

    private static void sync(ServerPlayer player, boolean anomalyFlash) {
        WatcherNetwork.syncHorror(
                player,
                (int) FearSystem.get(player),
                (int) WatcherAngerSystem.get(player),
                getTicksRemaining(player),
                getPhase(player),
                isActive(player),
                anomalyFlash,
                getWorldMute(player)
        );
    }

    public static void startTimeDilation(ServerPlayer player, int durationTicks) {
        TIME_DILATION_TICKS.put(player.getUUID(), durationTicks);
        player.displayClientMessage(Component.literal("Time accelerates..."), true);
    }
}
