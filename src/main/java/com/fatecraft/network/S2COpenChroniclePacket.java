package com.fatecraft.network;

import com.fatecraft.client.ChronicleScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public class S2COpenChroniclePacket {
    private final List<String> entries;

    public S2COpenChroniclePacket(List<String> entries) {
        this.entries = entries == null ? new ArrayList<>() : new ArrayList<>(entries);
    }

    public S2COpenChroniclePacket(FriendlyByteBuf buf) {
        int size = buf.readVarInt();
        List<String> list = new ArrayList<>(Math.min(size, 200));
        for (int i = 0; i < size; i++) {
            String s = buf.readUtf(512);
            if (list.size() < 200) list.add(s);
        }
        this.entries = list;
    }

    public void encode(FriendlyByteBuf buf) {
        int size = Math.min(entries.size(), 200);
        int start = Math.max(0, entries.size() - size);
        buf.writeVarInt(size);
        for (int i = start; i < entries.size(); i++) {
            buf.writeUtf(entries.get(i), 512);
        }
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
            Minecraft.getInstance().setScreen(new ChronicleScreen(entries));
        }));
        ctx.get().setPacketHandled(true);
    }
}
