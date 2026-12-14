package com.fatecraft.client;

import com.fatecraft.network.C2SSubmitVotePacket;
import com.fatecraft.network.NetworkHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

public class ChoiceScreen extends Screen {
    private final List<Button> optionButtons = new ArrayList<>();
    private int tickCounter = 0;

    public ChoiceScreen() {
        super(Component.literal("Выбор судьбы"));
    }

    @Override
    protected void init() {
        rebuildButtons();
    }

    private void rebuildButtons() {
        this.clearWidgets();
        optionButtons.clear();

        List<ClientFateState.ClientChoiceOption> options = ClientFateState.getActiveOptions();
        if (options.isEmpty()) return;

        int panelW = Math.min(560, this.width - 20);
        int cardW = panelW - 40;
        int cardH = 22;
        int gap = 18; // space for description text below button
        int totalH = options.size() * (cardH + gap);
        int startY = this.height / 2 - totalH / 2 + 30;
        int startX = this.width / 2 - cardW / 2;

        for (int i = 0; i < options.size(); i++) {
            final int idx = i;
            ClientFateState.ClientChoiceOption opt = options.get(i);
            Button btn = Button.builder(Component.literal(labelFor(opt, idx)), b -> onSelect(idx))
                    .bounds(startX, startY + i * (cardH + gap), cardW, cardH)
                    .build();
            if (ClientFateState.getSelectedOption() >= 0) {
                btn.active = false;
            }
            this.addRenderableWidget(btn);
            optionButtons.add(btn);
        }
    }

    private String labelFor(ClientFateState.ClientChoiceOption opt, int idx) {
        String rarityMark = switch (opt.rarityId) {
            case "common" -> "§a";
            case "uncommon" -> "§b";
            case "rare" -> "§6";
            case "legendary" -> "§d";
            case "cursed" -> "§c";
            default -> "§f";
        };
        String selected = ClientFateState.getSelectedOption() == idx ? " §a[ВЫБРАНО]" : "";
        return rarityMark + (idx + 1) + ". " + opt.title + selected;
    }

    private void onSelect(int idx) {
        if (ClientFateState.getSelectedOption() >= 0) return;
        if (idx < 0 || idx >= ClientFateState.getActiveOptions().size()) return;
        ClientFateState.setSelectedOption(idx);
        NetworkHandler.sendToServer(new C2SSubmitVotePacket(idx));
        rebuildButtons();
    }

    @Override
    public void tick() {
        super.tick();
        tickCounter++;

        // Local countdown for display (server is authoritative)
        if (tickCounter % 20 == 0 && ClientFateState.getVoteSecondsRemaining() > 0) {
            ClientFateState.setVoteSecondsRemaining(ClientFateState.getVoteSecondsRemaining() - 1);
        }

        if (!ClientFateState.hasActiveChoice()) {
            Minecraft.getInstance().setScreen(null);
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g);

        int panelW = Math.min(560, this.width - 20);
        int panelH = Math.min(340, this.height - 20);
        int panelX = this.width / 2 - panelW / 2;
        int panelY = this.height / 2 - panelH / 2;

        // Panel background
        g.fill(panelX, panelY, panelX + panelW, panelY + panelH, 0xD0101018);
        // Border
        g.fill(panelX, panelY, panelX + panelW, panelY + 2, 0xFFAA55FF);
        g.fill(panelX, panelY + panelH - 2, panelX + panelW, panelY + panelH, 0xFFAA55FF);
        g.fill(panelX, panelY, panelX + 2, panelY + panelH, 0xFFAA55FF);
        g.fill(panelX + panelW - 2, panelY, panelX + panelW, panelY + panelH, 0xFFAA55FF);

        // Header
        g.drawCenteredString(this.font, Component.literal("§5§l✦ СУДЬБА ПРЕДЛАГАЕТ ВЫБОР ✦"), this.width / 2, panelY + 10, 0xFFDD88FF);
        g.drawCenteredString(this.font, Component.literal("§f§l" + ClientFateState.getActiveTitle()), this.width / 2, panelY + 26, 0xFFFFFF);

        // Description (wrap-ish: trim if too long)
        String desc = ClientFateState.getActiveDescription();
        g.drawCenteredString(this.font, Component.literal("§7" + trimToWidth(desc, panelW - 30)), this.width / 2, panelY + 42, 0xCCCCCC);

        // Timer
        int seconds = ClientFateState.getVoteSecondsRemaining();
        String timerColor = seconds <= 5 ? "§c" : (seconds <= 10 ? "§e" : "§a");
        String timerText = timerColor + "⏱ " + Math.max(0, seconds) + " сек.";
        g.drawCenteredString(this.font, Component.literal(timerText), this.width / 2, panelY + 58, 0xFFFFFF);

        // Render widgets (buttons)
        super.render(g, mouseX, mouseY, partialTick);

        // Draw option descriptions and rarity labels
        List<ClientFateState.ClientChoiceOption> options = ClientFateState.getActiveOptions();
        int cardW = panelW - 40;
        int cardH = 22;
        int gap = 18;
        int totalH = options.size() * (cardH + gap);
        int startY = this.height / 2 - totalH / 2 + 30;
        int startX = this.width / 2 - cardW / 2;

        for (int i = 0; i < options.size(); i++) {
            ClientFateState.ClientChoiceOption opt = options.get(i);
            int y = startY + i * (cardH + gap);

            // description below button
            String d = trimToWidth(opt.description == null ? "" : opt.description, cardW - 10);
            g.drawString(this.font, Component.literal("§8" + d), startX + 4, y + cardH + 2, 0xAAAAAA, false);

            // rarity on the right side above description
            String rarity = rarityLabel(opt.rarityId);
            int rarityW = this.font.width(rarity);
            int rx = startX + cardW - rarityW - 6;
            int ry = y - 10;
            if (ry > panelY + 66) {
                g.drawString(this.font, Component.literal(rarity), rx, ry, opt.color, false);
            }
        }

        // Footer hint
        String hint = ClientFateState.getSelectedOption() >= 0
                ? "§7Голос принят. Ждём результат..."
                : "§7Кликни по варианту, чтобы выбрать судьбу.";
        g.drawCenteredString(this.font, Component.literal(hint), this.width / 2, panelY + panelH - 14, 0xAAAAAA);

        // Mode indicator
        String modeText = "§8" + ClientFateState.getFateMode().getDisplayName().getString() + " / " + ClientFateState.getPlayMode().getDisplayName().getString();
        g.drawString(this.font, Component.literal(modeText), panelX + 8, panelY + panelH - 14, 0x888888, false);
    }

    private String rarityLabel(String rarityId) {
        return switch (rarityId) {
            case "common" -> "§a[Обычный]";
            case "uncommon" -> "§b[Необычный]";
            case "rare" -> "§6[Редкий]";
            case "legendary" -> "§d[Легендарный]";
            case "cursed" -> "§c[Проклятый]";
            default -> "§7[" + rarityId + "]";
        };
    }

    private String trimToWidth(String text, int maxWidth) {
        if (text == null) return "";
        if (this.font.width(text) <= maxWidth) return text;
        String ellipsis = "...";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            String next = sb.toString() + text.charAt(i);
            if (this.font.width(next) + this.font.width(ellipsis) > maxWidth) break;
            sb.append(text.charAt(i));
        }
        return sb + ellipsis;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return true;
    }
}
