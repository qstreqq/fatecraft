package com.fatecraft.network;

import com.fatecraft.client.ClientFateState;
import com.fatecraft.client.ClientHooks;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class S2CCloseChoicePacket {
    private final String resultMessage;

    public S2CCloseChoicePacket(String resultMessage) {
        this.resultMessage = resultMessage;
    }

    public S2CCloseChoicePacket(FriendlyByteBuf buf) {
        this.resultMessage = buf.readUtf(512);
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUtf(resultMessage == null ? "" : resultMessage, 512);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
            ClientFateState.closeChoice();
            ClientHooks.closeChoiceScreen();
            ClientHooks.showLocalMessage(resultMessage);
        }));
        ctx.get().setPacketHandled(true);
    }
}
