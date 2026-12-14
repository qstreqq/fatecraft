package com.fatecraft.network;

import com.fatecraft.client.ClientFateState;
import com.fatecraft.core.FateMode;
import com.fatecraft.core.PlayMode;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class S2CSyncFatePacket {
    private final String fateMode;
    private final String playMode;
    private final boolean configured;

    public S2CSyncFatePacket(FateMode fateMode, PlayMode playMode, boolean configured) {
        this.fateMode = fateMode.getId();
        this.playMode = playMode.getId();
        this.configured = configured;
    }

    public S2CSyncFatePacket(FriendlyByteBuf buf) {
        this.fateMode = buf.readUtf(32);
        this.playMode = buf.readUtf(32);
        this.configured = buf.readBoolean();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUtf(fateMode, 32);
        buf.writeUtf(playMode, 32);
        buf.writeBoolean(configured);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
            ClientFateState.setMode(FateMode.byId(fateMode), PlayMode.byId(playMode), configured);
        }));
        ctx.get().setPacketHandled(true);
    }
}
