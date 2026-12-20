package com.jetvalley.magiaclover.magic;

import net.minecraft.world.phys.Vec3;

/** Línea de tiempo y trayectoria del rayo del Girasol; la comparten servidor y cliente para que coincidan. */
public final class SunflowerPath {
    public static final int GROW = 110;
    public static final int CHARGE0 = 130;
    public static final int BEAM0 = 250;
    public static final int BEAM1 = 350;
    public static final int LIFE = 420;
    /** Mitad del recorrido del barrido, en bloques. */
    public static final double SWEEP = 24.0;
    public static final double HEIGHT = 64.0;

    private static double smooth(double x) {
        x = Math.max(0, Math.min(1, x));
        return x * x * (3 - 2 * x);
    }

    /** Punto del suelo que el rayo está barriendo en el tick dado (horizontal; la altura la resuelve cada lado). */
    public static Vec3 sweep(Vec3 lock, double fx, double fz, double age) {
        double u = smooth((age - BEAM0) / (double) (BEAM1 - BEAM0));
        double sx = -fz;
        double sz = fx;
        double len = Math.sqrt(sx * sx + sz * sz);
        if (len < 1.0E-4) {
            sx = 1;
            sz = 0;
            len = 1;
        }
        double k = (u - 0.5) * 2.0 * SWEEP / len;
        return new Vec3(lock.x + sx * k, lock.y, lock.z + sz * k);
    }

    private SunflowerPath() {
    }
}
