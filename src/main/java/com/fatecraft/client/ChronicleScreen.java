package com.fatecraft.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

public class ChronicleScreen extends Screen {
    private final List<String> entries;
    private int scroll = 0;

    public ChronicleScreen(List<String> entries) {
        super(Component.literal("Хроника мира"));
        this.entries = entries == null ? new ArrayList<>() : new ArrayList<>(entries);
    }

    @Override
    protected void init() {
        int x = this.width / 2 - 60;
        int y = this.height - 28;
        this.addRenderableWidget(Button.builder(Component.literal("Закрыть"), b -> onClose())
                .bounds(x, y, 120, 20).build());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g);
        int panelW = Math.min(520, this.width - 30);
        int panelH = Math.min(320, this.height - 40);
        int px = this.width / 2 - panelW / 2;
        int py = this.height / 2 - panelH / 2;

        g.fill(px, py, px + panelW, py + panelH, 0xDD120F18);
        g.fill(px, py, px + panelW, py + 3, 0xFFCC66FF);
        g.fill(px, py + panelH - 2, px + panelW, py + panelH, 0xFF553377);

        g.drawCenteredString(this.font, Component.literal("§5§l✦ Хроника мира WTFate ✦"), this.width / 2, py + 10, 0xFFFFFF);
        g.drawCenteredString(this.font, Component.literal("§7Всё, что судьба уже натворила"), this.width / 2, py + 24, 0xAAAAAA);

        int listTop = py + 42;
        int listBottom = py + panelH - 36;
        int lineH = 12;
        int maxLines = Math.max(1, (listBottom - listTop) / lineH);

        if (entries.isEmpty()) {
            g.drawCenteredString(this.font, Component.literal("§7Пока тихо... судьба ещё не вмешивалась."), this.width / 2, listTop + 20, 0xAAAAAA);
        } else {
            int total = entries.size();
            int maxScroll = Math.max(0, total - maxLines);
            scroll = Math.max(0, Math.min(scroll, maxScroll));
            int start = Math.max(0, total - maxLines - scroll);
            int end = Math.min(total, start + maxLines);
            int y = listTop;
            for (int i = start; i < end; i++) {
                String line = entries.get(i);
                String prefix = "§8#" + (i + 1) + " ";
                String text = prefix + "§f" + line;
                // trim
                String trimmed = trim(text, panelW - 24);
                int color = (i == total - 1) ? 0xFFFFEE88 : 0xFFE6E6E6;
                g.drawString(this.font, Component.literal(trimmed), px + 10, y, color, false);
                y += lineH;
            }

            // scroll hint
            if (maxScroll > 0) {
                String hint = "§8Колёсико/стрелки: прокрутка (" + (start + 1) + "-" + end + "/" + total + ")";
                g.drawCenteredString(this.font, Component.literal(hint), this.width / 2, py + panelH - 24, 0x888888);
            }
        }

        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (delta > 0) scroll++;
        else if (delta < 0) scroll--;
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        // 265 up, 264 down
        if (keyCode == 265) { scroll++; return true; }
        if (keyCode == 264) { scroll--; return true; }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private String trim(String text, int maxWidth) {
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
}
