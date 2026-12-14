package com.fatecraft.network;

import com.fatecraft.client.ClientPlayerState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.UUID;
import java.util.function.Supplier;

public class S2CPlayerStatePacket {
    private final UUID playerId;
    private final String mode;
    private final int durationSeconds;

    public S2CPlayerStatePacket(UUID playerId, String mode, int durationSeconds) {
        this.playerId = playerId;
        this.mode = mode;
        this.durationSeconds = durationSeconds;
    }

    public S2CPlayerStatePacket(FriendlyByteBuf buf) {
        this.playerId = buf.readUUID();
        this.mode = buf.readUtf(32);
        this.durationSeconds = buf.readVarInt();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUUID(playerId);
        buf.writeUtf(mode, 32);
        buf.writeVarInt(durationSeconds);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> ClientPlayerState.setMode(playerId, mode, durationSeconds));
        ctx.get().setPacketHandled(true);
    }
}
