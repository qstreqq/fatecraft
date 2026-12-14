package com.fatecraft.client;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public final class ClientHooks {
    private ClientHooks() {}

    public static void openModeSelectScreen() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            ClientFateState.setPendingModeSelect(true);
            return;
        }
        mc.setScreen(new ModeSelectScreen());
    }

    public static void openChoiceScreen() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        if (mc.screen instanceof ChoiceScreen) {
            return;
        }
        mc.setScreen(new ChoiceScreen());
    }

    public static void closeChoiceScreen() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof ChoiceScreen) {
            mc.setScreen(null);
        }
    }

    public static void showLocalMessage(String message) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && message != null && !message.isEmpty()) {
            mc.player.displayClientMessage(Component.literal(message), false);
        }
    }
}
