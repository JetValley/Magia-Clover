package com.jetvalley.magiaclover.client;

import com.jetvalley.magiaclover.magic.BookType;
import com.jetvalley.magiaclover.magic.ClientMagic;
import com.jetvalley.magiaclover.magic.PlayerMagic;
import com.jetvalley.magiaclover.magic.SpellDef;
import com.jetvalley.magiaclover.magic.SpellKind;
import com.jetvalley.magiaclover.magic.Spells;
import com.jetvalley.magiaclover.network.ModNetwork;
import com.jetvalley.magiaclover.network.UnlockPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.List;

/** Pantalla del grimorio con el árbol de habilidades. */
public class GrimoireScreen extends Screen {
    private static final int CELL_X = 92;
    private static final int CELL_Y = 68;
    private static final int NODE = 28;

    public GrimoireScreen() {
        super(Component.translatable("screen.magiaclover.grimoire"));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private int centerX(SpellDef def) {
        return this.width / 2 - CELL_X * 2 + def.x * CELL_X;
    }

    private int centerY(SpellDef def) {
        return this.height / 2 + 12 + def.y * CELL_Y;
    }

    private SpellDef nodeAt(double mouseX, double mouseY, List<SpellDef> list) {
        for (SpellDef def : list) {
            int x = centerX(def) - NODE / 2;
            int y = centerY(def) - NODE / 2;
            if (mouseX >= x && mouseX < x + NODE && mouseY >= y && mouseY < y + NODE) {
                return def;
            }
        }
        return null;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        PlayerMagic magic = ClientMagic.DATA;

        if (!magic.hasBook()) {
            graphics.drawCenteredString(this.font, Component.translatable("screen.magiaclover.nobook"),
                    this.width / 2, this.height / 2, 0xFFFFFFFF);
            super.render(graphics, mouseX, mouseY, partialTick);
            return;
        }

        BookType type = magic.bookType();
        int color = 0xFF000000 | type.color;
        List<SpellDef> list = Spells.forBook(type);

        graphics.drawCenteredString(this.font,
                Component.empty().append(type.displayName()).append(" · " + magic.leaves + " hojas"),
                this.width / 2, 10, color);
        graphics.drawCenteredString(this.font,
                Component.literal("Nivel " + magic.level + "   XP " + magic.xp + "/" + magic.xpNeeded()
                        + "   Puntos: " + magic.points()),
                this.width / 2, 24, 0xFFFFFFFF);
        graphics.drawCenteredString(this.font,
                Component.literal("Maná " + (int) magic.mana + "/" + magic.maxMana()),
                this.width / 2, 36, 0xFF9AD4FF);

        for (SpellDef def : list) {
            for (String parentId : def.parents) {
                SpellDef parent = Spells.get(parentId);
                if (parent == null) {
                    continue;
                }
                int lineColor = magic.unlocked.contains(parentId) ? color : 0xFF555555;
                int x1 = centerX(parent);
                int y1 = centerY(parent);
                int x2 = centerX(def);
                int y2 = centerY(def);
                graphics.hLine(Math.min(x1, x2), Math.max(x1, x2), y1, lineColor);
                graphics.vLine(x2, Math.min(y1, y2), Math.max(y1, y2), lineColor);
            }
        }

        SpellDef hover = nodeAt(mouseX, mouseY, list);
        for (SpellDef def : list) {
            drawNode(graphics, magic, def, color, def == hover);
        }

        if (hover != null) {
            graphics.renderComponentTooltip(this.font, tooltip(magic, hover), mouseX, mouseY);
        }
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private void drawNode(GuiGraphics graphics, PlayerMagic magic, SpellDef def, int bookColor, boolean hovered) {
        int x = centerX(def) - NODE / 2;
        int y = centerY(def) - NODE / 2;
        boolean unlocked = magic.unlocked.contains(def.id);
        boolean hiddenSecret = def.kind == SpellKind.SECRET && !unlocked;
        boolean available = Spells.unlockError(magic, def) == null;

        int border;
        int fill;
        if (unlocked) {
            border = 0xFFFFFFFF;
            fill = bookColor;
        } else if (available) {
            border = 0xFFFFD700;
            fill = 0xFF3A3A3A;
        } else if (def.kind == SpellKind.ULTIMATE && magic.leaves < def.minLeaves) {
            border = 0xFF8B1A1A;
            fill = 0xFF241010;
        } else {
            border = 0xFF555555;
            fill = hiddenSecret ? 0xFF141414 : 0xFF2A2A2A;
        }
        if (hovered) {
            border = 0xFFFFFFFF;
        }

        graphics.fill(x - 1, y - 1, x + NODE + 1, y + NODE + 1, border);
        graphics.fill(x, y, x + NODE, y + NODE, fill);

        String letter = hiddenSecret ? "?" : def.name().getString().substring(0, 1).toUpperCase();
        graphics.drawCenteredString(this.font, letter, x + NODE / 2, y + NODE / 2 - 4, 0xFFFFFFFF);

        Component label = hiddenSecret ? Component.literal("???") : def.name();
        List<FormattedCharSequence> lines = this.font.split(label, CELL_X - 8);
        int ly = y + NODE + 3;
        for (int i = 0; i < Math.min(2, lines.size()); i++) {
            int lw = this.font.width(lines.get(i));
            graphics.drawString(this.font, lines.get(i), centerX(def) - lw / 2, ly + i * 10, 0xFFCCCCCC, false);
        }
    }

    private List<Component> tooltip(PlayerMagic magic, SpellDef def) {
        List<Component> lines = new ArrayList<>();
        boolean unlocked = magic.unlocked.contains(def.id);
        if (def.kind == SpellKind.SECRET && !unlocked) {
            lines.add(Component.literal("???").withStyle(ChatFormatting.DARK_GRAY));
            lines.add(Component.literal("Un hechizo secreto. Descubre cómo desbloquearlo.")
                    .withStyle(ChatFormatting.GRAY));
            String hint = def.book == com.jetvalley.magiaclover.magic.BookType.PLANTAS
                    ? "Pista: la magia de la naturaleza florece cuando cuidas a los demás."
                    : "Pista: la peste cobra muchas vidas antes de que aparezca el doctor.";
            lines.add(Component.literal(hint).withStyle(ChatFormatting.DARK_PURPLE));
            return lines;
        }
        lines.add(def.name().copy().withStyle(ChatFormatting.BOLD));
        String kind = switch (def.kind) {
            case NORMAL -> "Hechizo";
            case SECRET -> "Hechizo secreto";
            case ULTIMATE -> "Ultimate (4 hojas)";
        };
        lines.add(Component.literal(kind).withStyle(ChatFormatting.GOLD));
        if (def.kind == SpellKind.ULTIMATE) {
            lines.add(Component.literal("Se carga con daño, curación y derrotas. Carga: " + (int) magic.ultCharge + " %")
                    .withStyle(ChatFormatting.YELLOW));
        } else {
            lines.add(Component.literal("Maná: " + def.cost + "   Recarga: " + (def.cooldown / 20.0) + " s")
                    .withStyle(ChatFormatting.AQUA));
        }
        lines.add(def.description().copy().withStyle(ChatFormatting.GRAY));
        if (!def.implemented()) {
            lines.add(Component.literal("Aún en desarrollo").withStyle(ChatFormatting.DARK_RED));
        }
        if (unlocked) {
            lines.add(Component.literal("Desbloqueado").withStyle(ChatFormatting.GREEN));
        } else {
            String error = Spells.unlockError(magic, def);
            if (error == null) {
                lines.add(Component.literal("Clic para desbloquear (" + def.pointCost + " pts)")
                        .withStyle(ChatFormatting.YELLOW));
            } else {
                lines.add(Component.literal(error).withStyle(ChatFormatting.RED));
            }
        }
        return lines;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && ClientMagic.DATA.hasBook()) {
            SpellDef def = nodeAt(mouseX, mouseY, Spells.forBook(ClientMagic.DATA.bookType()));
            if (def != null && Spells.unlockError(ClientMagic.DATA, def) == null) {
                ModNetwork.CHANNEL.sendToServer(new UnlockPacket(def.id));
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
