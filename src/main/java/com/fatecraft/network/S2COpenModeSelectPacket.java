package com.fatecraft.network;

import com.fatecraft.client.ClientFateState;
import com.fatecraft.client.ClientHooks;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class S2COpenModeSelectPacket {

    public S2COpenModeSelectPacket() {}

    public S2COpenModeSelectPacket(FriendlyByteBuf buf) {
        // no payload
    }

    public void encode(FriendlyByteBuf buf) {
        // no payload
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
            ClientFateState.setPendingModeSelect(true);
            ClientHooks.openModeSelectScreen();
        }));
        ctx.get().setPacketHandled(true);
    }
}
