package com.jetvalley.magiaclover.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

import java.util.Random;

/** Título épico al lanzar una ultimate: texto grande y decorado al centro de la pantalla, con efectos propios de cada una. */
public final class UltimateTitle {
    private static String id;
    private static int age = 999;
    private static final int LIFE = 90;
    private static final Random R = new Random();

    public static void show(String spellId) {
        id = spellId;
        age = 0;
    }

    public static void tick() {
        if (age < LIFE) {
            age++;
        }
    }

    private static int argb(int a, int r, int g, int b) {
        return (Mth.clamp(a, 0, 255) << 24) | (r << 16) | (g << 8) | b;
    }

    public static void render(GuiGraphics gfx, float partial, int w, int h) {
        if (id == null || age >= LIFE) {
            return;
        }
        float t = age + partial;
        boolean sun = id.equals("girasol");
        boolean gs = id.equals("torbellino_godspeed");
        boolean rey = id.equals("rey_ultimate");
        boolean bar = id.equals("casa_gana");
        boolean tide = id.equals("marea_dragon");
        boolean wat = id.equals("dragon_tormenta") || tide;
        String text = tide ? "HIDRA DEL DILUVIO PRIMORDIAL" : wat ? "DRAG\u00D3N DE TORMENTA MARINA" : bar ? "LA CASA SIEMPRE GANA" : rey ? "SANTUARIO MALEVOLENTE" : gs ? "TORBELLINO GODSPEED" : sun ? "GIRASOL" : "NOCHE DE MIL ALAS";
        String sub = tide ? "\u2248  Siete cabezas, un solo oc\u00E9ano  \u2248" : wat ? "\u2248  La marea obedece a quien no teme al abismo  \u2248" : bar ? "\u2660  \u2665  Todo el que apuesta contra la Casa pierde  \u2666  \u2663" : rey ? "\u2620  Dominio del Rey de las Maldiciones  \u2620" : gs ? "\u26A1  M\u00E1s all\u00E1 de la luz  \u26A1" : sun ? "\u273F  Floración Solar  \u273F" : "\u2726  Constelación del Cuervo Alfa  \u2726";
        float in = Mth.clamp(t / 8f, 0, 1);
        float out = Mth.clamp((LIFE - t) / 18f, 0, 1);
        float a = in * out;
        float pop = 1f + 0.35f * (1 - in) + 0.03f * (float) Math.sin(t * 0.3f);
        var font = Minecraft.getInstance().font;
        int cy = h / 3;
        float scale = (tide ? 2.3f : wat ? 2.7f : rey ? 2.9f : 4.2f) * pop;
        // resplandor
        int glow = wat ? argb((int) (80 * a), 20, 110, 255) : bar ? argb((int) (80 * a), 230, 40, 70) : rey ? argb((int) (80 * a), 200, 20, 30) : gs ? argb((int) (70 * a), 0, 140, 255) : sun ? argb((int) (60 * a), 255, 200, 40) : argb((int) (70 * a), 150, 60, 255);
        int bw = (int) (font.width(text) * scale / 2) + 60;
        gfx.fill(w / 2 - bw, cy - 34, w / 2 + bw, cy + 34, glow);
        gfx.fill(w / 2 - bw, cy - 2, w / 2 + bw, cy + 2, (gs || wat) ? argb((int) (220 * a), 120, 225, 255) : bar ? argb((int) (220 * a), 255, 210, 90) : sun ? argb((int) (200 * a), 255, 230, 120) : argb((int) (200 * a), 190, 130, 255));
        // letras con onda de color
        gfx.pose().pushPose();
        gfx.pose().translate(w / 2f, cy, 0);
        gfx.pose().scale(scale, scale, 1);
        float x = -font.width(text) / 2f;
        for (int i = 0; i < text.length(); i++) {
            String ch = String.valueOf(text.charAt(i));
            float wave = (float) Math.sin(t * 0.25f - i * 0.6f);
            int col;
            if (wat) {
                col = argb((int) (255 * a), 60 + (int) (70 * wave), 170 + (int) (60 * wave), 255);
            } else if (gs) {
                col = argb((int) (255 * a), 80 + (int) (60 * wave), 200 + (int) (50 * wave), 255);
            } else if (bar) {
                col = (i % 2 == 0) ? argb((int) (255 * a), 255, 205 + (int) (45 * wave), 70 + (int) (40 * wave))
                        : argb((int) (255 * a), 235 + (int) (20 * wave), 50, 70);
            } else if (sun) {
                col = argb((int) (255 * a), 255, 200 + (int) (50 * wave), 40 + (int) (40 * wave));
            } else {
                col = argb((int) (255 * a), 170 + (int) (60 * wave), 90 + (int) (40 * wave), 255);
            }
            float dy = -4f + (float) Math.sin(t * 0.2f + i) * 0.5f;
            if (a > 0.05f) {
                gfx.drawString(font, ch, (int) x + 1, (int) dy + 1, argb((int) (200 * a), 20, 10, 30), false);
                gfx.drawString(font, ch, (int) x, (int) dy, col, false);
            }
            x += font.width(ch);
        }
        gfx.pose().popPose();
        gfx.pose().pushPose();
        gfx.pose().translate(w / 2f, cy + 24, 0);
        gfx.pose().scale(1.6f, 1.6f, 1);
        gfx.drawCenteredString(font, sub, 0, 0, (gs || wat) ? argb((int) (255 * a), 170, 235, 255) : sun ? argb((int) (255 * a), 255, 240, 170) : argb((int) (255 * a), 220, 190, 255));
        gfx.pose().popPose();
        // decoración: girasoles alrededor del texto / plumas, y pétalos o plumas que caen
        int n = 26;
        for (int i = 0; i < n; i++) {
            R.setSeed(i * 7919L);
            float px = w * (0.15f + 0.7f * R.nextFloat());
            float speed = 0.8f + 1.8f * R.nextFloat();
            float py = ((t * speed + R.nextFloat() * h * 1.2f) % (h * 0.7f)) + h * 0.1f;
            float sway = (float) Math.sin(t * 0.1f + i) * 14f;
            int sz = 3 + R.nextInt(4);
            int c = gs ? argb((int) (220 * a), 40 + R.nextInt(60), 170 + R.nextInt(80), 255)
                    : sun ? argb((int) (210 * a), 255, 150 + R.nextInt(60), 190 + R.nextInt(50))
                    : argb((int) (210 * a), 60 + R.nextInt(60), 20, 110 + R.nextInt(100));
            int X = (int) (px + sway);
            int Y = (int) py;
            if (gs) {
                // rayitas diagonales que cruzan la pantalla
                gfx.fill(X, Y, X + 1, Y + sz * 3, c);
                gfx.fill(X + 1, Y + sz, X + 2, Y + sz * 3, c);
            } else if (sun) {
                gfx.fill(X, Y, X + sz, Y + sz - 1, c);
                gfx.fill(X + 1, Y - 1, X + sz - 1, Y, c);
            } else {
                gfx.fill(X, Y, X + 2, Y + sz * 2, c);
                gfx.fill(X + 1, Y + 1, X + 4, Y + sz * 2 - 1, c);
            }
        }
        float orb = (float) Math.sin(t * 0.1f) * 3;
        if (gs) {
            for (int k = -1; k <= 1; k += 2) {
                gfx.pose().pushPose();
                gfx.pose().translate(w / 2f + k * (bw - 10), cy - 8 + orb, 0);
                gfx.pose().scale(4f, 4f, 1);
                gfx.drawCenteredString(font, "\u26A1", 0, 0, argb((int) (255 * a), 120, 225, 255));
                gfx.pose().popPose();
            }
        } else if (sun) {
            String flower = "\u273F";
            for (int k = 0; k < 5; k++) {
                gfx.pose().pushPose();
                gfx.pose().translate(w / 2f + (k - 2) * 70f, cy - 52 + Math.abs(k - 2) * 8 + orb, 0);
                gfx.pose().scale(3f, 3f, 1);
                gfx.drawCenteredString(font, flower, 0, 0, argb((int) (255 * a), 255, k == 2 ? 220 : 190, 40));
                gfx.pose().popPose();
            }
            gfx.pose().pushPose();
            gfx.pose().translate(w / 2f, cy - 78 + orb, 0);
            gfx.pose().scale(6f, 6f, 1);
            gfx.drawCenteredString(font, "\u2740", 0, 0, argb((int) (255 * a), 255, 215, 30));
            gfx.pose().popPose();
        } else {
            for (int k = -1; k <= 1; k += 2) {
                gfx.pose().pushPose();
                gfx.pose().translate(w / 2f + k * (bw - 10), cy - 8 + orb, 0);
                gfx.pose().scale(4f, 4f, 1);
                gfx.drawCenteredString(font, "\u2726", 0, 0, argb((int) (255 * a), 190, 120, 255));
                gfx.pose().popPose();
            }
        }
    }

    private UltimateTitle() {
    }
}
