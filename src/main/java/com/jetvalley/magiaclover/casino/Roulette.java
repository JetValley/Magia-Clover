package com.jetvalley.magiaclover.casino;

import net.minecraft.util.RandomSource;

/**
 * Ruleta europea de 37 casillas (un solo verde). Apuestas: 0 pleno (0-36, paga 35 a 1), 1 rojo, 2 negro, 3 impar, 4 par, 5 falta (1-18), 6 pasa (19-36),
 * 7 docena (0-2), 8 columna (0-2). Las apuestas a "chances simples" recuperan la mitad si sale el 0 (regla "la partage").
 */
public final class Roulette {
    private static final boolean[] RED = new boolean[37];

    static {
        for (int n : new int[]{1, 3, 5, 7, 9, 12, 14, 16, 18, 19, 21, 23, 25, 27, 30, 32, 34, 36}) {
            RED[n] = true;
        }
    }

    public static boolean isRed(int n) {
        return n > 0 && RED[n];
    }

    public static int spin(RandomSource r) {
        return r.nextInt(37);
    }

    /** Devuelve las fichas que vuelven a la bolsa por una apuesta (0 si pierde). */
    public static int pay(int type, int value, int amount, int n) {
        switch (type) {
            case 0:
                return value == n ? amount * 36 : 0;
            case 1:
                return n == 0 ? amount / 2 : isRed(n) ? amount * 2 : 0;
            case 2:
                return n == 0 ? amount / 2 : !isRed(n) ? amount * 2 : 0;
            case 3:
                return n == 0 ? amount / 2 : n % 2 == 1 ? amount * 2 : 0;
            case 4:
                return n == 0 ? amount / 2 : n % 2 == 0 ? amount * 2 : 0;
            case 5:
                return n == 0 ? amount / 2 : n <= 18 ? amount * 2 : 0;
            case 6:
                return n == 0 ? amount / 2 : n >= 19 ? amount * 2 : 0;
            case 7:
                return n >= 1 && (n - 1) / 12 == value ? amount * 3 : 0;
            case 8:
                return n >= 1 && (n - 1) % 3 == value ? amount * 3 : 0;
            default:
                return 0;
        }
    }

    private Roulette() {
    }
}
