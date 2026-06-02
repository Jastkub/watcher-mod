package pl.jastk.watcher.event;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.TorchBlock;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import pl.jastk.watcher.WatcherMod;
import pl.jastk.watcher.core.FearSystem;
import pl.jastk.watcher.core.HuntTimerSystem;
import pl.jastk.watcher.core.WatcherAngerSystem;
import pl.jastk.watcher.core.WatcherDirective;
import pl.jastk.watcher.core.WatcherMessages;
import pl.jastk.watcher.entity.IllusionManager;
import pl.jastk.watcher.entity.WatcherEntity;
import pl.jastk.watcher.entity.WatcherQueries;
import pl.jastk.watcher.registry.ModSounds;
import pl.jastk.watcher.util.SoundUtil;
import pl.jastk.watcher.world.AnimalPanicSystem;
import pl.jastk.watcher.world.WatcherStructureSystem;
import pl.jastk.watcher.world.WorldHauntEffects;

@Mod.EventBusSubscriber(modid = WatcherMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class WatcherWorldEvents {
    private static final int SPAWN_INTERVAL_TICKS = 200;
    private static final int MIN_SPAWN_DISTANCE = 35;
    private static final int MAX_SPAWN_DISTANCE = 60;
    private static final int MIN_RESPAWN_DELAY_TICKS = 600;
    private static final int MAX_RESPAWN_DELAY_TICKS = 1200;
    private static final Map<ResourceKey<Level>, Long> SPAWN_DELAY_UNTIL = new HashMap<>();
    private static final Map<UUID, Long> NIGHTMARE_DELAY_UNTIL = new HashMap<>();
    private static final Map<UUID, Long> MINOR_HAUNT_DELAY_UNTIL = new HashMap<>();

    public static void delayNextSpawn(ServerLevel level, int ticks) {
        SPAWN_DELAY_UNTIL.put(level.dimension(), level.getGameTime() + ticks);
    }

    public static void delayNextSpawnRandom(ServerLevel level) {
        int delay = MIN_RESPAWN_DELAY_TICKS + level.random.nextInt(MAX_RESPAWN_DELAY_TICKS - MIN_RESPAWN_DELAY_TICKS + 1);
        delayNextSpawn(level, delay);
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel serverLevel)) {
            return;
        }
        WorldHauntEffects.tickLevel(serverLevel);
        AnimalPanicSystem.tick(serverLevel);
    }

    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            FearSystem.remove(player);
            WatcherAngerSystem.remove(player);
        }
    }

    @SubscribeEvent
    public static void onBreakBlock(BlockEvent.BreakEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer player)) {
            return;
        }
        ServerLevel level = player.serverLevel();
        if (WatcherStructureSystem.isOwned(player, event.getPos())) {
            WatcherStructureSystem.onStructureDamaged(level, player);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) {
            return;
        }
        if (!isValidTarget(player)) {
            return;
        }

        ServerLevel level = player.serverLevel();
        if (level.getDifficulty() == Difficulty.PEACEFUL) {
            return;
        }

        HuntTimerSystem.tick(player, level);
        tickNightmare(player, level);
        tickMinorHaunts(player, level);

        if (player.tickCount % 520 == 0 && level.random.nextInt(2) == 0 && WatcherQueries.hasRealWatcher(level)) {
            WatcherStructureSystem.generateRandomStructure(level, player);
        }

        if (player.tickCount % SPAWN_INTERVAL_TICKS != 0) {
            return;
        }
        if (level.getGameTime() < SPAWN_DELAY_UNTIL.getOrDefault(level.dimension(), 0L) || WatcherQueries.hasRealWatcher(level)) {
            return;
        }

        trySpawnWatcherNear(level, player);
    }

    private static boolean isValidTarget(ServerPlayer player) {
        GameType gameType = player.gameMode.getGameModeForPlayer();
        return player.isAlive() && (gameType == GameType.SURVIVAL || gameType == GameType.ADVENTURE);
    }

    public static boolean trySpawnWatcherNear(ServerLevel level, ServerPlayer player) {
        BlockPos spawnPos = findStalkerSpawnPos(level, player);
        if (spawnPos == null) {
            return false;
        }

        WatcherEntity watcher = WatcherMod.WATCHER.get().create(level);
        if (watcher == null) {
            return false;
        }

        watcher.moveTo(spawnPos.getX() + 0.5D, spawnPos.getY(), spawnPos.getZ() + 0.5D, level.random.nextFloat() * 360.0F, 0.0F);
        watcher.finalizeSpawn(level, level.getCurrentDifficultyAt(spawnPos), MobSpawnType.NATURAL, null, null);
        level.addFreshEntity(watcher);
        WatcherQueries.onWatcherSpawned(level, watcher);
        return true;
    }

    @javax.annotation.Nullable
    public static BlockPos findStalkerSpawnPos(ServerLevel level, ServerPlayer player) {
        Vec3 look = player.getLookAngle().normalize();
        double behindAngle = Math.atan2(-look.z, -look.x);
        BlockPos bestPos = null;
        int bestScore = Integer.MIN_VALUE;

        for (int attempt = 0; attempt < 48; attempt++) {
            double spread = (level.random.nextDouble() - 0.5D) * Math.toRadians(125.0D);
            double angle = behindAngle + spread;
            int distance = MIN_SPAWN_DISTANCE + level.random.nextInt(MAX_SPAWN_DISTANCE - MIN_SPAWN_DISTANCE + 1);
            int x = player.blockPosition().getX() + (int) Math.round(Math.cos(angle) * distance);
            int z = player.blockPosition().getZ() + (int) Math.round(Math.sin(angle) * distance);
            BlockPos topPos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x, 0, z));
            BlockPos spawnPos = topPos.above();

            if (!isValidSpawnPos(level, player, spawnPos, look)) {
                continue;
            }

            int score = scoreSpawnPos(level, player, spawnPos);
            if (score > bestScore) {
                bestScore = score;
                bestPos = spawnPos;
            }
        }

        return bestPos;
    }

    private static boolean isValidSpawnPos(ServerLevel level, ServerPlayer player, BlockPos spawnPos, Vec3 playerLook) {
        ChunkPos chunkPos = new ChunkPos(spawnPos);
        if (!level.hasChunk(chunkPos.x, chunkPos.z) || !level.getWorldBorder().isWithinBounds(spawnPos)) {
            return false;
        }
        if (!level.getBlockState(spawnPos.below()).isSolid() || !level.getBlockState(spawnPos).isAir() || !level.getBlockState(spawnPos.above()).isAir()) {
            return false;
        }

        Vec3 fromPlayer = Vec3.atCenterOf(spawnPos).subtract(player.position());
        double horizontalDistance = Math.sqrt(fromPlayer.x * fromPlayer.x + fromPlayer.z * fromPlayer.z);
        if (horizontalDistance < MIN_SPAWN_DISTANCE || horizontalDistance > MAX_SPAWN_DISTANCE) {
            return false;
        }

        Vec3 horizontalDirection = new Vec3(fromPlayer.x, 0.0D, fromPlayer.z).normalize();
        return horizontalDirection.dot(new Vec3(playerLook.x, 0.0D, playerLook.z).normalize()) <= -0.15D;
    }

    private static boolean hasDirectView(ServerLevel level, ServerPlayer player, BlockPos spawnPos) {
        Vec3 eye = player.getEyePosition();
        Vec3 target = Vec3.atCenterOf(spawnPos).add(0.0D, 1.0D, 0.0D);
        ClipContext context = new ClipContext(eye, target, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player);
        return level.clip(context).getType() == HitResult.Type.MISS;
    }

    private static int scoreSpawnPos(ServerLevel level, ServerPlayer player, BlockPos spawnPos) {
        int score = 0;
        int yDifference = Math.abs(spawnPos.getY() - player.blockPosition().getY());
        if (yDifference >= 3) {
            score += 3;
        }
        if (hasNearbyCover(level, spawnPos)) {
            score += 6;
        }
        if (!hasDirectView(level, player, spawnPos)) {
            score += 8;
        }
        if (hasNearbyCaveOrDrop(level, spawnPos)) {
            score += 3;
        }
        return score - Math.min(yDifference, 12);
    }

    private static boolean hasNearbyCover(ServerLevel level, BlockPos spawnPos) {
        for (BlockPos pos : BlockPos.betweenClosed(spawnPos.offset(-4, -1, -4), spawnPos.offset(4, 4, 4))) {
            Block block = level.getBlockState(pos).getBlock();
            if (block instanceof LeavesBlock || block instanceof RotatedPillarBlock || level.getBlockState(pos).isSolid()) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasNearbyCaveOrDrop(ServerLevel level, BlockPos spawnPos) {
        for (BlockPos pos : BlockPos.betweenClosed(spawnPos.offset(-5, -4, -5), spawnPos.offset(5, 1, 5))) {
            if (level.getBlockState(pos).isAir() && level.getBlockState(pos.below()).isAir() && level.getBlockState(pos.below(2)).isAir()) {
                return true;
            }
        }
        return false;
    }

    private static void tickMinorHaunts(ServerPlayer player, ServerLevel level) {
        WatcherEntity watcher = WatcherQueries.getRealWatcher(level);
        if (watcher == null) {
            return;
        }

        long nextHaunt = MINOR_HAUNT_DELAY_UNTIL.getOrDefault(player.getUUID(), 0L);
        if (level.getGameTime() < nextHaunt) {
            return;
        }

        int delay = 140 + level.random.nextInt(180);  // Minimum 7 seconds between haunts
        MINOR_HAUNT_DELAY_UNTIL.put(player.getUUID(), level.getGameTime() + delay);

        if (HuntTimerSystem.isActive(player)) {
            WorldHauntEffects.triggerRandomHaunt(level, player, true);
            return;
        }

        // 10% chance for time dilation outside of hunt
        if (level.random.nextInt(10) == 0) {
            HuntTimerSystem.startTimeDilation(player, 80 + level.random.nextInt(80));  // 4-8 seconds
            return;
        }

        WatcherDirective directive = WatcherMessages.randomDirective(level.random);
        runDirective(level, player, watcher, directive);
        FearSystem.onHaunt(player);
    }

    private static void runDirective(ServerLevel level, ServerPlayer player, WatcherEntity watcher, WatcherDirective directive) {
        player.displayClientMessage(Component.literal(WatcherMessages.textForDirective(directive)), true);
        switch (directive) {
            case I_AM_BEHIND_YOU -> watcher.teleportBehind(player);
            case I_AM_WATCHING_YOU -> placeWatcherAtDistance(level, player, watcher, 20, 40, true);
            case DO_NOT_TURN_AROUND -> {
                watcher.teleportBehind(player);
                watcher.triggerJumpscare(14);
            }
            case RUN -> watcher.forceChargeAttack(player);
            case I_SEE_YOU -> {
                if (!watcher.hasLineOfSight(player)) {
                    placeWatcherAtDistance(level, player, watcher, 14, 26, false);
                }
                SoundUtil.playHorror(level, player.blockPosition(), ModSounds.BREATH, SoundEvents.ENDERMAN_STARE, 0.8F, 0.7F);
            }
            case LOOK_AT_ME -> placeWatcherInFront(level, player, watcher);
        }
    }

    private static void placeWatcherInFront(ServerLevel level, ServerPlayer player, WatcherEntity watcher) {
        Vec3 look = player.getLookAngle().normalize();
        BlockPos desired = BlockPos.containing(player.position().add(look.scale(8.0D)));
        BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, desired);
        BlockPos pos = top.above();
        if (level.getBlockState(pos).isAir() && level.getBlockState(pos.above()).isAir()) {
            watcher.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, watcher.getYRot(), 0.0F);
            watcher.getNavigation().stop();
            watcher.setPauseTicks(35);
        }
    }

    private static void placeWatcherAtDistance(ServerLevel level, ServerPlayer player, WatcherEntity watcher, int min, int max, boolean stopMove) {
        for (int i = 0; i < 20; i++) {
            double angle = level.random.nextDouble() * Math.PI * 2.0D;
            int dist = min + level.random.nextInt(max - min + 1);
            int x = player.blockPosition().getX() + (int) Math.round(Math.cos(angle) * dist);
            int z = player.blockPosition().getZ() + (int) Math.round(Math.sin(angle) * dist);
            BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x, 0, z));
            BlockPos pos = top.above();
            if (!level.getBlockState(pos).isAir() || !level.getBlockState(pos.above()).isAir()) {
                continue;
            }
            watcher.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, watcher.getYRot(), 0.0F);
            if (stopMove) {
                watcher.getNavigation().stop();
                watcher.setPauseTicks(60);
            }
            return;
        }
    }

    private static void playSoundBehindPlayer(ServerLevel level, ServerPlayer player, net.minecraft.sounds.SoundEvent sound, float volume, float pitch) {
        Vec3 look = player.getLookAngle().normalize();
        BlockPos pos = BlockPos.containing(player.position().subtract(look.scale(4.0D)));
        level.playSound(null, pos, sound, player.getSoundSource(), volume, pitch);
    }

    private static void placeSmallSignNear(ServerLevel level, ServerPlayer player) {
        BlockPos base = player.blockPosition().relative(Direction.Plane.HORIZONTAL.getRandomDirection(level.random), 7 + level.random.nextInt(7));
        BlockPos ground = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, base);
        BlockPos pos = ground.above();
        if (!level.getBlockState(pos).isAir() || !level.getBlockState(pos.above()).isAir()) {
            return;
        }
        level.setBlock(pos, Blocks.SCULK.defaultBlockState(), 3);
        level.setBlock(pos.above(), Blocks.REDSTONE_TORCH.defaultBlockState(), 3);
        level.playSound(null, pos, SoundEvents.SCULK_BLOCK_PLACE, player.getSoundSource(), 0.9F, 0.5F);
    }

    private static void tickNightmare(ServerPlayer player, ServerLevel level) {
        if (!player.isSleeping() || player.getSleepTimer() < 60 || player.getSleepTimer() > 90) {
            return;
        }

        long nextNightmare = NIGHTMARE_DELAY_UNTIL.getOrDefault(player.getUUID(), 0L);
        if (level.getGameTime() < nextNightmare) {
            return;
        }

        // 50% chance to wake up and start hunt
        if (level.random.nextInt(2) == 0) {
            NIGHTMARE_DELAY_UNTIL.put(player.getUUID(), level.getGameTime() + 6000L);
            player.stopSleepInBed(false, true);
            player.displayClientMessage(Component.literal("You wake up in terror..."), true);
            player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 60, 0, true, false, true));
            player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 60, 0, true, false, true));
            SoundUtil.playHorror(level, player.blockPosition(), ModSounds.JUMPSCARE_SCREAM, SoundEvents.SCULK_SHRIEKER_SHRIEK, 0.9F, 0.55F);

            // Start hunt immediately
            WatcherEntity watcher = WatcherQueries.getRealWatcher(level);
            if (watcher == null && !WatcherQueries.hasRealWatcher(level)) {
                WatcherWorldEvents.trySpawnWatcherNear(level, player);
                watcher = WatcherQueries.getRealWatcher(level);
            }

            if (watcher != null) {
                HuntTimerSystem.startHunt(player, level, watcher);
            }

            if (level.random.nextBoolean()) {
                placeHauntStructureNear(level, player);
            }
        } else {
            // Bad dream but doesn't start hunt
            NIGHTMARE_DELAY_UNTIL.put(player.getUUID(), level.getGameTime() + 3000L);
            player.displayClientMessage(Component.literal("A bad dream..."), true);
            player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 30, 0, true, false, true));
        }
    }

    private static void placeHauntStructureNear(ServerLevel level, ServerPlayer player) {
        if (WatcherStructureSystem.generateRandomStructure(level, player)) {
            player.displayClientMessage(Component.literal("Something appeared nearby."), true);
        }
    }
}
