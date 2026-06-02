package pl.jastk.watcher.world;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.Blocks;
import pl.jastk.watcher.core.WatcherAngerSystem;
import pl.jastk.watcher.entity.IllusionManager;
import pl.jastk.watcher.entity.WatcherEntity;
import pl.jastk.watcher.entity.WatcherQueries;

public final class WatcherStructureSystem {
    private static final Map<UUID, Set<BlockPos>> OWNED_BLOCKS = new HashMap<>();

    private WatcherStructureSystem() {
    }

    public static boolean isOwned(ServerPlayer player, BlockPos pos) {
        return OWNED_BLOCKS.getOrDefault(player.getUUID(), Set.of()).contains(pos.immutable());
    }

    public static void markOwned(ServerPlayer player, BlockPos pos) {
        OWNED_BLOCKS.computeIfAbsent(player.getUUID(), k -> new HashSet<>()).add(pos.immutable());
    }

    public static void markOwned(ServerPlayer player, Iterable<BlockPos> positions) {
        Set<BlockPos> owned = OWNED_BLOCKS.computeIfAbsent(player.getUUID(), k -> new HashSet<>());
        for (BlockPos pos : positions) {
            owned.add(pos.immutable());
        }
    }

    public static void onStructureDamaged(ServerLevel level, ServerPlayer player) {
        WatcherAngerSystem.add(player, 18.0F);
        WatcherEntity watcher = WatcherQueries.getRealWatcher(level);
        if (watcher == null) {
            return;
        }
        int reaction = level.random.nextInt(7);
        switch (reaction) {
            case 0 -> watcher.teleportBehind(player);
            case 1 -> watcher.forceChargeAttack(player);
            case 2 -> {
                player.setDeltaMovement(player.getDeltaMovement().add(0.0D, 1.25D, 0.0D));
                player.hurtMarked = true;
            }
            case 3 -> {
                watcher.knockback(1.2F, player.getX() - watcher.getX(), player.getZ() - watcher.getZ());
                player.setDeltaMovement(player.getDeltaMovement().add(player.getLookAngle().reverse().scale(1.4D)));
                player.hurtMarked = true;
            }
            case 4 -> player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DARKNESS, 80, 0));
            case 5 -> WorldHauntEffects.triggerRandomHaunt(level, player, true);
            default -> IllusionManager.spawnIllusionRing(level, player, watcher);
        }
        level.playSound(null, player.blockPosition(), SoundEvents.WARDEN_ANGRY, player.getSoundSource(), 1.1F, 0.6F);
    }

    public static boolean generateRandomStructure(ServerLevel level, ServerPlayer player) {
        int type = level.random.nextInt(10);
        return switch (type) {
            case 0 -> generateCross(level, player, false);
            case 1 -> generateCross(level, player, true);
            case 2 -> generateCircle(level, player);
            case 3 -> generateGrave(level, player);
            case 4 -> generateRitual(level, player);
            case 5 -> generateShrine(level, player);
            case 6 -> generateCorruptedTree(level, player);
            case 7 -> generateCamp(level, player);
            case 8 -> generateTinyHut(level, player);
            default -> generateRareStructure(level, player);
        };
    }

    private static boolean generateCross(ServerLevel level, ServerPlayer player, boolean huge) {
        BlockPos base = randomBase(level, player, huge ? 34 : 26);
        if (base == null) return false;
        Set<BlockPos> built = new HashSet<>();
        int height = huge ? 8 : 5;
        for (int y = 0; y < height; y++) {
            BlockPos p = base.above(y);
            level.setBlock(p, Blocks.BLACKSTONE.defaultBlockState(), 3);
            built.add(p);
        }
        BlockPos arm = base.above(height - 2);
        for (int x = -2; x <= 2; x++) {
            BlockPos p = arm.offset(x, 0, 0);
            level.setBlock(p, Blocks.BLACKSTONE.defaultBlockState(), 3);
            built.add(p);
        }
        level.setBlock(base.above(height), Blocks.REDSTONE_TORCH.defaultBlockState(), 3);
        built.add(base.above(height));
        markOwned(player, built);
        return true;
    }

    private static boolean generateCircle(ServerLevel level, ServerPlayer player) {
        BlockPos center = randomBase(level, player, 30);
        if (center == null) return false;
        Set<BlockPos> built = new HashSet<>();
        int r = 4 + level.random.nextInt(3);
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                int d2 = x * x + z * z;
                if (d2 >= r * r - r && d2 <= r * r + r) {
                    BlockPos p = center.offset(x, 0, z);
                    level.setBlock(p, Blocks.BLACKSTONE.defaultBlockState(), 3);
                    built.add(p);
                }
            }
        }
        markOwned(player, built);
        return true;
    }

    private static boolean generateGrave(ServerLevel level, ServerPlayer player) {
        BlockPos base = randomBase(level, player, 25);
        if (base == null) return false;
        Set<BlockPos> built = new HashSet<>();
        for (int z = 0; z < 3; z++) {
            BlockPos p = base.offset(0, 0, z);
            level.setBlock(p, Blocks.DEEPSLATE_BRICKS.defaultBlockState(), 3);
            built.add(p);
        }
        BlockPos head = base.above().offset(0, 0, 2);
        level.setBlock(head, Blocks.COBBLED_DEEPSLATE_WALL.defaultBlockState(), 3);
        built.add(head);
        markOwned(player, built);
        return true;
    }

    private static boolean generateRitual(ServerLevel level, ServerPlayer player) {
        BlockPos center = randomBase(level, player, 28);
        if (center == null) return false;
        Set<BlockPos> built = new HashSet<>();
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                if ((x + z) % 2 == 0) {
                    BlockPos p = center.offset(x, 0, z);
                    level.setBlock(p, Blocks.SCULK.defaultBlockState(), 3);
                    built.add(p);
                }
            }
        }
        level.setBlock(center.above(), Blocks.REDSTONE_TORCH.defaultBlockState(), 3);
        built.add(center.above());
        markOwned(player, built);
        return true;
    }

    private static boolean generateShrine(ServerLevel level, ServerPlayer player) {
        BlockPos base = randomBase(level, player, 32);
        if (base == null) return false;
        Set<BlockPos> built = new HashSet<>();
        for (int y = 0; y < 3; y++) {
            for (int x = -1; x <= 1; x++) {
                for (int z = -1; z <= 1; z++) {
                    if (x == -1 || x == 1 || z == -1 || z == 1 || y == 0) {
                        BlockPos p = base.offset(x, y, z);
                        level.setBlock(p, Blocks.BLACKSTONE.defaultBlockState(), 3);
                        built.add(p);
                    }
                }
            }
        }
        level.setBlock(base.above(1), Blocks.REDSTONE_TORCH.defaultBlockState(), 3);
        built.add(base.above(1));
        markOwned(player, built);
        return true;
    }

    private static boolean generateCorruptedTree(ServerLevel level, ServerPlayer player) {
        BlockPos base = randomBase(level, player, 30);
        if (base == null) return false;
        Set<BlockPos> built = new HashSet<>();
        for (int y = 0; y < 7; y++) {
            BlockPos p = base.above(y);
            level.setBlock(p, Blocks.COAL_BLOCK.defaultBlockState(), 3);
            built.add(p);
        }
        markOwned(player, built);
        return true;
    }

    private static boolean generateCamp(ServerLevel level, ServerPlayer player) {
        BlockPos base = randomBase(level, player, 30);
        if (base == null) return false;
        Set<BlockPos> built = new HashSet<>();
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                BlockPos p = base.offset(x, 0, z);
                if (Math.abs(x) == 2 || Math.abs(z) == 2) {
                    level.setBlock(p, Blocks.SPRUCE_PLANKS.defaultBlockState(), 3);
                    built.add(p);
                }
            }
        }
        level.setBlock(base.above(), Blocks.CAMPFIRE.defaultBlockState(), 3);
        built.add(base.above());
        markOwned(player, built);
        return true;
    }

    private static boolean generateTinyHut(ServerLevel level, ServerPlayer player) {
        BlockPos base = randomBase(level, player, 27);
        if (base == null) return false;
        Set<BlockPos> built = new HashSet<>();
        for (int y = 0; y < 3; y++) {
            for (int x = -1; x <= 1; x++) {
                for (int z = -1; z <= 1; z++) {
                    if (y == 2 || x == -1 || x == 1 || z == -1 || z == 1) {
                        BlockPos p = base.offset(x, y, z);
                        level.setBlock(p, Blocks.DARK_OAK_PLANKS.defaultBlockState(), 3);
                        built.add(p);
                    }
                }
            }
        }
        level.setBlock(base.offset(0, 1, -1), Blocks.AIR.defaultBlockState(), 3);
        level.setBlock(base.above(), Blocks.REDSTONE_TORCH.defaultBlockState(), 3);
        built.add(base.above());
        markOwned(player, built);
        return true;
    }

    private static boolean generateRareStructure(ServerLevel level, ServerPlayer player) {
        if (level.random.nextInt(6) != 0) {
            return generateCross(level, player, false);
        }
        BlockPos base = randomBase(level, player, 38);
        if (base == null) return false;
        Set<BlockPos> built = new HashSet<>();
        for (int x = -4; x <= 4; x++) {
            for (int z = -4; z <= 4; z++) {
                if (Math.abs(x) == 4 || Math.abs(z) == 4) {
                    BlockPos p = base.offset(x, 0, z);
                    level.setBlock(p, Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState(), 3);
                    built.add(p);
                }
            }
        }
        for (int y = 1; y <= 7; y++) {
            BlockPos p = base.above(y);
            level.setBlock(p, Blocks.BLACKSTONE.defaultBlockState(), 3);
            built.add(p);
        }
        level.setBlock(base.above(8), Blocks.REDSTONE_TORCH.defaultBlockState(), 3);
        built.add(base.above(8));
        markOwned(player, built);
        return true;
    }

    private static BlockPos randomBase(ServerLevel level, ServerPlayer player, int distance) {
        for (int attempt = 0; attempt < 20; attempt++) {
            double angle = level.random.nextDouble() * Math.PI * 2.0D;
            int x = player.blockPosition().getX() + (int) Math.round(Math.cos(angle) * (distance + level.random.nextInt(12)));
            int z = player.blockPosition().getZ() + (int) Math.round(Math.sin(angle) * (distance + level.random.nextInt(12)));
            BlockPos top = level.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x, 0, z));
            BlockPos base = top.above();
            if (!level.getBlockState(base.below()).isSolid() || !level.getBlockState(base).isAir()) {
                continue;
            }
            return base;
        }
        return null;
    }
}
