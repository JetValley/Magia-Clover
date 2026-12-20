package com.jetvalley.magiaclover.client;

import com.jetvalley.magiaclover.magic.ClientMagic;
import com.jetvalley.magiaclover.magic.PlayerMagic;
import com.jetvalley.magiaclover.magic.SpellDef;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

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
        Component label = selected == null
                ? Component.literal("Sin hechizo listo (G)")
                : Component.literal("[R] ").append(selected.name());
        graphics.drawString(mc.font, label, x, y - 24, 0xFFFFFFFF);
    }

    private ManaOverlay() {
    }
}
