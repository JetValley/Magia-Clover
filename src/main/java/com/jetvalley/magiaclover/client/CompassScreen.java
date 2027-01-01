package com.jetvalley.magiaclover.client;

import com.jetvalley.magiaclover.network.CompassPacket;
import com.jetvalley.magiaclover.network.ModNetwork;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Menú de la Brújula de Ruinas: elige qué ruina de mazmorra buscar. */
public class CompassScreen extends Screen {
    private static final String[] NAMES = {"Cualquier ruina", "Jardín Corrupto (Plantas)", "Catedral de la Noche Larga (Cuervos)",
            "Circuito Relámpago (Godspeed)", "Shinjuku (Rey Maldito)", "Casino Carmesí (Baraja del Bufón)", "Templo Sumergido (Agua)"};
    private static final int[] COLORS = {0xFFFFFFFF, 0xFF7BE36B, 0xFFB06BE3, 0xFF6BCBE3, 0xFFE36BC8, 0xFFE36B6B, 0xFF5BA8FF};
    private final int current;

    public CompassScreen(int current) {
        super(Component.literal("Brújula de Ruinas"));
        this.current = current;
    }

    @Override
    protected void init() {
        int x = this.width / 2 - 110;
        int y = this.height / 2 - 62;
        for (int i = 0; i < NAMES.length; i++) {
            final int theme = i - 1;
            Component label = Component.literal((theme == current ? "✔ " : "") + NAMES[i]);
            Button b = Button.builder(label, btn -> {
                ModNetwork.CHANNEL.sendToServer(new CompassPacket(theme));
                this.minecraft.setScreen(null);
            }).bounds(x, y + i * 24, 220, 20).build();
            addRenderableWidget(b);
        }
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g);
        int y = this.height / 2 - 62;
        g.drawCenteredString(this.font, Component.literal("Brújula de Ruinas").withStyle(ChatFormatting.BOLD), this.width / 2, y - 30, 0xFFE8DCC0);
        g.drawCenteredString(this.font, "¿Qué ruina quieres buscar?", this.width / 2, y - 16, 0xFFB8A888);
        super.render(g, mx, my, pt);
        for (int i = 0; i < NAMES.length; i++) {
            g.fill(this.width / 2 - 114, y + i * 24 + 2, this.width / 2 - 111, y + i * 24 + 18, COLORS[i]);
        }
        g.drawCenteredString(this.font, "Shift + clic derecho: buscar la última elegida", this.width / 2, y + NAMES.length * 24 + 6, 0xFF8A7F6A);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
