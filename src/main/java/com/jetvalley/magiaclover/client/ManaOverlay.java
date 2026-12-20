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
        int barWidth = 110;
        float ratio = Math.min(1.0f, magic.mana / Math.max(1, magic.maxMana()));

        graphics.fill(x - 1, y - 1, x + barWidth + 1, y + 7, 0xFF000000);
        graphics.fill(x, y, x + barWidth, y + 6, 0xFF1A2540);
        graphics.fill(x, y, x + (int) (barWidth * ratio), y + 6, 0xFF3FA9F5);
        graphics.drawString(mc.font, "Maná " + (int) magic.mana + "/" + magic.maxMana(), x, y - 11, 0xFF9AD4FF);

        if (magic.leaves >= 4) {
            int uy = y + 10;
            float charge = Math.min(1.0f, magic.ultCharge / 100.0f);
            boolean full = charge >= 1.0f;
            int pulse = full ? (((mc.player.tickCount / 5) % 2 == 0) ? 0xFFFFE066 : 0xFFFFA500) : 0xFFE0A020;
            graphics.fill(x - 1, uy - 1, x + barWidth + 1, uy + 5, 0xFF000000);
            graphics.fill(x, uy, x + barWidth, uy + 4, 0xFF332200);
            graphics.fill(x, uy, x + (int) (barWidth * charge), uy + 4, pulse);
            graphics.drawString(mc.font, full ? "ULTIMATE LISTO" : "Ultimate " + (int) magic.ultCharge + "%",
                    x + barWidth + 6, uy - 2, full ? 0xFFFFE066 : 0xFFD9A441);
        }

        SpellDef selected = ClientMagic.selected();
        int fx = x;
        int fy = y - 46;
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

    private static final java.util.Map<String, ResourceLocation> ICON_CACHE = new java.util.HashMap<>();

    private ManaOverlay() {
    }
}
