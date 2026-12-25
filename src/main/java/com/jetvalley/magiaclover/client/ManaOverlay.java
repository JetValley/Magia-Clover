package com.jetvalley.magiaclover.client;

import com.jetvalley.magiaclover.magic.ClientMagic;
import com.jetvalley.magiaclover.magic.PlayerMagic;
import com.jetvalley.magiaclover.magic.SpellDef;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import com.jetvalley.magiaclover.MagiaClover;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** Barra de maná y hechizo seleccionado, abajo a la izquierda. */
public final class ManaOverlay {
    public static void render(GuiGraphics graphics, int width, int height) {
        Minecraft mc = Minecraft.getInstance();
        PlayerMagic magic = ClientMagic.DATA;
        if (mc.options.hideGui || mc.player == null || !magic.hasBook()) {
            return;
        }

        int x = 10;
        int y = height - 22;
        float ratio = Math.min(1.0f, magic.mana / Math.max(1, magic.maxMana()));

        // Maná: diez gemas sobre la barra de hambre (como las barras de vida y comida)
        int baseX = width / 2 + 91;
        int rowY = height - 39 - 10;
        boolean air = mc.player.isEyeInFluid(net.minecraft.tags.FluidTags.WATER) || mc.player.getAirSupply() < mc.player.getMaxAirSupply();
        if (air) {
            rowY -= 10;
        }
        drawGems(graphics, "mana_gem", baseX, rowY, ratio);
        if (magic.leaves >= 4) {
            float charge = Math.min(1.0f, magic.ultCharge / 100.0f);
            int uy = rowY - 10;
            if (charge >= 1.0f && (mc.player.tickCount / 4) % 2 == 0) {
                uy -= 1;
            }
            drawGems(graphics, "ult_gem", baseX, uy, charge);
            if (charge >= 1.0f) {
                graphics.drawString(mc.font, "ULTIMATE [R]", baseX - 90 - mc.font.width("ULTIMATE [R]") - 4, uy, 0xFFFFE066);
            }
        }

        if (magic.book == com.jetvalley.magiaclover.magic.BookType.BARAJA.id) {
            gambitHud(graphics, mc, magic, baseX, (magic.leaves >= 4 ? rowY - 10 : rowY) - 14);
        }

        SpellDef selected = ClientMagic.selected();
        int fx = x;
        int fy = height - 52;
        int bookColor = 0xFF000000 | magic.bookType().color;
        graphics.fill(fx - 2, fy - 2, fx + 30, fy + 30, 0xFF0E0A08);
        graphics.fill(fx - 1, fy - 1, fx + 29, fy + 29, selected == null ? 0xFF4A423C : bookColor);
        graphics.fill(fx, fy, fx + 28, fy + 28, 0xFF1E1713);
        if (selected != null) {
            RenderSystem.enableBlend();
            graphics.blit(ICON_CACHE.computeIfAbsent(selected.id,
                    k -> new ResourceLocation(MagiaClover.MODID, "textures/gui/spell/" + k + ".png")),
                    fx + 2, fy + 2, 24, 24, 0, 0, 16, 16, 16, 16);
            graphics.drawString(mc.font, Component.literal("[R] ").append(selected.name()), fx + 36, fy + 6, 0xFFFFFFFF);
            int total = ClientMagic.castable().size();
            graphics.drawString(mc.font, (ClientMagic.selectedIndex + 1) + "/" + total + " · Z/X",
                    fx + 36, fy + 17, 0xFFB8A888);
        } else {
            graphics.drawCenteredString(mc.font, "?", fx + 14, fy + 10, 0xFF6A6058);
            graphics.drawString(mc.font, "Abre el grimorio (G)", fx + 36, fy + 10, 0xFFB8A888);
        }
    }

    private static void drawGems(GuiGraphics g, String name, int baseX, int y, float ratio) {
        RenderSystem.enableBlend();
        float units = ratio * 10f;
        for (int i = 0; i < 10; i++) {
            float v = units - i;
            String suf = v >= 0.75f ? "full" : v >= 0.25f ? "half" : "empty";
            ResourceLocation tex = ICON_CACHE.computeIfAbsent(name + "_" + suf,
                    k -> new ResourceLocation(MagiaClover.MODID, "textures/gui/" + k + ".png"));
            g.blit(tex, baseX - 9 - i * 8, y, 9, 9, 0, 0, 16, 16, 16, 16);
        }
    }

    private static final java.util.Map<String, ResourceLocation> ICON_CACHE = new java.util.HashMap<>();

    private ManaOverlay() {
    }

    private static final ResourceLocation GB_DICE = new ResourceLocation(MagiaClover.MODID, "textures/fx/gb_dice.png");
    private static final ResourceLocation GB_CHIP = new ResourceLocation(MagiaClover.MODID, "textures/fx/gb_chip.png");
    private static int lastSeq = -1;
    private static int popStart;

    /** Baraja del Bufón: último dado de la Tirada, fichas y racha de buenas tiradas. */
    private static void gambitHud(GuiGraphics g, Minecraft mc, com.jetvalley.magiaclover.magic.PlayerMagic m, int baseX, int y) {
        if (m.dieSeq != lastSeq) {
            lastSeq = m.dieSeq;
            popStart = mc.player.tickCount;
        }
        int age = mc.player.tickCount - popStart;
        RenderSystem.enableBlend();
        g.blit(GB_CHIP, baseX, y + 1, 10, 10, 0, 0, 64, 64, 64, 64);
        g.drawString(mc.font, "x" + m.chips, baseX + 13, y + 2, 0xFFFFE066);
        int px = baseX + 13 + mc.font.width("x" + m.chips) + 8;
        for (int i = 0; i < 5; i++) {
            boolean on = i < m.streak;
            int c = on ? (m.streak >= 4 && (mc.player.tickCount / 3) % 2 == 0 ? 0xFFFFFFFF : 0xFFFFC83A) : 0xFF3A2E26;
            g.drawString(mc.font, "\u25C6", px + i * 7, y + 2, c);
        }
        if (m.lastDie >= 1 && m.lastDie <= 6) {
            int pop = age < 8 ? (8 - age) : 0;
            int sz = 16 + pop;
            int face = m.lastDie - 1;
            int dx = baseX + 81 - sz;
            int dy = y - 3 - pop / 2;
            if (m.lastDie == 6 && age < 40 && (age / 3) % 2 == 0) {
                g.fill(dx - 2, dy - 2, dx + sz + 2, dy + sz + 2, 0x66FFC83A);
            }
            g.blit(GB_DICE, dx, dy, sz, sz, (face % 3) * 64, (face / 3) * 64, 64, 64, 192, 128);
        }
    }
}
