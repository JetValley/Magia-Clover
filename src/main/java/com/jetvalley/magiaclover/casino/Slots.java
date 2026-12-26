package com.jetvalley.magiaclover.casino;

import net.minecraft.util.RandomSource;

/** Tragamonedas de 3 carretes. Símbolos: 0 cereza, 1 campana, 2 trébol, 3 diamante, 4 BAR, 5 siete. Retorno teórico ~97 %. */
public final class Slots {
    public static final int[] WEIGHT = {26, 22, 18, 14, 12, 8};
    public static final int[] TRIPLE = {6, 10, 15, 25, 50, 125};

    public static int symbol(RandomSource r) {
        int k = r.nextInt(100);
        for (int i = 0; i < WEIGHT.length; i++) {
            k -= WEIGHT[i];
            if (k < 0) {
                return i;
            }
        }
        return 0;
    }

    /** Multiplicador sobre la apuesta (0 = pierde). */
    public static int multiplier(int a, int b, int c) {
        if (a == b && b == c) {
            return TRIPLE[a];
        }
        if (a == b || b == c || a == c) {
            return 1;
        }
        return 0;
    }

    private Slots() {
    }
}
