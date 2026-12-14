package com.fatecraft.client;

import com.fatecraft.FateCraft;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = FateCraft.MOD_ID, value = Dist.CLIENT)
public class ClientEvents {

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;

        if (ClientFateState.isPendingModeSelect() && mc.screen == null) {
            // Only open if not configured yet
            if (!ClientFateState.isConfigured()) {
                ClientFateState.setPendingModeSelect(false);
                mc.setScreen(new ModeSelectScreen());
            } else {
                ClientFateState.setPendingModeSelect(false);
            }
        }
    }
}
