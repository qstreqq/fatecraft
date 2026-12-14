package com.fatecraft.client;

import com.fatecraft.core.FateMode;
import com.fatecraft.core.PlayMode;
import com.fatecraft.network.C2SSelectModePacket;
import com.fatecraft.network.NetworkHandler;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class ModeSelectScreen extends Screen {
    private FateMode selectedMode = FateMode.ADVENTURE;
    private PlayMode selectedPlayMode = PlayMode.SOLO;

    private Button modeButton;
    private Button playModeButton;

    public ModeSelectScreen() {
        super(Component.literal("FateCraft — Настройка мира"));
        this.selectedMode = ClientFateState.getFateMode();
        this.selectedPlayMode = ClientFateState.getPlayMode();
    }

    @Override
    protected void init() {
        int centerX = this.width / 2;
        int centerY = this.height / 2;

        this.modeButton = Button.builder(modeLabel(), btn -> {
                    selectedMode = selectedMode.next();
                    btn.setMessage(modeLabel());
                })
                .bounds(centerX - 150, centerY - 35, 300, 20)
                .build();

        this.playModeButton = Button.builder(playModeLabel(), btn -> {
                    selectedPlayMode = selectedPlayMode.next();
                    btn.setMessage(playModeLabel());
                })
                .bounds(centerX - 150, centerY - 10, 300, 20)
                .build();

        Button confirm = Button.builder(Component.literal("§aНачать прохождение с выбором судьбы"), btn -> {
                    NetworkHandler.sendToServer(new C2SSelectModePacket(selectedMode, selectedPlayMode));
                    ClientFateState.setMode(selectedMode, selectedPlayMode, true);
                    ClientFateState.setPendingModeSelect(false);
                    this.minecraft.setScreen(null);
                })
                .bounds(centerX - 150, centerY + 25, 300, 20)
                .build();

        Button later = Button.builder(Component.literal("Позже (оператор выберет)"), btn -> {
                    ClientFateState.setPendingModeSelect(false);
                    this.minecraft.setScreen(null);
                })
                .bounds(centerX - 150, centerY + 50, 300, 20)
                .build();

        this.addRenderableWidget(modeButton);
        this.addRenderableWidget(playModeButton);
        this.addRenderableWidget(confirm);
        this.addRenderableWidget(later);
    }

    private Component modeLabel() {
        String color = switch (selectedMode) {
            case CLASSIC -> "§a";
            case ADVENTURE -> "§6";
            case CHAOS -> "§c";
        };
        String desc = switch (selectedMode) {
            case CLASSIC -> " (спокойно, ~7-10 мин)";
            case ADVENTURE -> " (баланс, ~4-6 мин)";
            case CHAOS -> " (безумие, ~2-3 мин)";
        };
        return Component.literal("Интенсивность: " + color + selectedMode.getDisplayName().getString() + "§r" + desc);
    }

    private Component playModeLabel() {
        String desc = selectedPlayMode == PlayMode.SOLO
                ? " (выбираешь сам)"
                : " (голосование игроков)";
        return Component.literal("Формат: §b" + selectedPlayMode.getDisplayName().getString() + "§r" + desc);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g);
        super.render(g, mouseX, mouseY, partialTick);

        int centerX = this.width / 2;
        int y = this.height / 2 - 90;

        g.drawCenteredString(this.font, this.title, centerX, y, 0xFFAAFF);
        g.drawCenteredString(this.font, Component.literal("§7Каждый мир — новая история. Выбери, как судьба будет вмешиваться."), centerX, y + 14, 0xCCCCCC);

        // Mode descriptions
        int descY = this.height / 2 + 85;
        String line1 = switch (selectedMode) {
            case CLASSIC -> "§7Классика: мягкие выборы, реже события, подходит для спокойного выживания.";
            case ADVENTURE -> "§7Приключение: баланс драмы и хаоса. Самый «ютубный» режим.";
            case CHAOS -> "§7Безумие: частые и радикальные выборы. Мир быстро выходит из-под контроля.";
        };
        String line2 = selectedPlayMode == PlayMode.COOP
                ? "§7Кооп: голосуйте вместе. " + (com.fatecraft.compat.ModIntegrations.hasPlasmoVoice()
                    ? "Plasmo Voice обнаружен — обсуждайте выбор в войсе!"
                    : "Идеально обсуждать выбор в голосовом чате.")
                : "§7Соло: решение принимаешь ты один.";

        g.drawCenteredString(this.font, Component.literal(line1), centerX, descY, 0xAAAAAA);
        g.drawCenteredString(this.font, Component.literal(line2), centerX, descY + 12, 0xAAAAAA);
        g.drawCenteredString(this.font, Component.literal("§8Можно изменить позже командой /fatecraft mode"), centerX, descY + 28, 0x888888);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
