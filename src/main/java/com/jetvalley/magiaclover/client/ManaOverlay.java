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
}
