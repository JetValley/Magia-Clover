package com.jetvalley.magiaclover.client;

import com.jetvalley.magiaclover.MagiaClover;
import com.jetvalley.magiaclover.client.render.CasaFx;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Pantalla de "La Casa Siempre Gana": marcador de ronda (arriba a la izquierda, libre de otros textos) y el mini título
 * del evento que salió en el dado (arriba al centro, debajo de las barras de jefe, lejos del título grande del centro).
 */
public final class CasaHud {
    private static final ResourceLocation DICE = new ResourceLocation(MagiaClover.MODID, "textures/fx/gb_dice.png");
    private static int lastRound = -1;
    private static int popAt;

    public static void render(GuiGraphics g, int width, int height, float partial) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || mc.player == null || !CasaFx.hudActive()) {
            lastRound = -1;
            return;
        }
        RenderSystem.enableBlend();
        round(g, mc, partial);
        banner(g, mc, width, height, partial);
    }

    private static void round(GuiGraphics g, Minecraft mc, float partial) {
        int round = CasaFx.hudRound();
        if (round <= 0) {
            lastRound = -1;
            return;
        }
        float now = mc.player.tickCount + partial;
        if (round != lastRound) {
            lastRound = round;
            popAt = mc.player.tickCount;
        }
        float pop = Mth.clamp(1f - (now - popAt) / 12f, 0f, 1f);
        float sc = 1f + 0.28f * pop;
        int x = 8, y = 8, w = 118, h = 32;
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(sc, sc, 1f);
        boolean fin = round >= 6;
        int border = fin ? 0xFFFF5A3C : 0xFFE0B040;
        g.fill(0, 0, w, h, 0xD0120A08);
        g.fill(0, 0, w, 1, border);
        g.fill(0, h - 1, w, h, border);
        g.fill(0, 0, 1, h, border);
        g.fill(w - 1, 0, w, h, border);
        if (fin) {
            boolean blink = (mc.player.tickCount / 3) % 2 == 0;
            Component t = Component.translatable("hud.magiaclover.casa.final").withStyle(ChatFormatting.BOLD);
            g.drawString(mc.font, t, 8, 6, blink ? 0xFFFFE066 : 0xFFFF6A4C, true);
            g.drawString(mc.font, "7  7  7", 8, 19, blink ? 0xFFFF4C4C : 0xFFFFD866, true);
        } else {
            Component t = Component.translatable("hud.magiaclover.casa.round", round, 5).withStyle(ChatFormatting.BOLD);
            g.drawString(mc.font, t, 8, 6, 0xFFFFD866, true);
            for (int i = 0; i < 5; i++) {
                boolean on = i < round;
                boolean cur = i == round - 1;
                int col = on ? ((cur && (mc.player.tickCount / 4) % 2 == 0) ? 0xFFFFFFFF : 0xFFFFC83A) : 0xFF4A3A2E;
                g.drawString(mc.font, "\u25C6", 8 + i * 12, 19, col, true);
            }
        }
        g.pose().popPose();
    }

    private static void banner(GuiGraphics g, Minecraft mc, int width, int height, float partial) {
        int type = CasaFx.bannerType();
        if (type < 0) {
            return;
        }
        float age = CasaFx.bannerAge() + partial;
        float life = CasaFx.bannerLife();
        float in = Mth.clamp(age / 7f, 0f, 1f);
        float out = Mth.clamp((life - age) / 12f, 0f, 1f);
        float a = Math.min(in, out);
        if (a <= 0.02f) {
            return;
        }
        Component name = Component.translatable("event.magiaclover.casa." + type).withStyle(ChatFormatting.BOLD);
        Component desc;
        if (type == 8 && CasaFx.bannerColor() > 0) {
            desc = Component.translatable("event.magiaclover.casa.8.desc", Component.translatable("event.magiaclover.casa.color." + CasaFx.bannerColor()));
        } else {
            desc = Component.translatable("event.magiaclover.casa." + type + ".desc");
        }
        float ns = 1.5f;
        int nw = (int) (mc.font.width(name) * ns);
        int dw = mc.font.width(desc);
        int bw = Math.max(nw, dw) + 56;
        int bh = 36;
        int bx = (width - bw) / 2;
        float slide = (1f - in) * -18f;
        int by = (int) (Math.max(46, height * 0.2f) + slide);
        int al = (int) (255 * a);
        int bg = ((int) (0xD0 * a) << 24) | 0x120A08;
        boolean fin = type == 14;
        int border = ((al) << 24) | (fin ? 0xFF5A3C : 0xE0B040);
        g.fill(bx, by, bx + bw, by + bh, bg);
        g.fill(bx, by, bx + bw, by + 1, border);
        g.fill(bx, by + bh - 1, bx + bw, by + bh, border);
        g.fill(bx, by, bx + 1, by + bh, border);
        g.fill(bx + bw - 1, by, bx + bw, by + bh, border);
        // dado con la cara que salió
        int face = Math.max(0, Math.min(5, CasaFx.bannerFace() - 1));
        if (CasaFx.bannerFace() >= 1 && CasaFx.bannerFace() <= 6) {
            RenderSystem.setShaderColor(1f, 1f, 1f, a);
            g.blit(DICE, bx + 8, by + 6, 24, 24, (face % 3) * 64, (face / 3) * 64, 64, 64, 192, 128);
            RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        } else {
            g.drawString(mc.font, "\u2605", bx + 14, by + 14, (al << 24) | 0xFFD866, true);
        }
        g.pose().pushPose();
        g.pose().translate(bx + 40 + (bw - 48 - nw) / 2f, by + 5, 0);
        g.pose().scale(ns, ns, 1f);
        g.drawString(mc.font, name, 0, 0, (al << 24) | (fin ? 0xFF6A4C : 0xFFD866), true);
        g.pose().popPose();
        g.drawString(mc.font, desc, bx + 40 + (bw - 48 - dw) / 2, by + 22, (al << 24) | 0xE8DCC0, true);
    }

    private CasaHud() {
    }
}
