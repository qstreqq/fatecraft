package com.fatecraft.network;

import com.fatecraft.client.ClientFateState;
import com.fatecraft.client.ClientHooks;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public class S2CShowChoicePacket {
    private final String eventId;
    private final String title;
    private final String description;
    private final int seconds;
    private final List<ClientFateState.ClientChoiceOption> options;

    public S2CShowChoicePacket(String eventId, String title, String description, int seconds, List<ClientFateState.ClientChoiceOption> options) {
        this.eventId = eventId;
        this.title = title;
        this.description = description;
        this.seconds = seconds;
        this.options = options;
    }

    public S2CShowChoicePacket(FriendlyByteBuf buf) {
        this.eventId = buf.readUtf(128);
        this.title = buf.readUtf(256);
        this.description = buf.readUtf(1024);
        this.seconds = buf.readVarInt();
        int count = buf.readVarInt();
        List<ClientFateState.ClientChoiceOption> list = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            String id = buf.readUtf(128);
            String t = buf.readUtf(256);
            String d = buf.readUtf(1024);
            String rarity = buf.readUtf(32);
            int color = buf.readInt();
            list.add(new ClientFateState.ClientChoiceOption(id, t, d, rarity, color));
        }
        this.options = list;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUtf(eventId, 128);
        buf.writeUtf(title, 256);
        buf.writeUtf(description, 1024);
        buf.writeVarInt(seconds);
        buf.writeVarInt(options.size());
        for (ClientFateState.ClientChoiceOption o : options) {
            buf.writeUtf(o.id, 128);
            buf.writeUtf(o.title, 256);
            buf.writeUtf(o.description, 1024);
            buf.writeUtf(o.rarityId, 32);
            buf.writeInt(o.color);
        }
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
            ClientFateState.openChoice(eventId, title, description, options, seconds);
            ClientHooks.openChoiceScreen();
        }));
        ctx.get().setPacketHandled(true);
    }
}
