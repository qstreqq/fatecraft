package com.fatecraft.client;

import com.fatecraft.network.C2SSubmitVotePacket;
import com.fatecraft.network.NetworkHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

import java.util.ArrayList;
import java.util.List;

public class ChoiceScreen extends Screen {
    private final List<Button> optionButtons = new ArrayList<>();
    private int tickCounter = 0;
    private int initialSeconds = 30;

    public ChoiceScreen() {
        super(Component.literal("Выбор судьбы"));
    }

    @Override
    protected void init() {
        this.initialSeconds = Math.max(1, ClientFateState.getVoteSecondsRemaining());
        rebuildButtons();
    }

    private void rebuildButtons() {
        this.clearWidgets();
        optionButtons.clear();

        List<ClientFateState.ClientChoiceOption> options = ClientFateState.getActiveOptions();
        if (options.isEmpty()) return;

        int panelW = Math.min(560, this.width - 20);
        int cardW = panelW - 40;
        int cardH = 24;
        int gap = 18; // space for description text below button
        int totalH = options.size() * (cardH + gap);
        int startY = this.height / 2 - totalH / 2 + 36;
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
            case "legendary" -> "§d§l";
            case "cursed" -> "§c";
            default -> "§f";
        };
        String selected = ClientFateState.getSelectedOption() == idx ? " §a§l[ВЫБРАНО]" : "";
        return rarityMark + (idx + 1) + ". " + opt.title + selected;
    }

    private void onSelect(int idx) {
        if (ClientFateState.getSelectedOption() >= 0) return;
        if (idx < 0 || idx >= ClientFateState.getActiveOptions().size()) return;
        ClientFateState.setSelectedOption(idx);
        NetworkHandler.sendToServer(new C2SSubmitVotePacket(idx));
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BELL.value(), 1.2f));
        rebuildButtons();
    }

    @Override
    public void tick() {
        super.tick();
        tickCounter++;

        // Local countdown for display (server is authoritative)
        if (tickCounter % 20 == 0 && ClientFateState.getVoteSecondsRemaining() > 0) {
            ClientFateState.setVoteSecondsRemaining(ClientFateState.getVoteSecondsRemaining() - 1);
            int sec = ClientFateState.getVoteSecondsRemaining();
            if (sec == 5 || sec == 3 || sec == 2 || sec == 1) {
                Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_HAT.value(), 1.0f));
            }
        }

        if (!ClientFateState.hasActiveChoice()) {
            Minecraft.getInstance().setScreen(null);
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g);

        int panelW = Math.min(580, this.width - 20);
        int panelH = Math.min(360, this.height - 20);
        int panelX = this.width / 2 - panelW / 2;
        int panelY = this.height / 2 - panelH / 2;

        // Panel background
        g.fill(panelX, panelY, panelX + panelW, panelY + panelH, 0xE614101A);
        // Accent top strip
        g.fill(panelX, panelY, panelX + panelW, panelY + 4, 0xFFB04BFF);
        g.fill(panelX, panelY + panelH - 2, panelX + panelW, panelY + panelH, 0xFF6A2E99);
        g.fill(panelX, panelY, panelX + 2, panelY + panelH, 0xFF6A2E99);
        g.fill(panelX + panelW - 2, panelY, panelX + panelW, panelY + panelH, 0xFF6A2E99);

        // Header
        g.drawCenteredString(this.font, Component.literal("§5§l✦ WTFate ✦"), this.width / 2, panelY + 10, 0xFFDD88FF);
        g.drawCenteredString(this.font, Component.literal("§f§l" + ClientFateState.getActiveTitle()), this.width / 2, panelY + 26, 0xFFFFFF);

        // Description
        String desc = ClientFateState.getActiveDescription();
        g.drawCenteredString(this.font, Component.literal("§7" + trimToWidth(desc, panelW - 30)), this.width / 2, panelY + 42, 0xCCCCCC);

        // Timer bar
        int seconds = Math.max(0, ClientFateState.getVoteSecondsRemaining());
        int barW = Math.min(260, panelW - 80);
        int barX = this.width / 2 - barW / 2;
        int barY = panelY + 56;
        g.fill(barX - 1, barY - 1, barX + barW + 1, barY + 9, 0xFF222222);
        float ratio = initialSeconds <= 0 ? 0 : Math.min(1f, (float) seconds / (float) initialSeconds);
        int fillW = (int) (barW * ratio);
        int barColor = seconds <= 5 ? 0xFFFF5555 : (seconds <= 10 ? 0xFFFFCC55 : 0xFF66DD88);
        g.fill(barX, barY, barX + fillW, barY + 8, barColor);
        String timerText = (seconds <= 5 ? "§c" : (seconds <= 10 ? "§e" : "§a")) + seconds + " сек";
        g.drawCenteredString(this.font, Component.literal(timerText), this.width / 2, barY + 11, 0xFFFFFF);

        // Render widgets (buttons)
        super.render(g, mouseX, mouseY, partialTick);

        // Draw option descriptions and rarity labels
        List<ClientFateState.ClientChoiceOption> options = ClientFateState.getActiveOptions();
        int cardW = panelW - 40;
        int cardH = 24;
        int gap = 18;
        int totalH = options.size() * (cardH + gap);
        int startY = this.height / 2 - totalH / 2 + 36;
        int startX = this.width / 2 - cardW / 2;

        for (int i = 0; i < options.size(); i++) {
            ClientFateState.ClientChoiceOption opt = options.get(i);
            int y = startY + i * (cardH + gap);

            // rarity pill
            String rarity = rarityLabel(opt.rarityId);
            int rarityW = this.font.width(rarity);
            int rx = startX + cardW - rarityW - 6;
            int ry = y - 10;
            if (ry > panelY + 72) {
                g.fill(rx - 3, ry - 1, rx + rarityW + 3, ry + 9, 0x88000000);
                g.drawString(this.font, Component.literal(rarity), rx, ry, opt.color, false);
            }

            // description below button
            String d = trimToWidth(opt.description == null ? "" : opt.description, cardW - 10);
            g.drawString(this.font, Component.literal("§8" + d), startX + 4, y + cardH + 2, 0xB0B0B0, false);
        }

        // Footer hint
        String hint = ClientFateState.getSelectedOption() >= 0
                ? "§aГолос принят. §7Ждём исход судьбы..."
                : "§7Кликни по варианту. §fСудьба не ждёт.";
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
