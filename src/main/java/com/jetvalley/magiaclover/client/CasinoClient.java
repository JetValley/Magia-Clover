package com.jetvalley.magiaclover.client;

import com.jetvalley.magiaclover.MagiaClover;
import com.jetvalley.magiaclover.network.CasinoHudPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Estado del casino en el cliente y panel superior con las fichas compartidas y la meta de la zona. */
public final class CasinoClient {
    public static final ResourceLocation CHIPS = new ResourceLocation(MagiaClover.MODID, "textures/gui/casino/chips.png");
    public static int chips, goal, zone, base;
    public static float shown;
    private static long lastHud;
    private static int lastChips = -1;
    private static long flashAt;
    private static int flashDir;

    private CasinoClient() {
    }

    public static void hud(CasinoHudPacket p) {
        if (lastChips >= 0 && p.chips != lastChips) {
            flashAt = System.currentTimeMillis();
            flashDir = Integer.compare(p.chips, lastChips);
        }
        lastChips = p.chips;
        chips = p.chips;
        goal = p.goal;
        zone = p.zone;
        base = p.base;
        lastHud = System.currentTimeMillis();
    }

    public static boolean active() {
        return System.currentTimeMillis() - lastHud < 2500;
    }

    public static void render(GuiGraphics g, int w, int h) {
        Minecraft mc = Minecraft.getInstance();
        if (!active() || zone >= 4 || mc.options.hideGui || mc.screen instanceof CasinoScreen) {
            return;
        }
        shown += (chips - shown) * 0.12f;
        if (Math.abs(chips - shown) < 1) {
            shown = chips;
        }
        int x = 8, y = 8, pw = 132, ph = goal > 0 ? 46 : 34;
        g.fill(x - 1, y - 1, x + pw + 1, y + ph + 1, 0xFFC9A04A);
        g.fill(x, y, x + pw, y + ph, 0xDD14060A);
        g.fill(x, y, x + pw, y + 2, 0xFF8E1020);
        g.blit(CHIPS, x + 4, y + 7, 18, 18, 64, 0, 64, 64, 320, 64);
        long since = System.currentTimeMillis() - flashAt;
        int col = since < 700 ? (flashDir > 0 ? 0xFF6BFF8A : 0xFFFF6B6B) : 0xFFFFE08A;
        g.pose().pushPose();
        g.pose().translate(x + 26, y + 7, 0);
        float sc = since < 300 ? 1.25f - since / 1200f : 1f;
        g.pose().scale(1.5f * sc, 1.5f * sc, 1f);
        g.drawString(mc.font, String.valueOf(Math.round(shown)), 0, 0, col, true);
        g.pose().popPose();
        g.drawString(mc.font, "FICHAS DEL GRUPO", x + 26, y + 20, 0xFFB08A4A, false);
        if (goal > 0) {
            float f = Mth.clamp(shown / goal, 0f, 1f);
            int bx = x + 5, by = y + 33, bw = pw - 10;
            g.fill(bx - 1, by - 1, bx + bw + 1, by + 7, 0xFF3A2A12);
            g.fill(bx, by, bx + bw, by + 6, 0xFF1A0A0E);
            g.fill(bx, by, bx + (int) (bw * f), by + 6, f >= 1f ? 0xFF6BFF8A : 0xFFE0B040);
            g.drawString(mc.font, "Meta " + goal, bx + 2, by - 0, 0xFFFFFFFF, true);
        }
    }
}
