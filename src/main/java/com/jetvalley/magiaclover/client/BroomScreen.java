package com.jetvalley.magiaclover.client;

import com.jetvalley.magiaclover.magic.BroomCosmetics;
import com.jetvalley.magiaclover.magic.ClientMagic;
import com.jetvalley.magiaclover.magic.MagicManager;
import com.jetvalley.magiaclover.magic.PlayerMagic;
import com.jetvalley.magiaclover.network.BroomActionPacket;
import com.jetvalley.magiaclover.network.ModNetwork;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Menú de la escoba: mejoras (puntos de vuelo) y guardarropa de estilos y estelas (que solo se compran en la tienda de la Escobera).
 */
public class BroomScreen extends Screen {
    private static final String[] DESC = {
            "+25 % de velocidad de crucero.",
            "+50 % de aguante de vuelo.",
            "Ascenso con Espacio más rápido.",
            "Bajas con caída lenta más larga y más suave.",
            "Un amigo puede sentarse detrás de ti."};
    private static final String[] TABS = {"Mejoras", "Escobas", "Estelas"};

    /** Pestaña que se recuerda al volver a abrir el menú. */
    private static int tab;

    public BroomScreen() {
        super(Component.literal("Escoba"));
    }

    private int left() {
        return Math.max(20, this.width / 2 - 200);
    }

    private int top() {
        return this.height / 2 - 70;
    }

    @Override
    protected void init() {
        PlayerMagic m = ClientMagic.DATA;
        int x = left();
        int y = top();
        for (int i = 0; i < TABS.length; i++) {
            final int idx = i;
            Button b = Button.builder(Component.literal(TABS[i]), btn -> {
                tab = idx;
                rebuildWidgets();
            }).bounds(this.width / 2 - 105 + i * 72, y - 20, 66, 16).build();
            b.active = tab != i;
            addRenderableWidget(b);
        }
        if (tab == 0) {
            for (int i = 0; i < MagicManager.BROOM_NAMES.length; i++) {
                final int idx = i;
                boolean owned = (m.broomUpg & (1 << i)) != 0;
                Button b = Button.builder(Component.literal(owned ? "Obtenida" : "Comprar (" + MagicManager.BROOM_COSTS[i] + ")"),
                                btn -> {
                                    ModNetwork.CHANNEL.sendToServer(new BroomActionPacket(2 + idx));
                                    this.minecraft.setScreen(null);
                                })
                        .bounds(x + 300, y + i * 26, 90, 20).build();
                b.active = !owned && m.flightPoints >= MagicManager.BROOM_COSTS[i];
                addRenderableWidget(b);
            }
            return;
        }
        final int kind = tab == 1 ? BroomCosmetics.STYLE : BroomCosmetics.TRAIL;
        BroomCosmetics.Entry[] list = BroomCosmetics.list(kind);
        int sel = BroomCosmetics.selected(m, kind);
        for (int i = 0; i < list.length; i++) {
            final int id = i;
            boolean owned = BroomCosmetics.owns(m, kind, i);
            String label = !owned ? "Bloqueada" : sel == i ? "Equipada" : "Equipar";
            Button b = Button.builder(Component.literal(label), btn -> {
                ModNetwork.CHANNEL.sendToServer(new BroomActionPacket((kind == BroomCosmetics.STYLE ? 100 : 200) + id));
                if (kind == BroomCosmetics.STYLE) {
                    ClientMagic.DATA.broomStyle = id;
                } else {
                    ClientMagic.DATA.broomTrail = id;
                }
                rebuildWidgets();
            }).bounds(x + 300, y + i * 24 - 2, 90, 18).build();
            b.active = owned && sel != i;
            addRenderableWidget(b);
        }
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g);
        PlayerMagic m = ClientMagic.DATA;
        int x = left();
        int y = top();
        g.drawCenteredString(this.font, Component.literal("Escoba voladora").withStyle(ChatFormatting.BOLD), this.width / 2, y - 42, 0xFFE8DCC0);
        if (tab == 0) {
            g.drawCenteredString(this.font, "Puntos de vuelo: " + m.flightPoints + "   ·   próximo punto: "
                    + (int) m.flightDist + "/" + (int) MagicManager.FLIGHT_DIST_PER_POINT + " bloques", this.width / 2, y - 30 + 0, 0xFFB6E36B);
            for (int i = 0; i < MagicManager.BROOM_NAMES.length; i++) {
                boolean owned = (m.broomUpg & (1 << i)) != 0;
                g.drawString(this.font, MagicManager.BROOM_NAMES[i], x, y + i * 26 + 1, owned ? 0xFFFFD34D : 0xFFFFFFFF, true);
                g.drawString(this.font, DESC[i], x, y + i * 26 + 11, 0xFFB8A888, false);
            }
            g.drawCenteredString(this.font, "V montar/bajar · B cambiar pose · Espacio sube · Ctrl acelera · Shift baja", this.width / 2, y + 5 * 26 + 6, 0xFFB8A888);
        } else {
            int kind = tab == 1 ? BroomCosmetics.STYLE : BroomCosmetics.TRAIL;
            BroomCosmetics.Entry[] list = BroomCosmetics.list(kind);
            int sel = BroomCosmetics.selected(m, kind);
            for (int i = 0; i < list.length; i++) {
                boolean owned = BroomCosmetics.owns(m, kind, i);
                int c = 0xFF000000 | list[i].color();
                int ry = y + i * 24;
                g.fill(x - 14, ry + 1, x - 4, ry + 11, 0xFF000000);
                g.fill(x - 13, ry + 2, x - 5, ry + 10, owned ? c : 0xFF3A3A3A);
                g.drawString(this.font, (owned ? "" : "? ") + list[i].name() + (sel == i ? "  ✔" : ""), x, ry, owned ? 0xFFFFFFFF : 0xFF8A8A8A, true);
                g.drawString(this.font, list[i].desc(), x, ry + 10, owned ? 0xFFB8A888 : 0xFF6A6A6A, false);
            }
            g.drawCenteredString(this.font, "Se compran con páginas antiguas en el taller de la Escobera (Aldea Arcana).", this.width / 2, y + list.length * 24 + 6, 0xFFC8A8E8);
            if (kind == BroomCosmetics.STYLE) {
                g.drawCenteredString(this.font, "Con el grimorio de Cuervos vuelas como cuervo: ahí solo se aplican las estelas.", this.width / 2, y + list.length * 24 + 18, 0xFF8A7AA8);
            }
        }
        super.render(g, mx, my, pt);
    }
}
