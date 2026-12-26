package com.jetvalley.magiaclover.client;

import com.jetvalley.magiaclover.MagiaClover;
import com.jetvalley.magiaclover.casino.Blackjack;
import com.jetvalley.magiaclover.casino.Roulette;
import com.jetvalley.magiaclover.entity.CroupierEntity;
import com.jetvalley.magiaclover.network.CasinoActionPacket;
import com.jetvalley.magiaclover.network.CasinoStatePacket;
import com.jetvalley.magiaclover.network.ModNetwork;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;

import java.util.ArrayList;
import java.util.List;

/**
 * Mesa del casino en primera persona al estilo de un juego de mesa: el crupier se asoma sobre el tapete y hay tres juegos
 * (blackjack, ruleta y tragamonedas). Todo el estado vive en el servidor; aquí solo se dibuja y se mandan las acciones.
 */
public class CasinoScreen extends Screen {
    private static final ResourceLocation CARDS = tex("cards"), FELT = tex("felt_bj"), WHEEL = tex("wheel"), SLOT_SYM = tex("slot_symbols"),
            SLOT_FRAME = tex("slot_frame"), BACK = tex("backdrop");
    private static final int[] CHIPV = {5, 25, 100, 500, 1000};
    private static final int[] WHEEL_ORDER = {0, 32, 15, 19, 4, 21, 2, 25, 17, 34, 6, 27, 13, 36, 11, 30, 8, 23, 10, 5, 24, 16, 33, 1, 20, 14, 31, 9, 22, 18, 29, 7, 28, 12, 35, 3, 26};
    private static final int DW = 320, DH = 180;

    private static ResourceLocation tex(String n) {
        return new ResourceLocation(MagiaClover.MODID, "textures/gui/casino/" + n + ".png");
    }

    private static final class Btn {
        final int x, y, w, h;
        final String label;
        final Runnable run;
        boolean enabled = true;
        int color = 0xFF8E1020;

        Btn(int x, int y, int w, int h, String label, Runnable run) {
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
            this.label = label;
            this.run = run;
        }

        boolean hit(double mx, double my) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }
    }

    // estado del servidor
    private int game, dealerId, phase, chips, goal, zone, bet, minBet, maxBet, flags, delta, result;
    private int[] a = new int[0], b = new int[0];
    private String msg = "";
    private long stateAt = System.currentTimeMillis();
    // animaciones
    private int[] seenPlayer = new int[0], seenDealer = new int[0];
    private final long[] playerAppear = new long[8], dealerAppear = new long[8];
    private long flipAt;
    private boolean dealerHidden = true;
    private long resultAt;
    // entrada
    private int pending;
    private int selChip = 1;
    private final List<int[]> rbets = new ArrayList<>();
    private int slotBetSel = 10;
    // ruleta/slots animación
    private long spinStart;
    private int spinTotal;
    private float wheelStart;
    private final List<Btn> btns = new ArrayList<>();
    private double sc = 1, ox, oy;
    private double mxD, myD;
    private boolean sentClose;

    public CasinoScreen(CasinoStatePacket p) {
        super(Component.literal("Casino"));
        apply(p);
        resultAt = 0;
    }

    public static void onState(CasinoStatePacket p) {
        Minecraft mc = Minecraft.getInstance();
        if (p.open) {
            mc.setScreen(new CasinoScreen(p));
        } else if (mc.screen instanceof CasinoScreen cs && cs.dealerId == p.dealer) {
            cs.apply(p);
        }
    }

    private void apply(CasinoStatePacket p) {
        int oldPhase = phase;
        game = p.game;
        dealerId = p.dealer;
        int oldChips = chips;
        phase = p.phase;
        chips = p.chips;
        goal = p.goal;
        zone = p.zone;
        bet = p.bet;
        minBet = p.minBet;
        maxBet = p.maxBet;
        flags = p.flags;
        delta = p.delta;
        result = p.result;
        msg = p.msg;
        long now = System.currentTimeMillis();
        stateAt = now;
        if (game == 0 || game == 3) {
            // cartas nuevas: marcar su aparición
            for (int i = 0; i < Math.min(8, p.a.length); i++) {
                if (i >= seenPlayer.length) {
                    playerAppear[i] = now + (i - seenPlayer.length) * 140L;
                }
            }
            for (int i = 0; i < Math.min(8, p.b.length); i++) {
                if (i >= seenDealer.length) {
                    dealerAppear[i] = now + (i - seenDealer.length) * 140L + (p.a.length > seenPlayer.length ? 160 : 0);
                }
            }
            boolean hidden = p.b.length > 1 && p.b[1] == -1;
            if (dealerHidden && !hidden && p.b.length > 1) {
                flipAt = now + 200;
            }
            dealerHidden = hidden;
            if (p.a.length == 0) {
                seenPlayer = new int[0];
                seenDealer = new int[0];
            } else {
                seenPlayer = p.a.clone();
                seenDealer = p.b.clone();
            }
            if (phase == Blackjack.DONE && oldPhase != Blackjack.DONE) {
                resultAt = now + 650;
            }
            if (phase == Blackjack.BETTING) {
                pending = Math.min(Math.max(pending, 0), maxBet);
            }
        } else if (game == 1 && phase == 1 && oldPhase != 1) {
            spinStart = now;
            spinTotal = Math.max(40, p.b.length > 1 ? p.b[1] : 120);
            wheelStart = 0;
        } else if (game == 2 && phase == 1 && oldPhase != 1) {
            spinStart = now;
            spinTotal = Math.max(20, p.b.length > 1 ? p.b[1] : 56);
        }
        a = p.a;
        b = p.b;
        if (game == 1 && phase == 2 && oldPhase != 2) {
            resultAt = now;
        }
        if (game == 2 && phase == 2 && oldPhase != 2) {
            resultAt = now;
        }
        if (oldChips != chips && oldPhase == phase) {
            // sin efecto
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void removed() {
        if (!sentClose) {
            sentClose = true;
            ModNetwork.CHANNEL.sendToServer(new CasinoActionPacket(dealerId, CasinoActionPacket.CLOSE, 0, new int[0]));
        }
        super.removed();
    }

    private void send(int action, int arg, int[] list) {
        ModNetwork.CHANNEL.sendToServer(new CasinoActionPacket(dealerId, action, arg, list));
    }

    private void click(SoundEvent e, float pitch) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(e, pitch, 0.7f));
    }

    // ---------------------------------------------------------------- entrada
    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        double x = (mx - ox) / sc, y = (my - oy) / sc;
        for (Btn bt : btns) {
            if (bt.enabled && bt.hit(x, y)) {
                click(SoundEvents.UI_BUTTON_CLICK.value(), 1.2f);
                bt.run.run();
                return true;
            }
        }
        if (game == 1 && phase != 1) {
            return clickRoulette(x, y, button);
        }
        for (Btn bt : clickAreas) {
            if (bt.enabled && bt.hit(x, y)) {
                click(SoundEvents.AMETHYST_BLOCK_HIT, 1.5f);
                bt.run.run();
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == 256) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    // ---------------------------------------------------------------- dibujo
    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        sc = Math.min(width / (double) DW, height / (double) DH);
        ox = (width - DW * sc) / 2;
        oy = (height - DH * sc) / 2;
        mxD = (mx - ox) / sc;
        myD = (my - oy) / sc;
        RenderSystem.enableBlend();
        g.blit(BACK, 0, 0, width, height, 0, 0, 512, 288, 512, 288);
        g.pose().pushPose();
        g.pose().translate((float) ox, (float) oy, 0);
        g.pose().scale((float) sc, (float) sc, 1f);
        btns.clear();
        clickAreas.clear();
        switch (game) {
            case 1 -> drawRoulette(g);
            case 2 -> drawSlots(g);
            default -> drawBlackjack(g);
        }
        drawTopBar(g);
        for (Btn bt : btns) {
            drawBtn(g, bt);
        }
        g.pose().popPose();
    }

    private void drawBtn(GuiGraphics g, Btn bt) {
        boolean hover = bt.enabled && bt.hit(mxD, myD);
        int c = bt.enabled ? (hover ? brighten(bt.color) : bt.color) : 0xFF3A3A3A;
        g.fill(bt.x - 1, bt.y - 1, bt.x + bt.w + 1, bt.y + bt.h + 1, bt.enabled ? (hover ? 0xFFFFE08A : 0xFFD6A94A) : 0xFF555555);
        g.fillGradient(bt.x, bt.y, bt.x + bt.w, bt.y + bt.h, c, darken(c));
        Font f = font;
        int tw = f.width(bt.label);
        float s = Math.min(1f, (bt.w - 4f) / Math.max(1, tw));
        g.pose().pushPose();
        g.pose().translate(bt.x + bt.w / 2f, bt.y + bt.h / 2f - 4 * s, 0);
        g.pose().scale(s, s, 1f);
        g.drawString(f, bt.label, -tw / 2, 0, bt.enabled ? 0xFFFFF2CC : 0xFF8A8A8A, true);
        g.pose().popPose();
    }

    private static int brighten(int c) {
        int r = Math.min(255, ((c >> 16) & 255) + 40), gg = Math.min(255, ((c >> 8) & 255) + 30), bb = Math.min(255, (c & 255) + 30);
        return 0xFF000000 | r << 16 | gg << 8 | bb;
    }

    private static int darken(int c) {
        int r = ((c >> 16) & 255) * 2 / 3, gg = ((c >> 8) & 255) * 2 / 3, bb = (c & 255) * 2 / 3;
        return 0xFF000000 | r << 16 | gg << 8 | bb;
    }

    private void panel(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0xFFC9A04A);
        g.fill(x, y, x + w, y + h, 0xEE12060A);
    }

    private void drawTopBar(GuiGraphics g) {
        panel(g, 4, 4, 112, 24);
        g.blit(CasinoClient.CHIPS, 7, 7, 16, 16, 64, 0, 64, 64, 320, 64);
        g.drawString(font, String.valueOf(chips), 27, 7, 0xFFFFE08A, true);
        g.drawString(font, goal > 0 ? "Meta zona: " + goal : "Fichas del grupo", 27, 17, 0xFFB08A4A, false);
        if (goal > 0) {
            g.fill(7, 25, 113, 27, 0xFF3A2A12);
            g.fill(7, 25, 7 + (int) (106 * Mth.clamp(chips / (float) goal, 0f, 1f)), 27, chips >= goal ? 0xFF6BFF8A : 0xFFE0B040);
        }
        Btn x = new Btn(302, 4, 14, 14, "X", this::onClose);
        x.color = 0xFF5A0A14;
        btns.add(x);
    }

    private void bubble(GuiGraphics g, int x, int y, int w) {
        if (msg == null || msg.isEmpty()) {
            return;
        }
        List<FormattedCharSequence> lines = font.split(Component.literal(msg), w - 8);
        int h = 8 + lines.size() * 9;
        panel(g, x, y, w, h);
        int yy = y + 4;
        for (FormattedCharSequence l : lines) {
            g.drawString(font, l, x + 4, yy, 0xFFF1E3C4, false);
            yy += 9;
        }
    }

    private void dealer(GuiGraphics g, int x, int feetY, int scale, int clipY) {
        Entity e = Minecraft.getInstance().level == null ? null : Minecraft.getInstance().level.getEntity(dealerId);
        if (e instanceof CroupierEntity c) {
            g.enableScissor(0, 0, width, (int) (oy + clipY * sc));
            InventoryScreen.renderEntityInInventoryFollowsMouse(g, x, feetY, scale, (float) (x - mxD) * 0.7f, (float) (feetY - 60 - myD) * 0.7f, c);
            g.disableScissor();
        }
    }

    // ---------------------------------------------------------------- blackjack
    private void drawBlackjack(GuiGraphics g) {
        g.blit(FELT, 0, 84, 320, 96, 0, 0, 512, 160, 512, 160);
        dealer(g, 160, 122, 34, 86);
        g.fill(0, 83, 320, 85, 0xFFC9A04A);
        long now = System.currentTimeMillis();
        boolean vip = game == 3;
        // cartas del crupier y del jugador
        drawHand(g, b, dealerAppear, 160, 90, 26, 37, now, true);
        drawHand(g, a, playerAppear, 160, 130, 34, 48, now, false);
        if (a.length == 0) {
            g.drawCenteredString(font, vip ? "BLACKJACK VIP" : "BLACKJACK", 160, 96, 0xFFE9C46A);
            small(g, "paga 3 a 2  ·  el crupier se planta en 17  ·  cinco cartas ganan 2 a 1", 160, 110, 0xFFB08A4A);
        }
        if (b.length > 0) {
            int t = dealerHidden ? Blackjack.value(b[0]) : Blackjack.total(toList(b));
            String s = dealerHidden ? "Crupier: " + t + " + ?" : "Crupier: " + t;
            g.drawString(font, s, 8, 92, 0xFFF1E3C4, true);
        }
        if (a.length > 0) {
            int t = Blackjack.total(toList(a));
            g.drawString(font, "Tu mano: " + t, 8, 134, t > 21 ? 0xFFFF6B6B : t == 21 ? 0xFF6BFF8A : 0xFFFFE08A, true);
        }
        bubble(g, 190, 22, 110);
        if (phase == Blackjack.BETTING) {
            drawBetting(g);
        } else if (phase == Blackjack.PLAYING) {
            g.drawString(font, "Apuesta: " + bet, 8, 146, 0xFFFFE08A, true);
            drawStack(g, 12, 168, bet);
            Btn hit = new Btn(244, 98, 68, 20, "PEDIR", () -> send(CasinoActionPacket.HIT, 0, new int[0]));
            Btn stand = new Btn(244, 122, 68, 20, "PLANTARSE", () -> send(CasinoActionPacket.STAND, 0, new int[0]));
            Btn dbl = new Btn(244, 146, 68, 20, "DOBLAR", () -> send(CasinoActionPacket.DOUBLE, 0, new int[0]));
            dbl.enabled = (flags & 1) != 0;
            dbl.color = 0xFF6A4A0A;
            stand.color = 0xFF3A3A5A;
            btns.add(hit);
            btns.add(stand);
            btns.add(dbl);
        } else {
            if (now >= resultAt) {
                drawBanner(g);
            }
            Btn next = new Btn(244, 122, 68, 20, "OTRA MANO", () -> send(CasinoActionPacket.NEXT, 0, new int[0]));
            btns.add(next);
        }
    }

    private void small(GuiGraphics g, String t, int cx, int y, int col) {
        g.pose().pushPose();
        g.pose().translate(cx, y, 0);
        g.pose().scale(0.7f, 0.7f, 1f);
        g.drawCenteredString(font, t, 0, 0, col);
        g.pose().popPose();
    }

    private static List<Integer> toList(int[] v) {
        List<Integer> l = new ArrayList<>();
        for (int x : v) {
            if (x >= 0) {
                l.add(x);
            }
        }
        return l;
    }

    private void drawBetting(GuiGraphics g) {
        g.drawString(font, "Tu apuesta: " + pending, 8, 128, 0xFFFFE08A, true);
        g.drawString(font, "mín " + minBet + " · máx " + maxBet, 8, 138, 0xFFB08A4A, false);
        for (int i = 0; i < CHIPV.length; i++) {
            final int v = CHIPV[i];
            int cx = 10 + i * 27, cy = 152;
            boolean can = pending + v <= maxBet;
            g.setColor(1f, 1f, 1f, can ? 1f : 0.35f);
            boolean hover = can && mxD >= cx && mxD < cx + 24 && myD >= cy - 4 && myD < cy + 22;
            g.blit(CasinoClient.CHIPS, cx - (hover ? 1 : 0), cy - (hover ? 3 : 0), hover ? 26 : 24, hover ? 26 : 24, i * 64, 0, 64, 64, 320, 64);
            g.setColor(1f, 1f, 1f, 1f);
            Btn hit = new Btn(cx, cy - 2, 24, 24, "", () -> {
                if (pending + v <= maxBet) {
                    pending += v;
                }
            });
            hit.enabled = can;
            clickAreas.add(hit);
        }
        Btn clear = new Btn(150, 150, 40, 14, "BORRAR", () -> pending = 0);
        clear.color = 0xFF3A3A5A;
        btns.add(clear);
        Btn all = new Btn(194, 150, 40, 14, "TODO", () -> pending = maxBet);
        all.color = 0xFF6A4A0A;
        btns.add(all);
        Btn deal = new Btn(244, 122, 68, 24, "REPARTIR", () -> {
            if (pending >= minBet) {
                send(CasinoActionPacket.BET, pending, new int[0]);
            }
        });
        deal.enabled = pending >= minBet && pending <= maxBet;
        deal.color = 0xFF1E6A32;
        btns.add(deal);
        // fichas apostadas sobre el tapete
        drawStack(g, 160, 176, pending);
    }

    private final List<Btn> clickAreas = new ArrayList<>();

    private void drawStack(GuiGraphics g, int x, int y, int amount) {
        int rem = amount, level = 0;
        for (int i = CHIPV.length - 1; i >= 0 && level < 12; i--) {
            while (rem >= CHIPV[i] && level < 12) {
                g.blit(CasinoClient.CHIPS, x, y - level * 3, 22, 22, i * 64, 0, 64, 64, 320, 64);
                rem -= CHIPV[i];
                level++;
            }
        }
    }

    private void drawHand(GuiGraphics g, int[] hand, long[] appear, int cx, int y, int cw, int ch, long now, boolean dealerRow) {
        int n = hand.length;
        int step = Math.min(cw - 2, (int) ((DW - 150) / Math.max(1f, n)));
        int total = step * (n - 1) + cw;
        int x0 = cx - total / 2 - (dealerRow ? 0 : 10);
        for (int i = 0; i < n && i < 8; i++) {
            long dt = now - appear[i];
            if (dt < 0) {
                continue;
            }
            float k = Mth.clamp(dt / 280f, 0f, 1f);
            k = 1 - (1 - k) * (1 - k);
            float fx = x0 + i * step, fy = y;
            float px = 160, py = 40;
            float x = Mth.lerp(k, px, fx), yy = Mth.lerp(k, py, fy);
            int card = hand[i];
            float w = cw;
            boolean back = card < 0;
            if (dealerRow && i == 1 && flipAt > 0 && now >= flipAt - 200 && now < flipAt + 200) {
                float f = (now - (flipAt - 200)) / 400f;
                w = cw * Math.abs(1 - 2 * f);
                back = f < 0.5f;
                card = hand[1] < 0 ? 0 : hand[1];
            }
            if (back) {
                drawCard(g, x + (cw - w) / 2, yy, w, ch, 0, 4, 0);
            } else {
                drawCard(g, x + (cw - w) / 2, yy, w, ch, card % 13, card / 13, 0);
            }
        }
    }

    private void drawCard(GuiGraphics g, float x, float y, float w, float h, int col, int row, int unused) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(w / 80f, h / 116f, 1f);
        g.blit(CARDS, 0, 0, 80, 116, col * 80, row * 116, 80, 116, 1040, 580);
        g.pose().popPose();
    }

    private void drawBanner(GuiGraphics g) {
        String t;
        int col;
        switch (result) {
            case Blackjack.R_BLACKJACK -> {
                t = "¡BLACKJACK!";
                col = 0xFFFFD84A;
            }
            case Blackjack.R_CHARLIE -> {
                t = "¡CINCO CARTAS!";
                col = 0xFFFFD84A;
            }
            case Blackjack.R_WIN -> {
                t = "¡GANAS!";
                col = 0xFF6BFF8A;
            }
            case Blackjack.R_PUSH -> {
                t = "EMPATE";
                col = 0xFFDDDDDD;
            }
            case Blackjack.R_BUST -> {
                t = "TE PASASTE";
                col = 0xFFFF6B6B;
            }
            default -> {
                t = "PIERDES";
                col = 0xFFFF6B6B;
            }
        }
        long dt = System.currentTimeMillis() - resultAt;
        float pop = dt < 300 ? 1.5f - dt / 600f : 1f;
        g.pose().pushPose();
        g.pose().translate(0, 0, 400);
        g.fill(0, 46, 320, 74, 0xDD000000);
        g.fill(0, 46, 320, 47, 0xFFC9A04A);
        g.fill(0, 73, 320, 74, 0xFFC9A04A);
        g.pose().pushPose();
        g.pose().translate(160, 50, 0);
        g.pose().scale(1.7f * pop, 1.7f * pop, 1f);
        g.drawCenteredString(font, t, 0, 0, col);
        g.pose().popPose();
        String d = (delta >= 0 ? "+" : "") + delta + " fichas";
        g.drawCenteredString(font, d, 160, 64, delta > 0 ? 0xFF6BFF8A : delta < 0 ? 0xFFFF6B6B : 0xFFDDDDDD);
        g.pose().popPose();
    }

    // ---------------------------------------------------------------- ruleta
    private float wheelAngle(long now, float[] ball) {
        int idx = 0;
        for (int i = 0; i < WHEEL_ORDER.length; i++) {
            if (WHEEL_ORDER[i] == (b.length > 0 ? b[0] : 0)) {
                idx = i;
            }
        }
        float pocket = idx * 360f / 37f;
        float target = -pocket - 360f * 4;      // la rueda gira en sentido contrario al reloj hasta dejar el bolsillo arriba
        if (phase == 1) {
            float t = Mth.clamp((now - spinStart) / (spinTotal * 50f), 0f, 1f);
            float e = 1 - (1 - t) * (1 - t) * (1 - t);
            float w = target * e;
            float rel = pocket + (-360f * 7) * (1 - smooth(t));
            ball[0] = w + rel;
            ball[1] = 0.47f - 0.09f * smooth((t - 0.55f) / 0.45f);
            return w;
        }
        ball[0] = -pocket - 360f * 4 + pocket;
        ball[1] = 0.38f;
        return phase == 2 ? target : 0;
    }

    private static float smooth(float x) {
        x = Mth.clamp(x, 0, 1);
        return x * x * (3 - 2 * x);
    }

    private void drawRoulette(GuiGraphics g) {
        long now = System.currentTimeMillis();
        float[] ball = {0, 0.45f};
        float ang = wheelAngle(now, ball);
        int cx = 84, cy = 86, r = 54;
        g.fill(cx - r - 5, cy - r - 5, cx + r + 5, cy + r + 5, 0x55000000);
        g.pose().pushPose();
        g.pose().translate(cx, cy, 0);
        g.pose().mulPose(com.mojang.math.Axis.ZP.rotationDegrees(ang));
        g.blit(WHEEL, -r, -r, r * 2, r * 2, 0, 0, 256, 256, 256, 256);
        g.pose().popPose();
        if (phase == 1 || phase == 2) {
            double rad = Math.toRadians(ball[0] - 90);
            float br = ball[1] * r * 2;
            int bx = (int) (cx + Math.cos(rad) * br), by = (int) (cy + Math.sin(rad) * br);
            g.fill(bx - 2, by - 2, bx + 2, by + 2, 0xFF8A7A5A);
            g.fill(bx - 1, by - 1, bx + 1, by + 1, 0xFFFFFFFF);
        }
        // puntero
        g.fill(cx - 2, cy - r - 8, cx + 2, cy - r - 2, 0xFFFFD84A);
        g.drawCenteredString(font, "RULETA", 160, 8, 0xFFE9C46A);
        bubble(g, 4, 148, 150);
        // número ganador
        if (phase == 2 && b.length > 0 && b[0] >= 0) {
            int n = b[0];
            int col = n == 0 ? 0xFF16A04A : Roulette.isRed(n) ? 0xFFC41830 : 0xFF181418;
            g.fill(cx - 15, cy - 11, cx + 15, cy + 11, 0xFFC9A04A);
            g.fill(cx - 14, cy - 10, cx + 14, cy + 10, col);
            g.pose().pushPose();
            g.pose().translate(cx, cy - 6, 0);
            g.pose().scale(1.6f, 1.6f, 1f);
            g.drawCenteredString(font, String.valueOf(n), 0, 0, 0xFFFFFFFF);
            g.pose().popPose();
        }
        if (phase == 1) {
            g.drawCenteredString(font, "No va más...", 240, 112, 0xFFFFE08A);
        }
        drawRouletteTable(g);
        // acciones
        int total = rbetTotal();
        g.drawString(font, "Apostado: " + total + " / " + chips, 172, 128, 0xFFFFE08A, true);
        if (phase == 0) {
            for (int i = 0; i < CHIPV.length; i++) {
                final int idx = i;
                int xx = 172 + i * 28;
                boolean sel = selChip == i;
                g.blit(CasinoClient.CHIPS, xx, 142 - (sel ? 3 : 0), 24, 24, i * 64, 0, 64, 64, 320, 64);
                if (sel) {
                    g.fill(xx + 2, 169, xx + 22, 170, 0xFFFFE08A);
                }
                Btn hit = new Btn(xx, 138, 24, 30, "", () -> selChip = idx);
                clickAreas.add(hit);
            }
            Btn clear = new Btn(262, 112, 52, 14, "BORRAR", rbets::clear);
            clear.color = 0xFF3A3A5A;
            btns.add(clear);
            Btn spin = new Btn(262, 140, 52, 28, "GIRAR", () -> {
                int[] l = new int[rbets.size() * 3];
                for (int i = 0; i < rbets.size(); i++) {
                    System.arraycopy(rbets.get(i), 0, l, i * 3, 3);
                }
                send(CasinoActionPacket.SPIN, 0, l);
            });
            spin.enabled = total >= minBet && total <= chips;
            spin.color = 0xFF1E6A32;
            btns.add(spin);
        } else if (phase == 2) {
            long dt = now - resultAt;
            String d = (delta >= 0 ? "+" : "") + delta;
            g.pose().pushPose();
            g.pose().translate(240, 128, 0);
            g.pose().scale(1.4f, 1.4f, 1f);
            g.drawCenteredString(font, d + " fichas", 0, 0, delta > 0 ? 0xFF6BFF8A : delta < 0 ? 0xFFFF6B6B : 0xFFDDDDDD);
            g.pose().popPose();
            Btn next = new Btn(222, 146, 90, 22, "OTRA RONDA", () -> {
                rbets.clear();
                send(CasinoActionPacket.NEXT, 0, new int[0]);
            });
            btns.add(next);
        }
    }

    private int rbetTotal() {
        int t = 0;
        for (int[] x : rbets) {
            t += x[2];
        }
        return t;
    }

    private static final int CELL_W = 11, CELL_H = 14, TX = 172, TY = 24;

    private int cellColor(int n) {
        return n == 0 ? 0xFF16A04A : Roulette.isRed(n) ? 0xFFB01428 : 0xFF181418;
    }

    private void drawRouletteTable(GuiGraphics g) {
        g.fill(TX - 16, TY - 3, TX + 12 * CELL_W + 17, TY + 3 * CELL_H + 38, 0xFF0C3A1E);
        g.fill(TX - 17, TY - 4, TX + 12 * CELL_W + 18, TY - 3, 0xFFC9A04A);
        // cero
        cell(g, TX - 14, TY, 13, CELL_H * 3, "0", 0xFF16A04A, 0, 0);
        for (int c = 0; c < 12; c++) {
            for (int r = 0; r < 3; r++) {
                int n = c * 3 + (3 - r);
                cell(g, TX + c * CELL_W, TY + r * CELL_H, CELL_W, CELL_H, String.valueOf(n), cellColor(n), 0, n);
            }
        }
        for (int r = 0; r < 3; r++) {
            cell(g, TX + 12 * CELL_W, TY + r * CELL_H, 15, CELL_H, "2:1", 0xFF0C3A1E, 8, 2 - r);
        }
        for (int i = 0; i < 3; i++) {
            cell(g, TX + i * 4 * CELL_W, TY + 3 * CELL_H, 4 * CELL_W, 16, (i == 0 ? "1ª docena" : i == 1 ? "2ª docena" : "3ª docena"), 0xFF0C3A1E, 7, i);
        }
        String[] lab = {"1-18", "PAR", "ROJO", "NEGRO", "IMPAR", "19-36"};
        int[] typ = {5, 4, 1, 2, 3, 6};
        for (int i = 0; i < 6; i++) {
            int col = i == 2 ? 0xFFB01428 : i == 3 ? 0xFF181418 : 0xFF0C3A1E;
            cell(g, TX + i * 22, TY + 3 * CELL_H + 16, 22, 18, lab[i], col, typ[i], 0);
        }
        // fichas puestas
        for (int[] bt : rbets) {
            int[] pos = cellPos(bt[0], bt[1]);
            if (pos != null) {
                int sum = 0;
                for (int[] o : rbets) {
                    if (o[0] == bt[0] && o[1] == bt[1]) {
                        sum += o[2];
                    }
                }
                int ci = chipIdx(sum);
                g.blit(CasinoClient.CHIPS, pos[0] - 6, pos[1] - 6, 12, 12, ci * 64, 0, 64, 64, 320, 64);
            }
        }
    }

    private int chipIdx(int amount) {
        int ci = 0;
        for (int i = 0; i < CHIPV.length; i++) {
            if (amount >= CHIPV[i]) {
                ci = i;
            }
        }
        return ci;
    }

    private void cell(GuiGraphics g, int x, int y, int w, int h, String label, int color, int type, int value) {
        boolean hover = phase == 0 && mxD >= x && mxD < x + w && myD >= y && myD < y + h;
        g.fill(x, y, x + w, y + h, 0xFFE9C46A);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, hover ? brighten(color) : color);
        float s = label.length() > 3 ? 0.6f : 0.75f;
        g.pose().pushPose();
        g.pose().translate(x + w / 2f, y + h / 2f - 3.5f * s, 0);
        g.pose().scale(s, s, 1f);
        g.drawCenteredString(font, label, 0, 0, 0xFFFFFFFF);
        g.pose().popPose();
    }

    private int[] cellPos(int type, int value) {
        switch (type) {
            case 0 -> {
                if (value == 0) {
                    return new int[]{TX - 7, TY + 21};
                }
                int c = (value - 1) / 3, r = 3 - ((value - 1) % 3 + 1);
                return new int[]{TX + c * CELL_W + CELL_W / 2, TY + r * CELL_H + CELL_H / 2};
            }
            case 7 -> {
                return new int[]{TX + value * 4 * CELL_W + 2 * CELL_W, TY + 3 * CELL_H + 8};
            }
            case 8 -> {
                return new int[]{TX + 12 * CELL_W + 7, TY + (2 - value) * CELL_H + CELL_H / 2};
            }
            default -> {
                int i = type == 5 ? 0 : type == 4 ? 1 : type == 1 ? 2 : type == 2 ? 3 : type == 3 ? 4 : 5;
                return new int[]{TX + i * 22 + 11, TY + 3 * CELL_H + 25};
            }
        }
    }

    private boolean clickRoulette(double x, double y, int button) {
        for (Btn bt : clickAreas) {
            if (bt.enabled && bt.hit(x, y)) {
                click(SoundEvents.UI_BUTTON_CLICK.value(), 1.4f);
                bt.run.run();
                return true;
            }
        }
        if (phase != 0) {
            return false;
        }
        int type = -1, value = 0;
        if (x >= TX - 14 && x < TX - 1 && y >= TY && y < TY + 3 * CELL_H) {
            type = 0;
            value = 0;
        } else if (x >= TX && x < TX + 12 * CELL_W && y >= TY && y < TY + 3 * CELL_H) {
            int c = (int) ((x - TX) / CELL_W), r = (int) ((y - TY) / CELL_H);
            type = 0;
            value = c * 3 + (3 - r);
        } else if (x >= TX + 12 * CELL_W && x < TX + 12 * CELL_W + 15 && y >= TY && y < TY + 3 * CELL_H) {
            type = 8;
            value = 2 - (int) ((y - TY) / CELL_H);
        } else if (y >= TY + 3 * CELL_H && y < TY + 3 * CELL_H + 16 && x >= TX && x < TX + 12 * CELL_W) {
            type = 7;
            value = (int) ((x - TX) / (4 * CELL_W));
        } else if (y >= TY + 3 * CELL_H + 16 && y < TY + 3 * CELL_H + 34 && x >= TX && x < TX + 6 * 22) {
            int i = (int) ((x - TX) / 22);
            type = new int[]{5, 4, 1, 2, 3, 6}[i];
        }
        if (type < 0) {
            return false;
        }
        int amt = CHIPV[selChip];
        if (button == 1) {
            // clic derecho: quitar lo apostado en esa casilla
            final int ft = type, fv = value;
            rbets.removeIf(o -> o[0] == ft && o[1] == fv);
            click(SoundEvents.UI_BUTTON_CLICK.value(), 0.8f);
            return true;
        }
        if (rbetTotal() + amt > Math.min(chips, maxBet) || rbets.size() >= 20) {
            click(SoundEvents.NOTE_BLOCK_BASS.value(), 0.8f);
            return true;
        }
        for (int[] o : rbets) {
            if (o[0] == type && o[1] == value) {
                o[2] += amt;
                click(SoundEvents.AMETHYST_BLOCK_HIT, 1.6f);
                return true;
            }
        }
        rbets.add(new int[]{type, value, amt});
        click(SoundEvents.AMETHYST_BLOCK_HIT, 1.6f);
        return true;
    }

    // ---------------------------------------------------------------- tragamonedas
    private void drawSlots(GuiGraphics g) {
        long now = System.currentTimeMillis();
        dealer(g, 32, 176, 21, 200);
        g.drawCenteredString(font, "TRAGAMONEDAS", 170, 8, 0xFFE9C46A);
        final float fs = 0.85f;
        int fx = 66, fy = 20;
        g.pose().pushPose();
        g.pose().translate(fx, fy, 0);
        g.pose().scale(fs, fs, 1f);
        g.blit(SLOT_FRAME, 0, 0, 240, 150, 0, 0, 240, 150, 240, 150);
        float elapsed = (now - spinStart) / 50f;
        for (int i = 0; i < 3; i++) {
            int rx = 22 + i * 70, ry = 16;
            int x1 = (int) (ox + (fx + rx * fs) * sc), y1 = (int) (oy + (fy + ry * fs) * sc), x2 = (int) (ox + (fx + (rx + 64) * fs) * sc), y2 = (int) (oy + (fy + (ry + 118) * fs) * sc);
            g.enableScissor(x1, y1, x2, y2);
            int fin = a.length > i ? a[i] : 0;
            int stopAt = spinTotal - (2 - i) * 12;
            boolean spinning = phase == 1 && elapsed < stopAt;
            for (int k = -1; k <= 2; k++) {
                int sym;
                float yy;
                if (spinning) {
                    float pos = elapsed * 9f + i * 17;
                    int base = (int) Math.floor(pos / 64f);
                    yy = ry + 27 + k * 64 - (pos % 64f);
                    sym = Math.floorMod(base + k + i * 2, 6);
                } else {
                    float settle = phase == 1 ? Math.max(0f, 1f - (elapsed - stopAt) / 6f) : 0f;
                    yy = ry + 27 + k * 64 + settle * 14;
                    sym = k == 0 ? fin : Math.floorMod(fin + k * 2 + i, 6);
                }
                g.blit(SLOT_SYM, rx, (int) yy, 64, 64, 0, sym * 64, 64, 64, 64, 384);
            }
            g.disableScissor();
        }
        g.fill(14, 75, 226, 76, 0x99E02040);
        g.pose().popPose();
        if (phase == 2) {
            String d = (delta >= 0 ? "+" : "") + delta + " fichas";
            g.pose().pushPose();
            g.pose().translate(170, 150, 0);
            g.pose().scale(1.3f, 1.3f, 1f);
            g.drawCenteredString(font, d, 0, 0, delta > 0 ? 0xFF6BFF8A : delta < 0 ? 0xFFFF6B6B : 0xFFDDDDDD);
            g.pose().popPose();
        } else if (msg != null && !msg.isEmpty()) {
            small(g, msg, 170, 150, 0xFFF1E3C4);
        }
        int[] bets = {5, 10, 25, 50, 100};
        g.drawString(font, "Apuesta:", 66, 163, 0xFFB08A4A, false);
        for (int i = 0; i < bets.length; i++) {
            final int v = bets[i];
            Btn bt = new Btn(112 + i * 25, 160, 23, 14, String.valueOf(v), () -> slotBetSel = v);
            bt.color = slotBetSel == v ? 0xFF1E6A32 : 0xFF5A0A14;
            bt.enabled = v <= Math.min(maxBet, Math.max(MIN, chips)) && phase != 1;
            btns.add(bt);
        }
        Btn pull = new Btn(246, 148, 66, 26, phase == 2 ? "OTRA VEZ" : "TIRAR", () -> {
            if (phase == 2) {
                send(CasinoActionPacket.NEXT, 0, new int[0]);
            } else if (phase == 0) {
                send(CasinoActionPacket.SPIN, slotBetSel, new int[0]);
            }
        });
        pull.enabled = phase != 1 && (phase == 2 || slotBetSel <= chips);
        pull.color = 0xFF1E6A32;
        btns.add(pull);
    }

    private static final int MIN = 5;

    @Override
    public boolean mouseReleased(double x, double y, int b) {
        return super.mouseReleased(x, y, b);
    }
}
