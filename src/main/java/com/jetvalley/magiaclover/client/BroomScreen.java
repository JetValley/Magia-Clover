package com.jetvalley.magiaclover.client;

import com.jetvalley.magiaclover.magic.ClientMagic;
import com.jetvalley.magiaclover.magic.MagicManager;
import com.jetvalley.magiaclover.magic.PlayerMagic;
import com.jetvalley.magiaclover.network.BroomActionPacket;
import com.jetvalley.magiaclover.network.ModNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Mejoras de la escoba, compradas con puntos de vuelo (se ganan volando). */
public class BroomScreen extends Screen {
    private static final String[] DESC = {
            "+25 % de velocidad de crucero.",
            "+50 % de aguante de vuelo.",
            "Ascenso con Espacio más rápido.",
            "Bajas con caída lenta más larga y más suave.",
            "Un amigo puede sentarse detrás de ti."};

    public BroomScreen() {
        super(Component.literal("Escoba"));
    }

    @Override
    protected void init() {
        PlayerMagic m = ClientMagic.DATA;
        int x = this.width / 2 - 150;
        int y = this.height / 2 - 62;
        for (int i = 0; i < MagicManager.BROOM_NAMES.length; i++) {
            final int idx = i;
            boolean owned = (m.broomUpg & (1 << i)) != 0;
            Button b = Button.builder(Component.literal(owned ? "Obtenida" : "Comprar (" + MagicManager.BROOM_COSTS[i] + ")"),
                            btn -> {
                                ModNetwork.CHANNEL.sendToServer(new BroomActionPacket(2 + idx));
                                this.minecraft.setScreen(null);
                            })
                    .bounds(x + 210, y + i * 26, 90, 20).build();
            b.active = !owned && m.flightPoints >= MagicManager.BROOM_COSTS[i];
            addRenderableWidget(b);
        }
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g);
        PlayerMagic m = ClientMagic.DATA;
        int x = this.width / 2 - 150;
        int y = this.height / 2 - 62;
        g.drawCenteredString(this.font, Component.literal("Escoba voladora").withStyle(net.minecraft.ChatFormatting.BOLD), this.width / 2, y - 42, 0xFFE8DCC0);
        g.drawCenteredString(this.font, "Puntos de vuelo: " + m.flightPoints + "   ·   próximo punto: "
                + (int) m.flightDist + "/" + (int) MagicManager.FLIGHT_DIST_PER_POINT + " bloques", this.width / 2, y - 26, 0xFFB6E36B);
        g.drawCenteredString(this.font, "V montar/bajar · B cambiar pose · Espacio sube · Ctrl acelera · Shift baja", this.width / 2, y - 12, 0xFFB8A888);
        for (int i = 0; i < MagicManager.BROOM_NAMES.length; i++) {
            boolean owned = (m.broomUpg & (1 << i)) != 0;
            g.drawString(this.font, MagicManager.BROOM_NAMES[i], x, y + i * 26 + 1, owned ? 0xFFFFD34D : 0xFFFFFFFF, true);
            g.drawString(this.font, DESC[i], x, y + i * 26 + 11, 0xFFB8A888, false);
        }
        super.render(g, mx, my, pt);
    }
}
