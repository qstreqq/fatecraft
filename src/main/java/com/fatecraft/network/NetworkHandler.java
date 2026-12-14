package com.fatecraft.network;

import com.fatecraft.FateCraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class NetworkHandler {
    private static final String PROTOCOL = "1";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(FateCraft.MOD_ID, "main"),
            () -> PROTOCOL,
            PROTOCOL::equals,
            PROTOCOL::equals
    );

    private static int index = 0;

    private NetworkHandler() {}

    public static void register() {
        CHANNEL.messageBuilder(S2COpenModeSelectPacket.class, index++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(S2COpenModeSelectPacket::encode)
                .decoder(S2COpenModeSelectPacket::new)
                .consumerMainThread(S2COpenModeSelectPacket::handle)
                .add();

        CHANNEL.messageBuilder(S2CShowChoicePacket.class, index++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(S2CShowChoicePacket::encode)
                .decoder(S2CShowChoicePacket::new)
                .consumerMainThread(S2CShowChoicePacket::handle)
                .add();

        CHANNEL.messageBuilder(S2CCloseChoicePacket.class, index++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(S2CCloseChoicePacket::encode)
                .decoder(S2CCloseChoicePacket::new)
                .consumerMainThread(S2CCloseChoicePacket::handle)
                .add();

        CHANNEL.messageBuilder(S2CSyncFatePacket.class, index++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(S2CSyncFatePacket::encode)
                .decoder(S2CSyncFatePacket::new)
                .consumerMainThread(S2CSyncFatePacket::handle)
                .add();

        CHANNEL.messageBuilder(C2SSelectModePacket.class, index++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(C2SSelectModePacket::encode)
                .decoder(C2SSelectModePacket::new)
                .consumerMainThread(C2SSelectModePacket::handle)
                .add();

        CHANNEL.messageBuilder(C2SSubmitVotePacket.class, index++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(C2SSubmitVotePacket::encode)
                .decoder(C2SSubmitVotePacket::new)
                .consumerMainThread(C2SSubmitVotePacket::handle)
                .add();

        CHANNEL.messageBuilder(S2CSetDonkeyCursePacket.class, index++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(S2CSetDonkeyCursePacket::encode)
                .decoder(S2CSetDonkeyCursePacket::new)
                .consumerMainThread(S2CSetDonkeyCursePacket::handle)
                .add();

        CHANNEL.messageBuilder(S2CPlayerStatePacket.class, index++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(S2CPlayerStatePacket::encode)
                .decoder(S2CPlayerStatePacket::new)
                .consumerMainThread(S2CPlayerStatePacket::handle)
                .add();

        CHANNEL.messageBuilder(S2COpenChroniclePacket.class, index++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(S2COpenChroniclePacket::encode)
                .decoder(S2COpenChroniclePacket::new)
                .consumerMainThread(S2COpenChroniclePacket::handle)
                .add();
    }

    public static void sendToPlayer(ServerPlayer player, Object msg) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), msg);
    }

    public static void sendToAll(Object msg) {
        CHANNEL.send(PacketDistributor.ALL.noArg(), msg);
    }

    public static void sendToServer(Object msg) {
        CHANNEL.sendToServer(msg);
    }
}
