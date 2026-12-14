package com.fatecraft.network;

import com.fatecraft.choice.ChoiceManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class C2SSubmitVotePacket {
    private final int optionIndex;

    public C2SSubmitVotePacket(int optionIndex) {
        this.optionIndex = optionIndex;
    }

    public C2SSubmitVotePacket(FriendlyByteBuf buf) {
        this.optionIndex = buf.readVarInt();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(optionIndex);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer sender = ctx.get().getSender();
            if (sender == null) return;
            ChoiceManager.submitVote(sender.serverLevel(), sender, optionIndex);
        });
        ctx.get().setPacketHandled(true);
    }
}
