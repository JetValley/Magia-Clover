package com.jetvalley.magiaclover.client;

import com.jetvalley.magiaclover.entity.MagiaBoss;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

/**
 * Barra de jefe propia con un estilo por jefe: Guardián (oro y violeta), Yggra (hojas, vides y flores) y
 * Morvath (alas, plumas y un ojo rojo). Vida con estela de daño, muescas de fase, destellos y nombre ornamentado.
 */
public final class BossBarOverlay {
    private static float shown;
    private static float trail;
    private static float alpha;
    private static long last;
    private static LivingEntity boss;
    private static int lastPhase = 1;
    private static float phaseFlash;

    private static int rgb(int r, int g, int b, float a) {
        return ((int) (Mth.clamp(a, 0, 1) * 255) << 24) | (r << 16) | (g << 8) | b;
    }

    /** Colores por tema: marco, marco oscuro, fondo, vida inicio/fin, estela, nombre, sombra de nombre, subtítulo. */
    private record Theme(int[] frame, int[] frameDark, int[] bg, int[] hp0, int[] hp1, int[] trail, int[] name, int[] nameShadow, int[] sub, String l, String r) {
    }

    private static final Theme[] THEMES = {
            new Theme(new int[]{226, 178, 66}, new int[]{130, 92, 28}, new int[]{22, 10, 34}, new int[]{120, 40, 210}, new int[]{190, 90, 255},
                    new int[]{214, 150, 80}, new int[]{255, 214, 110}, new int[]{60, 20, 90}, new int[]{190, 150, 255}, "\u2726  ", "  \u2726"),
            new Theme(new int[]{176, 222, 92}, new int[]{70, 112, 34}, new int[]{8, 24, 12}, new int[]{26, 140, 40}, new int[]{196, 236, 64},
                    new int[]{232, 168, 72}, new int[]{226, 255, 150}, new int[]{14, 60, 20}, new int[]{150, 230, 130}, "\u2766  ", "  \u2766"),
            new Theme(new int[]{176, 168, 232}, new int[]{62, 52, 112}, new int[]{7, 5, 16}, new int[]{150, 18, 52}, new int[]{150, 70, 255},
                    new int[]{235, 220, 255}, new int[]{232, 226, 255}, new int[]{70, 20, 110}, new int[]{190, 160, 250}, "\u263D  ", "  \u263D"),
            new Theme(new int[]{130, 215, 255}, new int[]{30, 90, 170}, new int[]{4, 10, 30}, new int[]{40, 150, 255}, new int[]{160, 120, 255},
                    new int[]{225, 245, 255}, new int[]{210, 240, 255}, new int[]{20, 70, 150}, new int[]{150, 210, 255}, "\u26A1  ", "  \u26A1"),
            // 4 Soren (verde espíritu), 5 Magmor (brasa), 6 Aurelio (oro del alba), 7 jefe final (negro / carmesí)
            new Theme(new int[]{170, 255, 215}, new int[]{30, 110, 84}, new int[]{3, 18, 14}, new int[]{30, 170, 112}, new int[]{150, 255, 200},
                    new int[]{225, 255, 240}, new int[]{200, 255, 230}, new int[]{10, 90, 60}, new int[]{130, 240, 190}, "\u2694  ", "  \u2694"),
            new Theme(new int[]{255, 170, 60}, new int[]{140, 50, 10}, new int[]{28, 6, 2}, new int[]{200, 30, 10}, new int[]{255, 190, 40},
                    new int[]{255, 220, 120}, new int[]{255, 225, 150}, new int[]{110, 20, 4}, new int[]{255, 160, 80}, "\u2668  ", "  \u2668"),
            new Theme(new int[]{255, 226, 140}, new int[]{150, 100, 20}, new int[]{26, 16, 4}, new int[]{230, 160, 30}, new int[]{255, 236, 150},
                    new int[]{255, 246, 214}, new int[]{255, 240, 190}, new int[]{120, 70, 10}, new int[]{255, 220, 120}, "\u2600  ", "  \u2600"),
            new Theme(new int[]{230, 60, 70}, new int[]{100, 10, 20}, new int[]{12, 2, 4}, new int[]{120, 8, 20}, new int[]{255, 70, 60},
                    new int[]{255, 190, 150}, new int[]{255, 210, 190}, new int[]{90, 6, 14}, new int[]{255, 120, 110}, "\u2620  ", "  \u2620"),
            // 8 Mammón (carmesí y oro del casino)
            new Theme(new int[]{255, 214, 90}, new int[]{140, 90, 14}, new int[]{20, 2, 6}, new int[]{150, 10, 30}, new int[]{255, 60, 70},
                    new int[]{255, 226, 140}, new int[]{255, 230, 150}, new int[]{110, 8, 20}, new int[]{255, 190, 90}, "\u2660  ", "  \u2665"),
            // 9 Leviatán (azul abisal y espuma)
            new Theme(new int[]{140, 225, 255}, new int[]{20, 80, 160}, new int[]{2, 10, 28}, new int[]{20, 100, 220}, new int[]{90, 230, 240},
                    new int[]{220, 248, 255}, new int[]{200, 240, 255}, new int[]{10, 60, 140}, new int[]{130, 215, 255}, "\u2248  ", "  \u2248")
    };

    public static void render(GuiGraphics g, int width, int height) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.options.hideGui) {
            return;
        }
        long now = System.nanoTime();
        float dt = last == 0 ? 0.016f : Math.min(0.1f, (now - last) / 1.0e9f);
        last = now;
        LivingEntity found = null;
        double best = 0;
        for (var e : mc.level.entitiesForRendering()) {
            if (e instanceof MagiaBoss mb && mb.bossActive() && e instanceof LivingEntity le) {
                double d = le.distanceToSqr(mc.player);
                if (d < 110 * 110) {
                    double score = le.getMaxHealth() * 1000.0 - d;
                    if (found == null || score > best) {
                        best = score;
                        found = le;
                    }
                }
            }
        }
        if (found != null) {
            MagiaBoss mb = (MagiaBoss) found;
            if (boss != found) {
                boss = found;
                shown = trail = 0;
                lastPhase = mb.bossPhase();
            }
            float ratio = Mth.clamp(found.getHealth() / Math.max(1f, found.getMaxHealth()), 0, 1);
            shown += (ratio - shown) * Math.min(1f, dt * 10f);
            if (trail < ratio) {
                trail = ratio;
            }
            trail += (shown - trail) * Math.min(1f, dt * 1.6f);
            alpha = Math.min(1f, alpha + dt * 2.5f);
            if (mb.bossPhase() != lastPhase) {
                lastPhase = mb.bossPhase();
                phaseFlash = 1f;
            }
        } else {
            alpha = Math.max(0f, alpha - dt * 2.0f);
        }
        phaseFlash = Math.max(0f, phaseFlash - dt * 1.5f);
        if (alpha <= 0.01f || boss == null) {
            return;
        }
        MagiaBoss mb = (MagiaBoss) boss;
        Theme th = THEMES[Mth.clamp(mb.bossTheme(), 0, THEMES.length - 1)];
        float a = alpha;
        float t = (mc.level.getGameTime() + mc.getFrameTime());
        boolean big = mb.bossColossal();
        int w = Math.min(big ? 360 : 300, width - 60);
        int x = width / 2 - w / 2;
        int y = big ? 34 : 30;
        int h = big ? 13 : 11;
        int[] fr = th.frame, fd = th.frameDark;
        int gold = rgb(fr[0], fr[1], fr[2], a);
        int goldDark = rgb(fd[0], fd[1], fd[2], a);

        // fondo y marco doble
        g.fill(x - 6, y - 4, x + w + 6, y + h + 4, rgb(th.bg[0] / 2, th.bg[1] / 2, th.bg[2] / 2, 0.82f * a));
        g.fill(x - 4, y - 2, x + w + 4, y - 1, gold);
        g.fill(x - 4, y + h + 1, x + w + 4, y + h + 2, gold);
        g.fill(x - 4, y - 2, x - 3, y + h + 2, gold);
        g.fill(x + w + 3, y - 2, x + w + 4, y + h + 2, gold);
        g.fill(x - 2, y, x + w + 2, y + 1, goldDark);
        g.fill(x - 2, y + h - 1, x + w + 2, y + h, goldDark);
        g.fill(x, y + 1, x + w, y + h - 1, rgb(th.bg[0], th.bg[1], th.bg[2], a));

        // estela de daño
        int tw = (int) (w * trail);
        g.fill(x, y + 1, x + tw, y + h - 1, rgb(th.trail[0], th.trail[1], th.trail[2], 0.85f * a));
        // vida con degradado
        int fw = (int) (w * shown);
        float flash = phaseFlash;
        for (int i = 0; i < fw; i++) {
            float k = i / (float) w;
            int r = (int) Mth.lerp(k, th.hp0[0], th.hp1[0]) + (int) (flash * 60);
            int gg = (int) Mth.lerp(k, th.hp0[1], th.hp1[1]) + (int) (flash * 80);
            int b = (int) Mth.lerp(k, th.hp0[2], th.hp1[2]) + (int) (flash * 40);
            g.fill(x + i, y + 1, x + i + 1, y + h - 1, rgb(Math.min(255, r), Math.min(255, gg), Math.min(255, b), a));
        }
        if (fw > 0) {
            g.fill(x, y + 1, x + fw, y + 3, rgb(255, 255, 255, 0.22f * a));
            int sx = (int) ((t * 2.2f) % (w + 60)) - 30;
            for (int i = 0; i < 18; i++) {
                int px = sx + i;
                if (px >= 0 && px < fw) {
                    float s = 1f - Math.abs(i - 9) / 9f;
                    g.fill(x + px, y + 1, x + px + 1, y + h - 1, rgb(255, 255, 255, 0.28f * s * a));
                }
            }
        }
        // muescas de fase
        for (float p : mb.bossMarks()) {
            int px = x + (int) (w * p);
            g.fill(px - 1, y - 2, px + 1, y + h + 2, gold);
            g.fill(px, y - 4, px + 1, y - 2, gold);
        }

        switch (mb.bossTheme()) {
            case 1 -> plantsDecor(g, x, y, w, h, a, t, gold, goldDark);
            case 2 -> crowsDecor(g, x, y, w, h, a, t, gold, goldDark);
            default -> guardianDecor(g, x, y, w, h, a, t, gold, goldDark, th);
        }

        // nombre
        Font f = mc.font;
        String name = th.l + mb.bossTitle() + th.r;
        int nw = f.width(name);
        int ny = y - (big ? 17 : 15);
        g.drawString(f, name, width / 2 - nw / 2 + 1, ny + 1, rgb(th.nameShadow[0], th.nameShadow[1], th.nameShadow[2], a), false);
        g.drawString(f, name, width / 2 - nw / 2, ny, rgb(th.name[0], th.name[1], th.name[2], a), false);
        if (big) {
            g.drawString(f, name, width / 2 - nw / 2 + 1, ny, rgb(th.name[0], th.name[1], th.name[2], 0.5f * a), false);
        }
        String sub = mb.bossSubtitle();
        int sw = f.width(sub);
        g.drawString(f, sub, width / 2 - sw / 2, y + h + 7, rgb(th.sub[0], th.sub[1], th.sub[2], 0.9f * a), true);
        String pct = (int) Math.ceil(shown * 100) + "%";
        g.drawString(f, pct, x + w - f.width(pct) - 3, y + (big ? 3 : 2), rgb(255, 255, 255, 0.85f * a), true);
    }

    // ---------------------------------------------------------------- adornos por tema
    private static void guardianDecor(GuiGraphics g, int x, int y, int w, int h, float a, float t, int gold, int goldDark, Theme th) {
        diamond(g, x - 10, y + h / 2, 7, gold, goldDark, a, t, 34, 14, 54, 180, 110, 255);
        diamond(g, x + w + 10, y + h / 2, 7, gold, goldDark, a, t, 34, 14, 54, 180, 110, 255);
        for (int i = 0; i < 4; i++) {
            int len = 26 - i * 5;
            int c = rgb(th.frame[0], th.frame[1], th.frame[2], (0.9f - i * 0.18f) * a);
            g.fill(x - 20 - len, y + h / 2 - 1, x - 18, y + h / 2, c);
            g.fill(x + w + 18, y + h / 2 - 1, x + w + 20 + len, y + h / 2, c);
        }
        int c2 = rgb(th.frame[0], th.frame[1], th.frame[2], 0.55f * a);
        g.fill(x - 46, y + h / 2 - 1, x - 20, y + h / 2, c2);
        g.fill(x + w + 20, y + h / 2 - 1, x + w + 46, y + h / 2, c2);
    }

    private static void plantsDecor(GuiGraphics g, int x, int y, int w, int h, float a, float t, int gold, int goldDark) {
        // espinas en el marco superior
        for (int i = 0; i < w; i += 12) {
            int px = x + 4 + i;
            g.fill(px, y - 4, px + 1, y - 2, goldDark);
            g.fill(px - 1, y - 3, px + 2, y - 2, goldDark);
        }
        // flores con pétalos y centro dorado a los lados
        flower(g, x - 12, y + h / 2, a, t);
        flower(g, x + w + 12, y + h / 2, a, t + 20);
        // hojas laterales
        for (int side = -1; side <= 1; side += 2) {
            int bx = side < 0 ? x - 24 : x + w + 24;
            for (int i = 0; i < 5; i++) {
                int len = 22 - i * 4;
                int yy = y + h / 2 + (i % 2 == 0 ? -1 - i / 2 : 1 + i / 2) * 2;
                int c = rgb(110 + i * 10, 190 - i * 14, 70, (0.9f - i * 0.12f) * a);
                if (side < 0) {
                    g.fill(bx - len, yy, bx, yy + 1, c);
                } else {
                    g.fill(bx, yy, bx + len, yy + 1, c);
                }
            }
        }
        // enredaderas que cuelgan y se mecen
        for (int i = 0; i < 9; i++) {
            int px = x + 6 + i * (w - 12) / 8;
            int len = 5 + (int) (4 * (0.5f + 0.5f * Mth.sin(t * 0.07f + i * 1.7f)));
            int sway = (int) (1.6f * Mth.sin(t * 0.08f + i));
            for (int k = 0; k < len; k++) {
                int off = (int) (Math.sin(k * 0.9 + i + t * 0.06) * 1.2);
                g.fill(px + off + sway * k / Math.max(1, len), y + h + 2 + k, px + off + sway * k / Math.max(1, len) + 1, y + h + 3 + k,
                        rgb(70 + k * 8, 170 - k * 6, 50, (0.85f - k * 0.08f) * a));
            }
            if (i % 2 == 0) {
                g.fill(px - 1, y + h + 2 + len, px + 2, y + h + 3 + len, rgb(130, 220, 90, 0.8f * a));
            }
        }
        // brillo polen
        for (int i = 0; i < 6; i++) {
            float ph = (t * 0.015f + i * 0.17f) % 1f;
            int px = x + (int) (ph * w);
            int py = y - 6 - (int) (3 * Mth.sin(ph * 12 + i));
            g.fill(px, py, px + 1, py + 1, rgb(255, 240, 140, (0.7f - Math.abs(ph - 0.5f)) * a));
        }
    }

    private static void flower(GuiGraphics g, int cx, int cy, float a, float t) {
        float sp = 0.85f + 0.15f * Mth.sin(t * 0.1f);
        int[][] petals = {{0, -4}, {0, 4}, {-4, 0}, {4, 0}, {-3, -3}, {3, 3}, {-3, 3}, {3, -3}};
        for (int[] p : petals) {
            int px = cx + (int) (p[0] * sp), py = cy + (int) (p[1] * sp);
            g.fill(px - 1, py - 1, px + 2, py + 2, rgb(214, 58, 115, a));
            g.fill(px, py, px + 1, py + 1, rgb(255, 150, 185, a));
        }
        g.fill(cx - 2, cy - 2, cx + 3, cy + 3, rgb(60, 40, 10, a));
        g.fill(cx - 1, cy - 1, cx + 2, cy + 2, rgb(255, 214, 70, a));
    }

    private static void crowsDecor(GuiGraphics g, int x, int y, int w, int h, float a, float t, int gold, int goldDark) {
        // alas de plumas a ambos lados
        for (int side = -1; side <= 1; side += 2) {
            int bx = side < 0 ? x - 10 : x + w + 10;
            for (int i = 0; i < 9; i++) {
                int len = 44 - i * 4 + (int) (2 * Mth.sin(t * 0.09f + i));
                int yy = y + h / 2 - 8 + i * 2;
                int c = rgb(120 + i * 10, 100 + i * 8, 200 - i * 6, (0.95f - i * 0.07f) * a);
                int dark = rgb(30, 24, 64, 0.9f * a);
                for (int k = 0; k < len; k++) {
                    int px = bx + side * (6 + k);
                    int py = yy + (int) (k * 0.12f * (i - 4)) / 2;
                    g.fill(Math.min(px, px + side), py, Math.max(px, px + side) + 0, py + 1, k % 5 == 0 ? dark : c);
                }
            }
            // pluma caída
            int fx = bx + side * 60;
            g.fill(fx, y + h / 2 + 5, fx + side * 12, y + h / 2 + 6, rgb(190, 170, 255, 0.5f * a));
        }
        // ojo rojo bajo el nombre, centro superior del marco
        int ex = x + w / 2, ey = y - 3;
        float pulse = 0.65f + 0.35f * Mth.sin(t * 0.12f);
        g.fill(ex - 8, ey - 1, ex + 9, ey + 2, rgb(20, 8, 30, 0.9f * a));
        g.fill(ex - 6, ey - 2, ex + 7, ey + 3, rgb(40, 16, 54, 0.9f * a));
        g.fill(ex - 3, ey - 1, ex + 4, ey + 2, rgb((int) (255 * pulse), 30, 40, a));
        g.fill(ex - 1, ey - 1, ex + 2, ey + 2, rgb(20, 0, 0, a));
        g.fill(ex - 8, ey, ex - 6, ey + 1, gold);
        g.fill(ex + 7, ey, ex + 9, ey + 1, gold);
        // plumas cayendo
        for (int i = 0; i < 7; i++) {
            float ph = (t * 0.012f + i * 0.143f) % 1f;
            int px = x + (int) ((0.05f + 0.9f * ((i * 0.37f) % 1f)) * w) + (int) (5 * Mth.sin(ph * 9 + i));
            int py = y + h + 3 + (int) (ph * 16);
            g.fill(px, py, px + 1, py + 3, rgb(150, 130, 230, (1f - ph) * 0.8f * a));
            g.fill(px + 1, py + 1, px + 2, py + 2, rgb(60, 50, 120, (1f - ph) * 0.8f * a));
        }
    }

    private static void diamond(GuiGraphics g, int cx, int cy, int r, int gold, int dark, float a, float t, int ir, int ig, int ib, int cr, int cg, int cb) {
        for (int i = -r; i <= r; i++) {
            int span = r - Math.abs(i);
            g.fill(cx - span, cy + i, cx + span + 1, cy + i + 1, dark);
            if (span > 1) {
                g.fill(cx - span + 1, cy + i, cx + span, cy + i + 1, rgb(ir, ig, ib, a));
            }
        }
        for (int i = -r; i <= r; i++) {
            int span = r - Math.abs(i);
            g.fill(cx - span, cy + i, cx - span + 1, cy + i + 1, gold);
            g.fill(cx + span, cy + i, cx + span + 1, cy + i + 1, gold);
        }
        float pulse = 0.6f + 0.4f * (float) Math.sin(t * 0.15f);
        g.fill(cx - 1, cy - 1, cx + 2, cy + 2, rgb(cr, cg, cb, pulse * a));
    }

    private BossBarOverlay() {
    }
}
