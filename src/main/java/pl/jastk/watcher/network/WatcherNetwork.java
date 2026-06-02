package pl.jastk.watcher.network;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
import pl.jastk.watcher.WatcherMod;
import pl.jastk.watcher.network.packet.SyncHorrorPacket;

public final class WatcherNetwork {
    private static final String PROTOCOL = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(WatcherMod.MOD_ID, "main"),
            () -> PROTOCOL,
            PROTOCOL::equals,
            PROTOCOL::equals);

    private static int id;

    private WatcherNetwork() {
    }

    public static void register() {
        CHANNEL.registerMessage(id++, SyncHorrorPacket.class, SyncHorrorPacket::encode, SyncHorrorPacket::decode, SyncHorrorPacket::handle);
    }

    public static void syncHorror(ServerPlayer player, int fear, int anger, int huntTicks, int huntPhase, boolean huntActive, boolean anomalyFlash, float worldMute) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new SyncHorrorPacket(fear, anger, huntTicks, huntPhase, huntActive, anomalyFlash, worldMute));
    }
}
