package pl.jastk.watcher.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import pl.jastk.watcher.WatcherMod;
import pl.jastk.watcher.client.animation.WatcherAnimationState;
import pl.jastk.watcher.registry.ModSounds;
import pl.jastk.watcher.util.SoundUtil;

public final class IllusionManager {
    private IllusionManager() {
    }

    public static void spawnIllusionRing(ServerLevel level, ServerPlayer player, WatcherEntity realWatcher) {
        int count = 3 + level.random.nextInt(6);
        int realSlot = level.random.nextInt(count);
        double baseAngle = level.random.nextDouble() * Math.PI * 2.0D;

        for (int i = 0; i < count; i++) {
            double angle = baseAngle + (Math.PI * 2.0D / count) * i;
            int distance = 8 + level.random.nextInt(10);
            int x = player.blockPosition().getX() + (int) Math.round(Math.cos(angle) * distance);
            int z = player.blockPosition().getZ() + (int) Math.round(Math.sin(angle) * distance);
            BlockPos ground = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x, 0, z));
            int elevation = switch (level.random.nextInt(4)) {
                case 0 -> 0; // behind/ground
                case 1 -> 2; // hill
                case 2 -> 4; // tree line / roof
                default -> 1;
            };
            BlockPos spawn = ground.above(elevation);

            if (!level.getBlockState(spawn.below()).isSolid() || !level.getBlockState(spawn).isAir()) {
                continue;
            }

            if (i == realSlot && realWatcher != null && realWatcher.isAlive()) {
                realWatcher.playTeleportEffects(realWatcher.blockPosition());
                realWatcher.moveTo(spawn.getX() + 0.5D, spawn.getY(), spawn.getZ() + 0.5D, (float) (angle * 180.0D / Math.PI) + 90.0F, 0.0F);
                realWatcher.getNavigation().stop();
                realWatcher.setAnimationState(WatcherAnimationState.TELEPORT);
                realWatcher.playTeleportEffects(spawn);
                continue;
            }

            WatcherEntity illusion = WatcherMod.WATCHER.get().create(level);
            if (illusion == null) {
                continue;
            }
            illusion.setIllusion(true);
            illusion.moveTo(spawn.getX() + 0.5D, spawn.getY(), spawn.getZ() + 0.5D, (float) (angle * 180.0D / Math.PI) + 90.0F, 0.0F);
            illusion.finalizeSpawn(level, level.getCurrentDifficultyAt(spawn), MobSpawnType.TRIGGERED, null, null);
            illusion.setAnimationState(WatcherAnimationState.IDLE);
            if (level.random.nextBoolean()) {
                illusion.setDeltaMovement((level.random.nextDouble() - 0.5D) * 0.2D, 0.0D, (level.random.nextDouble() - 0.5D) * 0.2D);
            }
            level.addFreshEntity(illusion);
        }

        SoundUtil.playHorror(level, player.blockPosition(), ModSounds.GLITCH, SoundEvents.ENDERMAN_TELEPORT, 0.85F, 0.5F);
    }
}
