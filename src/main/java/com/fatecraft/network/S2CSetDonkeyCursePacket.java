package com.fatecraft.network;

import com.fatecraft.client.ClientDonkeyState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.UUID;
import java.util.function.Supplier;

/**
 * Syncs morph curse state to clients.
 * entityTypeId is a vanilla/mod entity type id like "minecraft:donkey". Empty means default donkey.
 */
public class S2CSetDonkeyCursePacket {
    private final UUID playerId;
    private final boolean cursed;
    private final String entityTypeId;

    public S2CSetDonkeyCursePacket(UUID playerId, boolean cursed) {
        this(playerId, cursed, "minecraft:donkey");
    }

    public S2CSetDonkeyCursePacket(UUID playerId, boolean cursed, String entityTypeId) {
        this.playerId = playerId;
        this.cursed = cursed;
        this.entityTypeId = (entityTypeId == null || entityTypeId.isBlank()) ? "minecraft:donkey" : entityTypeId;
    }

    public S2CSetDonkeyCursePacket(FriendlyByteBuf buf) {
        this.playerId = buf.readUUID();
        this.cursed = buf.readBoolean();
        this.entityTypeId = buf.readUtf(64);
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUUID(playerId);
        buf.writeBoolean(cursed);
        buf.writeUtf(entityTypeId, 64);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> ClientDonkeyState.setCursed(playerId, cursed, entityTypeId));
        ctx.get().setPacketHandled(true);
    }
}
