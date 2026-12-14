package com.fatecraft.network;

import com.fatecraft.client.ClientDonkeyState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.UUID;
import java.util.function.Supplier;

public class S2CSetDonkeyCursePacket {
    private final UUID playerId;
    private final boolean cursed;

    public S2CSetDonkeyCursePacket(UUID playerId, boolean cursed) {
        this.playerId = playerId;
        this.cursed = cursed;
    }

    public S2CSetDonkeyCursePacket(FriendlyByteBuf buf) {
        this.playerId = buf.readUUID();
        this.cursed = buf.readBoolean();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUUID(playerId);
        buf.writeBoolean(cursed);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> ClientDonkeyState.setCursed(playerId, cursed));
        ctx.get().setPacketHandled(true);
    }
}
