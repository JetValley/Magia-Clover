package com.jetvalley.magiaclover.client;

import com.jetvalley.magiaclover.MagiaClover;
import com.jetvalley.magiaclover.item.GrimoireItem;
import com.jetvalley.magiaclover.magic.BookType;
import com.jetvalley.magiaclover.magic.ClientMagic;
import com.jetvalley.magiaclover.magic.PlayerMagic;
import com.jetvalley.magiaclover.magic.SpellDef;
import com.jetvalley.magiaclover.magic.SpellKind;
import com.jetvalley.magiaclover.magic.Spells;
import com.jetvalley.magiaclover.network.ModNetwork;
import com.jetvalley.magiaclover.network.UnlockPacket;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Pantalla del grimorio: árbol de habilidades con iconos, líneas animadas y marcos por tipo. */
public class GrimoireScreen extends Screen {
    private static final int CELL_X = 88;
    private static final int CELL_Y = 66;
    private static final int NODE = 30;
    private static final int PANEL_W = 440;
    private static final int PANEL_H = 262;
    private static final Map<String, ResourceLocation> ICONS = new HashMap<>();

    private float age;

    public GrimoireScreen() {
        super(Component.translatable("screen.magiaclover.grimoire"));
    }

    @Override
    protected void init() {
        age = 0;
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.0f));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private static ResourceLocation icon(String id) {
        return ICONS.computeIfAbsent(id, k -> new ResourceLocation(MagiaClover.MODID, "textures/gui/spell/" + k + ".png"));
    }

    private int centerX(SpellDef def) {
        return this.width / 2 - CELL_X * 2 + def.x * CELL_X;
    }

    private int centerY(SpellDef def) {
        return this.height / 2 + 20 + def.y * CELL_Y;
    }

    private int size(SpellDef def) {
        return def.kind == SpellKind.ULTIMATE ? NODE + 8 : NODE;
    }

    private SpellDef nodeAt(double mouseX, double mouseY, List<SpellDef> list) {
        for (SpellDef def : list) {
            int s = size(def);
            int x = centerX(def) - s / 2;
            int y = centerY(def) - s / 2;
            if (mouseX >= x && mouseX < x + s && mouseY >= y && mouseY < y + s) {
                return def;
            }
        }
        return null;
    }

    private static int rgb(int color, float mul) {
        int r = (int) Mth.clamp(((color >> 16) & 255) * mul, 0, 255);
        int g = (int) Mth.clamp(((color >> 8) & 255) * mul, 0, 255);
        int b = (int) Mth.clamp((color & 255) * mul, 0, 255);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    /** Rectángulo con las esquinas cortadas. */
    private static void frame(GuiGraphics g, int x, int y, int s, int cut, int color) {
        g.fill(x + cut, y, x + s - cut, y + s, color);
        g.fill(x, y + cut, x + s, y + s - cut, color);
    }

    private void drawPanel(GuiGraphics g, int color, float t) {
        int x = this.width / 2 - PANEL_W / 2;
        int y = this.height / 2 - PANEL_H / 2 + 12;
        // cuero exterior
        frame(g, x - 6, y - 6, 0, 0, 0);
        g.fill(x - 6, y - 6, x + PANEL_W + 6, y + PANEL_H + 6, 0xFF0E0A08);
        g.fill(x - 4, y - 4, x + PANEL_W + 4, y + PANEL_H + 4, rgb(color, 0.55f));
        g.fill(x - 3, y - 3, x + PANEL_W + 3, y + PANEL_H + 3, 0xFF1A120D);
        // interior con degradado
        g.fillGradient(x, y, x + PANEL_W, y + PANEL_H, 0xFF2A2018, 0xFF14100E);
        g.fill(x + 3, y + 3, x + PANEL_W - 3, y + 4, rgb(color, 0.5f));
        g.fill(x + 3, y + PANEL_H - 4, x + PANEL_W - 3, y + PANEL_H - 3, rgb(color, 0.5f));
        g.fill(x + 3, y + 3, x + 4, y + PANEL_H - 3, rgb(color, 0.5f));
        g.fill(x + PANEL_W - 4, y + 3, x + PANEL_W - 3, y + PANEL_H - 3, rgb(color, 0.5f));
        // esquinas
        for (int cx : new int[] {x - 2, x + PANEL_W - 6}) {
            for (int cy : new int[] {y - 2, y + PANEL_H - 6}) {
                g.fill(cx, cy, cx + 8, cy + 8, 0xFF3A2A1A);
                g.fill(cx + 2, cy + 2, cx + 6, cy + 6, rgb(color, 1.0f));
            }
        }
        // polvo mágico
        for (int i = 0; i < 38; i++) {
            float px = (i * 97 % 431) + 5;
            float py = (i * 53 % 251) + 5;
            float tw = 0.5f + 0.5f * Mth.sin(t * 0.07f + i * 1.7f);
            int a = (int) (40 + 90 * tw);
            g.fill(x + (int) px, y + (int) py, x + (int) px + 1, y + (int) py + 1, (a << 24) | (color & 0xFFFFFF));
        }
    }

    private void drawLine(GuiGraphics g, PlayerMagic magic, SpellDef parent, SpellDef def, int color, float t) {
        int x1 = centerX(parent);
        int y1 = centerY(parent);
        int x2 = centerX(def);
        int y2 = centerY(def);
        boolean open = magic.unlocked.contains(parent.id);
        boolean done = open && magic.unlocked.contains(def.id);
        int c = done ? rgb(color, 0.9f) : open ? 0xFFB8962E : 0xFF3A3532;
        // horizontal y1 hasta x2, luego vertical hasta y2
        g.fill(Math.min(x1, x2) - 1, y1 - 1, Math.max(x1, x2) + 2, y1 + 1, c);
        g.fill(x2 - 1, Math.min(y1, y2), x2 + 1, Math.max(y1, y2) + 1, c);
        if (open) {
            int len1 = Math.abs(x2 - x1);
            int len2 = Math.abs(y2 - y1);
            int total = Math.max(1, len1 + len2);
            for (int k = 0; k < 3; k++) {
                float p = ((t * 0.9f + k * total / 3f) % total);
                int px;
                int py;
                if (p < len1) {
                    px = x1 + (int) (Math.signum(x2 - x1) * p);
                    py = y1;
                } else {
                    px = x2;
                    py = y1 + (int) (Math.signum(y2 - y1) * (p - len1));
                }
                int glow = done ? 0xFFFFFFFF : 0xFFFFE08A;
                g.fill(px - 2, py - 2, px + 2, py + 2, (0x55 << 24) | (glow & 0xFFFFFF));
                g.fill(px - 1, py - 1, px + 1, py + 1, glow);
            }
        }
    }

    @Override
    public void tick() {
        age++;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        PlayerMagic magic = ClientMagic.DATA;
        float t = age + partialTick;

        if (!magic.hasBook()) {
            graphics.drawCenteredString(this.font, Component.translatable("screen.magiaclover.nobook"),
                    this.width / 2, this.height / 2, 0xFFFFFFFF);
            super.render(graphics, mouseX, mouseY, partialTick);
            return;
        }

        BookType type = magic.bookType();
        int color = 0xFF000000 | type.color;
        List<SpellDef> list = Spells.forBook(type);

        // animación de apertura: el libro se despliega
        float open = Mth.clamp(t / 9f, 0f, 1f);
        float ease = 1f - (1f - open) * (1f - open) * (1f - open);
        var pose = graphics.pose();
        pose.pushPose();
        float cx = this.width / 2f;
        float cy = this.height / 2f + 12;
        pose.translate(cx, cy, 0);
        pose.scale(0.6f + 0.4f * ease, 0.25f + 0.75f * ease, 1f);
        pose.translate(-cx, -cy, 0);

        drawPanel(graphics, color, t);

        // cabecera
        int px = this.width / 2 - PANEL_W / 2;
        int py = this.height / 2 - PANEL_H / 2 + 12;
        ItemStack stack = GrimoireItem.make(type, magic.leaves);
        pose.pushPose();
        pose.translate(px + 12, py + 8, 0);
        pose.scale(2f, 2f, 1f);
        graphics.renderItem(stack, 0, 0);
        pose.popPose();
        graphics.drawString(this.font, Component.empty().append(type.displayName()).withStyle(ChatFormatting.BOLD),
                px + 52, py + 10, color, true);
        String hojas = magic.leaves >= 4 ? "Trébol de 4 hojas" : "Trébol de 3 hojas";
        graphics.drawString(this.font, hojas, px + 52, py + 22, magic.leaves >= 4 ? 0xFFFFD34D : 0xFF7BD66B, true);

        String lv = "Nivel " + magic.level + "  ·  XP " + magic.xp + "/" + magic.xpNeeded();
        graphics.drawString(this.font, lv, px + PANEL_W - 12 - this.font.width(lv), py + 10, 0xFFE8DCC0, true);
        String pts = "Puntos: " + magic.points();
        graphics.drawString(this.font, pts, px + PANEL_W - 12 - this.font.width(pts), py + 22,
                magic.points() > 0 ? 0xFFFFE066 : 0xFFB8A888, true);
        float mr = Math.min(1f, magic.mana / Math.max(1, magic.maxMana()));
        int bx = px + 52;
        int by = py + 36;
        graphics.fill(bx - 1, by - 1, bx + 121, by + 7, 0xFF000000);
        graphics.fill(bx, by, bx + 120, by + 6, 0xFF1A2540);
        graphics.fill(bx, by, bx + (int) (120 * mr), by + 6, 0xFF3FA9F5);
        graphics.drawString(this.font, (int) magic.mana + "/" + magic.maxMana(), bx + 126, by - 1, 0xFF9AD4FF, false);
        if (magic.questStage == 1 || magic.questStage == 2) {
            String q = magic.questStage == 2 ? "☘ Misión lista: ve al altar"
                    : "☘ Misión " + magic.questA + "/" + com.jetvalley.magiaclover.magic.MagicManager.goalA(magic.bookType())
                    + " · " + magic.questB + "/" + com.jetvalley.magiaclover.magic.MagicManager.QUEST_B;
            graphics.drawString(this.font, q, px + PANEL_W - 12 - this.font.width(q), by - 1,
                    magic.questStage == 2 ? 0xFFFFD34D : 0xFFB6E36B, true);
        }

        // líneas y nodos
        for (SpellDef def : list) {
            for (String parentId : def.parents) {
                SpellDef parent = Spells.get(parentId);
                if (parent != null) {
                    drawLine(graphics, magic, parent, def, color, t);
                }
            }
        }
        SpellDef hover = open >= 1f ? nodeAt(mouseX, mouseY, list) : null;
        for (SpellDef def : list) {
            drawNode(graphics, magic, def, color, def == hover, t);
        }
        pose.popPose();

        if (hover != null) {
            graphics.renderComponentTooltip(this.font, tooltip(magic, hover), mouseX, mouseY);
        }
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private void drawNode(GuiGraphics g, PlayerMagic magic, SpellDef def, int bookColor, boolean hovered, float t) {
        int s = size(def);
        int x = centerX(def) - s / 2;
        int y = centerY(def) - s / 2;
        boolean unlocked = magic.unlocked.contains(def.id);
        boolean hiddenSecret = def.kind == SpellKind.SECRET && !unlocked;
        boolean available = Spells.unlockError(magic, def) == null;
        boolean ultLocked = def.kind == SpellKind.ULTIMATE && (magic.leaves < def.minLeaves || !magic.evolved);

        int base = switch (def.kind) {
            case NORMAL -> bookColor;
            case SECRET -> 0xFFB060FF;
            case ULTIMATE -> 0xFFFFC82E;
        };
        int cut = def.kind == SpellKind.NORMAL ? 3 : def.kind == SpellKind.SECRET ? 6 : 8;
        float pulse = 0.5f + 0.5f * Mth.sin(t * 0.18f);

        // halo
        if (unlocked || available) {
            int halo = unlocked ? (int) (50 + 30 * pulse) : (int) (30 + 60 * pulse);
            int hc = (halo << 24) | ((unlocked ? base : 0xFFD700) & 0xFFFFFF);
            frame(g, x - 4, y - 4, s + 8, cut + 3, hc);
        }
        if (def.kind == SpellKind.ULTIMATE && !ultLocked) {
            int a = (int) (40 + 60 * pulse);
            frame(g, x - 6, y - 6, s + 12, cut + 5, (a << 24) | 0xFFC82E);
        }

        int border;
        int fill;
        if (unlocked) {
            border = rgb(base, 1.0f);
            fill = rgb(base, 0.28f);
        } else if (available) {
            border = 0xFFFFD700;
            fill = 0xFF332A12;
        } else if (ultLocked) {
            border = 0xFF7A1A1A;
            fill = 0xFF1E0D0D;
        } else {
            border = def.kind == SpellKind.SECRET ? 0xFF4B2E66 : 0xFF4A423C;
            fill = 0xFF1A1613;
        }
        if (hovered) {
            border = 0xFFFFFFFF;
        }
        frame(g, x - 1, y - 1, s + 2, cut + 1, border);
        frame(g, x, y, s, cut, fill);
        // marco interior fino
        frame(g, x + 2, y + 2, s - 4, Math.max(1, cut - 1), rgb(fill, 0.75f));
        frame(g, x + 3, y + 3, s - 6, Math.max(1, cut - 2), fill);

        int is = def.kind == SpellKind.ULTIMATE ? 28 : 22;
        int ix = x + (s - is) / 2;
        int iy = y + (s - is) / 2;
        if (hiddenSecret) {
            RenderSystem.setShaderColor(0.02f, 0.0f, 0.05f, 1f);
        } else if (unlocked) {
            RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        } else if (available) {
            RenderSystem.setShaderColor(0.8f, 0.75f, 0.6f, 1f);
        } else {
            RenderSystem.setShaderColor(0.3f, 0.3f, 0.3f, 1f);
        }
        RenderSystem.enableBlend();
        g.blit(icon(def.id), ix, iy, is, is, 0, 0, 16, 16, 16, 16);
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        if (hiddenSecret) {
            g.drawCenteredString(this.font, "?", x + s / 2, y + s / 2 - 4, 0xFFB060FF);
        }
        if (unlocked) {
            g.fill(x + s - 7, y + s - 7, x + s - 1, y + s - 1, 0xFF0E0A08);
            g.fill(x + s - 6, y + s - 6, x + s - 2, y + s - 2, 0xFF6BE06B);
        }

        Component label = hiddenSecret ? Component.literal("???") : def.name();
        List<FormattedCharSequence> lines = this.font.split(label, CELL_X - 6);
        int ly = y + s + 4;
        int lc = unlocked ? 0xFFF1E8D0 : available ? 0xFFFFE08A : 0xFF8A8076;
        for (int i = 0; i < Math.min(2, lines.size()); i++) {
            int lw = this.font.width(lines.get(i));
            g.drawString(this.font, lines.get(i), centerX(def) - lw / 2, ly + i * 9, lc, true);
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
                    : def.book == com.jetvalley.magiaclover.magic.BookType.GODSPEED
                    ? "Pista: la velocidad se demuestra con cientos de golpes que nadie vio venir."
                    : def.book == com.jetvalley.magiaclover.magic.BookType.AGUA
                    ? "Pista: empapa a decenas de enemigos; el abismo respeta a quien domina la marea."
                    : def.book == com.jetvalley.magiaclover.magic.BookType.BARAJA
                    ? "Pista: la suerte sonríe a quien tira los dados una y otra vez."
                    : def.book == com.jetvalley.magiaclover.magic.BookType.REY_MALDITO
                    ? "Pista: devora los restos de un rey maldito, dedo por dedo."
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
