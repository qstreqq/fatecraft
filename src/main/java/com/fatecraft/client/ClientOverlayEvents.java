package com.fatecraft.client;

import com.fatecraft.FateCraft;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Random;

@Mod.EventBusSubscriber(modid = FateCraft.MOD_ID, value = Dist.CLIENT)
public class ClientOverlayEvents {
    private static final String[] ADHD_LABELS = {
            "SOAP CUTTING", "CARPET CLEANING", "SUBWAY SURF", "SLIME ASMR",
            "SATISFYING", "PRESSURE WASH", "KINETIC SAND", "ODDLY SATISFYING"
    };

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;

        String mode = ClientPlayerState.getMode(mc.player.getUUID());
        if ("ADHD".equals(mode)) {
            renderAdhd(event.getGuiGraphics(), mc);
        } else if ("BHOP".equals(mode)) {
            renderBhop(event.getGuiGraphics(), mc);
        }
    }

    private static void renderAdhd(GuiGraphics g, Minecraft mc) {
        int w = mc.getWindow().getGuiScaledWidth();
        int h = mc.getWindow().getGuiScaledHeight();
        long t = System.currentTimeMillis();

        // semi-chaotic "brainrot" panels
        drawPanel(g, mc, (int)(w * 0.05 + (Math.sin(t/700.0) * 20)), (int)(h*0.10 + (Math.cos(t/900.0)*10)), 120, 70, ADHD_LABELS[0], 0xFF55FF55, t);
        drawPanel(g, mc, (int)(w * 0.68 + (Math.sin(t/650.0) * 18)), (int)(h*0.12 + (Math.sin(t/800.0)*12)), 120, 70, ADHD_LABELS[1], 0xFF55FFFF, t + 200);
        drawPanel(g, mc, (int)(w * 0.10 + (Math.cos(t/500.0) * 25)), (int)(h*0.62 + (Math.sin(t/770.0)*10)), 120, 70, ADHD_LABELS[2], 0xFFFFAA00, t + 400);
        drawPanel(g, mc, (int)(w * 0.70 + (Math.cos(t/720.0) * 15)), (int)(h*0.62 + (Math.cos(t/600.0)*14)), 120, 70, ADHD_LABELS[3], 0xFFFF55FF, t + 600);

        // center warning
        String title = "СДВГ РЕЖИМ";
        int tw = mc.font.width(title);
        g.drawString(mc.font, title, (w - tw) / 2, 8, 0xFFFF55FF, true);

        // fake "attention" bar
        int barW = 140;
        int barX = (w - barW) / 2;
        int barY = 20;
        g.fill(barX - 2, barY - 2, barX + barW + 2, barY + 10, 0xAA000000);
        float pulse = (float)(0.5 + 0.5 * Math.sin(t / 250.0));
        int fill = (int)(barW * pulse);
        g.fill(barX, barY, barX + fill, barY + 8, 0xFFFF66CC);
        String sub = "фокус: " + (int)(pulse * 100) + "%";
        g.drawString(mc.font, sub, (w - mc.font.width(sub)) / 2, 30, 0xFFFFFFAA, true);
    }

    private static void drawPanel(GuiGraphics g, Minecraft mc, int x, int y, int pw, int ph, String label, int accent, long t) {
        // background
        g.fill(x, y, x + pw, y + ph, 0xAA000000);
        g.fill(x, y, x + pw, y + 12, 0xCC222222);
        g.fill(x, y + ph - 4, x + pw, y + ph, accent);

        // label
        String text = label;
        int tw = mc.font.width(text);
        float scale = tw > (pw - 6) ? (float)(pw - 6) / tw : 1.0f;
        if (scale < 1.0f) {
            g.pose().pushPose();
            g.pose().translate(x + 3, y + 2, 0);
            g.pose().scale(scale, scale, 1f);
            g.drawString(mc.font, text, 0, 0, 0xFFFFFFFF, false);
            g.pose().popPose();
        } else {
            g.drawString(mc.font, text, x + 3, y + 2, 0xFFFFFFFF, false);
        }

        // fake "video" content: moving bars
        int innerX = x + 4;
        int innerY = y + 16;
        int innerW = pw - 8;
        int innerH = ph - 24;
        g.fill(innerX, innerY, innerX + innerW, innerY + innerH, 0xFF111111);

        // moving stripes
        int offset = (int)((t / 40) % innerW);
        for (int i = -innerW; i < innerW * 2; i += 12) {
            int sx = innerX + i + offset;
            int ex = sx + 6;
            int c1 = Math.max(innerX, sx);
            int c2 = Math.min(innerX + innerW, ex);
            if (c2 > c1) {
                int color = ((i / 12) % 2 == 0) ? 0x44FFFFFF : 0x22FFAAFF;
                g.fill(c1, innerY, c2, innerY + innerH, color);
            }
        }

        // fake play icon
        int cx = innerX + innerW / 2;
        int cy = innerY + innerH / 2;
        g.fill(cx - 6, cy - 6, cx + 6, cy + 6, 0xAAFFFFFF);
        g.drawString(mc.font, "▶", cx - 3, cy - 4, 0xFF000000, false);

        // progress bar
        int pbY = y + ph - 9;
        int pbW = pw - 8;
        g.fill(x + 4, pbY, x + 4 + pbW, pbY + 3, 0xFF444444);
        int prog = (int)((t / 80) % pbW);
        g.fill(x + 4, pbY, x + 4 + prog, pbY + 3, accent);
    }

    private static void renderBhop(GuiGraphics g, Minecraft mc) {
        int w = mc.getWindow().getGuiScaledWidth();
        int h = mc.getWindow().getGuiScaledHeight();

        double vx = mc.player.getDeltaMovement().x;
        double vz = mc.player.getDeltaMovement().z;
        double speed = Math.sqrt(vx * vx + vz * vz) * 20.0; // blocks/sec approx
        String speedStr = String.format("%.1f u/s", speed);
        String title = "BHOP MODE";

        int titleW = mc.font.width(title);
        int speedW = mc.font.width(speedStr);
        int boxW = Math.max(120, Math.max(titleW, speedW) + 20);
        int x = (w - boxW) / 2;
        int y = h - 70;

        g.fill(x, y, x + boxW, y + 38, 0x99000000);
        g.fill(x, y, x + boxW, y + 2, 0xFF55FFFF);
        g.drawString(mc.font, title, x + (boxW - titleW) / 2, y + 6, 0xFF55FFFF, true);
        g.drawString(mc.font, speedStr, x + (boxW - speedW) / 2, y + 20, 0xFFFFFFFF, true);

        // small hint
        String hint = "ПРЫГАЙ И НЕ ОСТАНАВЛИВАЙСЯ";
        int hw = mc.font.width(hint);
        g.drawString(mc.font, hint, (w - hw) / 2, y - 12, 0xFFAAAAAA, true);
    }
}
