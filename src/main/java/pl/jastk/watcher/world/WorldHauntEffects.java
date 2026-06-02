package pl.jastk.watcher.world;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.RedstoneTorchBlock;
import net.minecraft.world.level.block.TorchBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import pl.jastk.watcher.core.FearSystem;
import pl.jastk.watcher.network.WatcherNetwork;

public final class WorldHauntEffects {
    private static final Map<DimensionKey, List<PendingRestore>> RESTORES = new ConcurrentHashMap<>();

    private record PendingRestore(BlockPos pos, BlockState state, long restoreGameTime) {
    }

    private record DimensionKey(net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> dimension) {
    }

    private WorldHauntEffects() {
    }

    public static void tickLevel(ServerLevel level) {
        DimensionKey key = new DimensionKey(level.dimension());
        List<PendingRestore> list = RESTORES.getOrDefault(key, List.of());
        if (list.isEmpty()) {
            return;
        }
        long time = level.getGameTime();
        List<PendingRestore> remaining = new ArrayList<>();
        for (PendingRestore pending : list) {
            if (time >= pending.restoreGameTime) {
                if (level.getBlockState(pending.pos).isAir() || level.getBlockState(pending.pos).getBlock() == Blocks.AIR) {
                    level.setBlock(pending.pos, pending.state, 3);
                } else if (level.getBlockState(pending.pos).getFluidState().isSource()) {
                    level.setBlock(pending.pos, pending.state, 3);
                }
            } else {
                remaining.add(pending);
            }
        }
        RESTORES.put(key, remaining);
    }

    private static void scheduleRestore(ServerLevel level, BlockPos pos, BlockState original, int delayTicks) {
        DimensionKey key = new DimensionKey(level.dimension());
        RESTORES.computeIfAbsent(key, k -> new ArrayList<>()).add(new PendingRestore(pos.immutable(), original, level.getGameTime() + delayTicks));
    }

    public static void triggerRandomHaunt(ServerLevel level, ServerPlayer player, boolean intense) {
        int roll = level.random.nextInt(intense ? 14 : 10);
        switch (roll) {
            case 0 -> temporaryExtinguishTorch(level, player);
            case 1 -> flickerRedstoneTorch(level, player);
            case 2 -> temporaryDrainWater(level, player);
            case 3 -> hauntDoor(level, player);
            case 4 -> phantomCrackSound(level, player);
            case 5 -> {
                WatcherNetwork.syncHorror(player, (int) FearSystem.get(player), (int) pl.jastk.watcher.core.WatcherAngerSystem.get(player), 0, 0, false, true, 0.0F);
            }
            default -> phantomCrackSound(level, player);
        }
        FearSystem.onHaunt(player);
    }

    private static void temporaryExtinguishTorch(ServerLevel level, ServerPlayer player) {
        BlockPos origin = player.blockPosition();
        for (int attempt = 0; attempt < 28; attempt++) {
            BlockPos pos = origin.offset(level.random.nextInt(19) - 9, level.random.nextInt(6) - 2, level.random.nextInt(19) - 9);
            BlockState state = level.getBlockState(pos);
            Block block = state.getBlock();
            if (block instanceof TorchBlock) {
                scheduleRestore(level, pos, state, 120 + level.random.nextInt(100));
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
                level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, player.getSoundSource(), 0.85F, 0.55F);
                return;
            }
        }
    }

    private static void flickerRedstoneTorch(ServerLevel level, ServerPlayer player) {
        BlockPos origin = player.blockPosition();
        for (int attempt = 0; attempt < 24; attempt++) {
            BlockPos pos = origin.offset(level.random.nextInt(15) - 7, level.random.nextInt(5) - 2, level.random.nextInt(15) - 7);
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof RedstoneTorchBlock) {
                level.playSound(null, pos, SoundEvents.REDSTONE_TORCH_BURNOUT, player.getSoundSource(), 0.7F, 0.4F + level.random.nextFloat() * 0.3F);
                if (level.random.nextBoolean()) {
                    scheduleRestore(level, pos, state, 40);
                    level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
                    scheduleRestore(level, pos, state, 55);
                }
                return;
            }
        }
    }

    private static void temporaryDrainWater(ServerLevel level, ServerPlayer player) {
        BlockPos origin = player.blockPosition();
        for (int attempt = 0; attempt < 30; attempt++) {
            BlockPos pos = origin.offset(level.random.nextInt(13) - 6, level.random.nextInt(3) - 1, level.random.nextInt(13) - 6);
            BlockState state = level.getBlockState(pos);
            if (state.getFluidState().getType() == Fluids.WATER && state.getFluidState().isSource()) {
                scheduleRestore(level, pos, state, 50 + level.random.nextInt(40));
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
                level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, player.getSoundSource(), 0.5F, 0.6F);
                return;
            }
        }
    }

    private static void hauntDoor(ServerLevel level, ServerPlayer player) {
        BlockPos origin = player.blockPosition();
        for (int attempt = 0; attempt < 24; attempt++) {
            BlockPos pos = origin.offset(level.random.nextInt(17) - 8, level.random.nextInt(4) - 1, level.random.nextInt(17) - 8);
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof DoorBlock && state.hasProperty(BlockStateProperties.OPEN)) {
                boolean open = state.getValue(BlockStateProperties.OPEN);
                BlockState toggled = state.setValue(BlockStateProperties.OPEN, !open);
                level.setBlock(pos, toggled, 3);
                level.playSound(null, pos, open ? SoundEvents.WOODEN_DOOR_CLOSE : SoundEvents.WOODEN_DOOR_OPEN, player.getSoundSource(), 0.9F, 0.55F);
                scheduleRestore(level, pos, state, 35 + level.random.nextInt(25));
                return;
            }
        }
    }

    private static void phantomCrackSound(ServerLevel level, ServerPlayer player) {
        BlockPos pos = player.blockPosition().offset(
                level.random.nextInt(11) - 5,
                level.random.nextInt(5) - 2,
                level.random.nextInt(11) - 5);
        level.playSound(null, pos, SoundEvents.STONE_BREAK, player.getSoundSource(), 0.65F, 0.35F + level.random.nextFloat() * 0.4F);
    }
}
