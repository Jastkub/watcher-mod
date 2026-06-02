package pl.jastk.watcher.network.packet;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import pl.jastk.watcher.client.ClientHorrorState;

public record SyncHorrorPacket(int fear, int anger, int huntTicks, int huntPhase, boolean huntActive, boolean anomalyFlash, float worldMute) {
    public static void encode(SyncHorrorPacket packet, FriendlyByteBuf buf) {
        buf.writeVarInt(packet.fear);
        buf.writeVarInt(packet.anger);
        buf.writeVarInt(packet.huntTicks);
        buf.writeVarInt(packet.huntPhase);
        buf.writeBoolean(packet.huntActive);
        buf.writeBoolean(packet.anomalyFlash);
        buf.writeFloat(packet.worldMute);
    }

    public static SyncHorrorPacket decode(FriendlyByteBuf buf) {
        return new SyncHorrorPacket(
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readFloat()
        );
    }

    public static void handle(SyncHorrorPacket packet, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> ClientHorrorState.apply(packet));
        ctx.get().setPacketHandled(true);
    }
}
