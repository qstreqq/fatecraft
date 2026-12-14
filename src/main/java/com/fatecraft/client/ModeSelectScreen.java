package com.fatecraft.client;

import com.fatecraft.core.FateMode;
import com.fatecraft.core.PlayMode;
import com.fatecraft.network.C2SSelectModePacket;
import com.fatecraft.network.NetworkHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

public class ModeSelectScreen extends Screen {
    private FateMode selectedMode = FateMode.ADVENTURE;
    private PlayMode selectedPlayMode = PlayMode.SOLO;

    public ModeSelectScreen() {
        super(Component.literal("WTFate — Настройка мира"));
        this.selectedMode = ClientFateState.getFateMode();
        this.selectedPlayMode = ClientFateState.getPlayMode();
    }

    @Override
    protected void init() {
        int centerX = this.width / 2;
        int centerY = this.height / 2;

        Button modeButton = Button.builder(modeLabel(), btn -> {
                    selectedMode = selectedMode.next();
                    btn.setMessage(modeLabel());
                    Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
                })
                .bounds(centerX - 160, centerY - 35, 320, 20)
                .build();

        Button playModeButton = Button.builder(playModeLabel(), btn -> {
                    selectedPlayMode = selectedPlayMode.next();
                    btn.setMessage(playModeLabel());
                    Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
                })
                .bounds(centerX - 160, centerY - 10, 320, 20)
                .build();

        Button confirm = Button.builder(Component.literal("§a§lНАЧАТЬ ХАОС"), btn -> {
                    NetworkHandler.sendToServer(new C2SSelectModePacket(selectedMode, selectedPlayMode));
                    ClientFateState.setMode(selectedMode, selectedPlayMode, true);
                    ClientFateState.setPendingModeSelect(false);
                    Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.ENDER_DRAGON_GROWL, 0.7f));
                    this.minecraft.setScreen(null);
                })
                .bounds(centerX - 160, centerY + 25, 320, 20)
                .build();

        Button later = Button.builder(Component.literal("Позже (оператор выберет)"), btn -> {
                    ClientFateState.setPendingModeSelect(false);
                    this.minecraft.setScreen(null);
                })
                .bounds(centerX - 160, centerY + 50, 320, 20)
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
            case CLASSIC -> " (быстрее, ~2-4 мин)";
            case ADVENTURE -> " (мемный баланс, ~1.5-3 мин)";
            case CHAOS -> " (БЕЗУМИЕ, ~30-90 сек)";
        };
        return Component.literal("Интенсивность: " + color + selectedMode.getDisplayName().getString() + "§r" + desc);
    }

    private Component playModeLabel() {
        String desc = selectedPlayMode == PlayMode.SOLO
                ? " (каждый сам за себя / соло)"
                : " (кооп: общее голосование + личные выборы)";
        return Component.literal("Формат: §b" + selectedPlayMode.getDisplayName().getString() + "§r" + desc);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g);

        int panelW = Math.min(420, this.width - 30);
        int panelH = 220;
        int panelX = this.width / 2 - panelW / 2;
        int panelY = this.height / 2 - 110;
        g.fill(panelX, panelY, panelX + panelW, panelY + panelH, 0xCC141018);
        g.fill(panelX, panelY, panelX + panelW, panelY + 3, 0xFFCC55FF);

        super.render(g, mouseX, mouseY, partialTick);

        int centerX = this.width / 2;
        int y = panelY + 14;

        g.drawCenteredString(this.font, Component.literal("§5§l✦ WTFate ✦"), centerX, y, 0xFFEE88FF);
        g.drawCenteredString(this.font, Component.literal("§fВыбери, насколько судьба будет издеваться"), centerX, y + 14, 0xFFFFFF);
        g.drawCenteredString(this.font, Component.literal("§7Мемы, хаос, превращения, штормы выборов."), centerX, y + 26, 0xCCCCCC);

        int descY = panelY + panelH - 48;
        String line1 = switch (selectedMode) {
            case CLASSIC -> "§7Классика: весело, но ещё можно жить.";
            case ADVENTURE -> "§7Приключение: идеальный мемный хаос для компании.";
            case CHAOS -> "§cБезумие: мир теряет контроль. Ты тоже.";
        };
        String line2 = selectedPlayMode == PlayMode.COOP
                ? "§7Кооп: голосуйте вместе + личные выборы. " + (com.fatecraft.compat.ModIntegrations.hasPlasmoVoice()
                    ? "Plasmo Voice найден — орите в войс."
                    : "Ору в войсе приветствуется.")
                : "§7Соло: судьба издевается лично над тобой.";

        g.drawCenteredString(this.font, Component.literal(line1), centerX, descY, 0xAAAAAA);
        g.drawCenteredString(this.font, Component.literal(line2), centerX, descY + 12, 0xAAAAAA);
        g.drawCenteredString(this.font, Component.literal("§8Потом можно поменять: /fatecraft mode"), centerX, descY + 28, 0x888888);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
