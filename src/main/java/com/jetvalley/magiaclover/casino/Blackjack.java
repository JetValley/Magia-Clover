package com.jetvalley.magiaclover.casino;

import net.minecraft.util.RandomSource;

import java.util.ArrayList;
import java.util.List;

/**
 * Blackjack (21) con reglas amables para el jugador: el blackjack natural paga 3 a 2, el crupier se planta en cualquier 17,
 * se puede doblar con las dos primeras cartas y 5 cartas sin pasarse de 21 ganan al instante pagando 2 a 1.
 * Las cartas van de 0 a 51: rango = id % 13 (0 = As ... 12 = K), palo = id / 13 (picas, corazones, diamantes, tréboles).
 */
public final class Blackjack {
    public static final int BETTING = 0, PLAYING = 1, DONE = 2;
    public static final int R_NONE = 0, R_WIN = 1, R_LOSE = 2, R_PUSH = 3, R_BLACKJACK = 4, R_CHARLIE = 5, R_BUST = 6;

    private final RandomSource rnd;
    private final List<Integer> shoe = new ArrayList<>();
    public final List<Integer> player = new ArrayList<>();
    public final List<Integer> dealer = new ArrayList<>();
    public int phase = BETTING;
    public int bet;
    public boolean doubled;
    public int result = R_NONE;
    /** Fichas que vuelven a la bolsa común al terminar la mano (apuesta incluida). */
    public int payout;
    public int streak;

    public Blackjack(RandomSource rnd) {
        this.rnd = rnd;
    }

    private void reshuffle() {
        shoe.clear();
        for (int d = 0; d < 6; d++) {
            for (int c = 0; c < 52; c++) {
                shoe.add(c);
            }
        }
        java.util.Collections.shuffle(shoe, new java.util.Random(rnd.nextLong()));
    }

    private int draw() {
        if (shoe.size() < 40) {
            reshuffle();
        }
        return shoe.remove(shoe.size() - 1);
    }

    public static int value(int card) {
        int r = card % 13;
        return r == 0 ? 11 : Math.min(10, r + 1);
    }

    public static int total(List<Integer> hand) {
        int t = 0, aces = 0;
        for (int c : hand) {
            t += value(c);
            if (c % 13 == 0) {
                aces++;
            }
        }
        while (t > 21 && aces > 0) {
            t -= 10;
            aces--;
        }
        return t;
    }

    public static boolean natural(List<Integer> h) {
        return h.size() == 2 && total(h) == 21;
    }

    /** Reparte una mano con la apuesta ya descontada de la bolsa. */
    public void deal(int amount) {
        player.clear();
        dealer.clear();
        bet = amount;
        doubled = false;
        result = R_NONE;
        payout = 0;
        phase = PLAYING;
        player.add(draw());
        dealer.add(draw());
        player.add(draw());
        dealer.add(draw());
        boolean pn = natural(player), dn = natural(dealer);
        if (pn || dn) {
            if (pn && dn) {
                finish(R_PUSH, bet);
            } else if (pn) {
                finish(R_BLACKJACK, bet * 5 / 2);
            } else {
                finish(R_LOSE, 0);
            }
        }
    }

    public boolean canDouble() {
        return phase == PLAYING && player.size() == 2;
    }

    public void hit() {
        if (phase != PLAYING) {
            return;
        }
        player.add(draw());
        int t = total(player);
        if (t > 21) {
            finish(R_BUST, 0);
        } else if (player.size() >= 5) {
            finish(R_CHARLIE, bet * 3);
        } else if (t == 21) {
            stand();
        }
    }

    /** Dobla: el llamador ya descontó la segunda apuesta. */
    public void doubleDown() {
        if (!canDouble()) {
            return;
        }
        bet *= 2;
        doubled = true;
        player.add(draw());
        if (total(player) > 21) {
            finish(R_BUST, 0);
        } else {
            stand();
        }
    }

    public void stand() {
        if (phase != PLAYING) {
            return;
        }
        while (total(dealer) < 17) {
            dealer.add(draw());
        }
        int p = total(player), d = total(dealer);
        if (d > 21 || p > d) {
            finish(R_WIN, bet * 2);
        } else if (p == d) {
            finish(R_PUSH, bet);
        } else {
            finish(R_LOSE, 0);
        }
    }

    private void finish(int res, int pay) {
        result = res;
        payout = pay;
        phase = DONE;
        streak = (res == R_WIN || res == R_BLACKJACK || res == R_CHARLIE) ? streak + 1 : res == R_PUSH ? streak : 0;
    }

    /** Ganancia neta de la mano (puede ser negativa). */
    public int net() {
        return payout - bet;
    }

    public void reset() {
        phase = BETTING;
        player.clear();
        dealer.clear();
        bet = 0;
        result = R_NONE;
        payout = 0;
        doubled = false;
    }
}
