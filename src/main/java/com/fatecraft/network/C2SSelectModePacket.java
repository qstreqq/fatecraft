package com.fatecraft.network;

import com.fatecraft.choice.ChoiceManager;
import com.fatecraft.core.FateMode;
import com.fatecraft.core.PlayMode;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class C2SSelectModePacket {
    private final String fateMode;
    private final String playMode;

    public C2SSelectModePacket(FateMode fateMode, PlayMode playMode) {
        this.fateMode = fateMode.getId();
        this.playMode = playMode.getId();
    }

    public C2SSelectModePacket(FriendlyByteBuf buf) {
        this.fateMode = buf.readUtf(32);
        this.playMode = buf.readUtf(32);
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUtf(fateMode, 32);
        buf.writeUtf(playMode, 32);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer sender = ctx.get().getSender();
            if (sender == null) return;
            // Only allow ops (permission level 2) or singleplayer owner to configure.
            if (!sender.hasPermissions(2) && sender.getServer() != null && !sender.getServer().isSingleplayerOwner(sender.getGameProfile())) {
                sender.displayClientMessage(net.minecraft.network.chat.Component.literal("§cТолько оператор может выбрать режим FateCraft."), false);
                return;
            }
            ChoiceManager.setMode(sender.serverLevel(), FateMode.byId(fateMode), PlayMode.byId(playMode), sender);
        });
        ctx.get().setPacketHandled(true);
    }
}
