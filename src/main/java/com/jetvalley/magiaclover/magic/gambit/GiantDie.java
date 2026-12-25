package com.jetvalley.magiaclover.magic.gambit;

import java.util.Random;

/**
 * Dado gigante de la ultimate "La Casa Siempre Gana".
 * Física analítica (sin chocar con bloques) que el servidor y el cliente avanzan igual, tick a tick:
 * así los dos ven el mismo rebote sin enviar posiciones. La pista es plana y está rodeada por un muro circular.
 */
public final class GiantDie {
    public static final double G = 0.06;
    public static final double MIN_BOUNCE = 0.3;

    public static final double HALF = 1.6;
    public static final double GLOVE_R = 22;
    public static final double GLOVE_H = 28;

    /** Posición de cada guante gigante (lado 0 o 1) alrededor de la pista. */
    public static double[] glove(double cx, double cz, double floorY, double ang, int side) {
        double a = ang + side * Math.PI;
        return new double[]{cx + Math.cos(a) * GLOVE_R, floorY + GLOVE_H, cz + Math.sin(a) * GLOVE_R};
    }

    public double x, y, z, vx, vy, vz;
    public final double half;
    public final double floorY;
    public final double cx, cz, wallR;
    public final int maxBounces;
    public double ax, ay, az, wx, wy, wz;
    public int bounces;
    public int age;
    public boolean settled;
    public int settledAt = -1;

    public GiantDie(double x, double y, double z, double vx, double vy, double vz, double half,
                    double floorY, double cx, double cz, double wallR, int maxBounces, long seed) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.vx = vx;
        this.vy = vy;
        this.vz = vz;
        this.half = half;
        this.floorY = floorY;
        this.cx = cx;
        this.cz = cz;
        this.wallR = wallR;
        this.maxBounces = maxBounces;
        Random r = new Random(seed);
        this.ax = r.nextDouble() * 6.28;
        this.ay = r.nextDouble() * 6.28;
        this.az = r.nextDouble() * 6.28;
        this.wx = (r.nextDouble() - 0.5) * 0.5;
        this.wy = (r.nextDouble() - 0.5) * 0.5;
        this.wz = (r.nextDouble() - 0.5) * 0.5;
    }

    /** Velocidad horizontal para que el primer impacto caiga en (tx, tz) soltando el dado desde su posición actual. */
    public static double[] aimAt(double x0, double y0, double z0, double tx, double tz, double half, double floorY) {
        double h = y0 - half - floorY;
        double t = Math.max(8, Math.sqrt(2.0 * h / G));
        return new double[]{(tx - x0) / t, (tz - z0) / t};
    }

    /** Avanza un tick. Devuelve la velocidad del impacto contra la pista (0 si no hubo golpe fuerte este tick). */
    public double step() {
        age++;
        if (settled) {
            return 0;
        }
        vy -= G;
        x += vx;
        y += vy;
        z += vz;
        ax += wx;
        ay += wy;
        az += wz;
        double dx = x - cx;
        double dz = z - cz;
        double d = Math.sqrt(dx * dx + dz * dz);
        double lim = wallR - half;
        if (d > lim && d > 1.0E-6) {
            double nx = dx / d;
            double nz = dz / d;
            x = cx + nx * lim;
            z = cz + nz * lim;
            double vn = vx * nx + vz * nz;
            if (vn > 0) {
                vx -= 1.7 * vn * nx;
                vz -= 1.7 * vn * nz;
            }
        }
        double impact = 0;
        if (y - half <= floorY) {
            y = floorY + half;
            if (-vy > MIN_BOUNCE && bounces < maxBounces) {
                impact = -vy;
                vy = -vy * 0.5;
                vx *= 0.78;
                vz *= 0.78;
                bounces++;
                wx *= 0.7;
                wy *= 0.7;
                wz *= 0.7;
            } else {
                if (-vy > MIN_BOUNCE) {
                    impact = -vy;
                }
                vy = 0;
                vx = 0;
                vz = 0;
                settled = true;
                settledAt = age;
            }
        }
        return impact;
    }

    /** Ticks que tarda en quedarse quieto desde su estado inicial (simula una copia). */
    public int flightTicks() {
        GiantDie c = new GiantDie(x, y, z, vx, vy, vz, half, floorY, cx, cz, wallR, maxBounces, 1L);
        for (int i = 0; i < 260 && !c.settled; i++) {
            c.step();
        }
        return c.age;
    }

    /** Dónde se detiene: {ticks de vuelo, x, y, z} (simula una copia; la trayectoria no depende de la rotación). */
    public double[] restPoint() {
        GiantDie c = new GiantDie(x, y, z, vx, vy, vz, half, floorY, cx, cz, wallR, maxBounces, 1L);
        for (int i = 0; i < 260 && !c.settled; i++) {
            c.step();
        }
        return new double[]{c.age, c.x, c.y, c.z};
    }

    /** Posición (x, z) del primer impacto, simulando una copia (sirve para avisar en el suelo antes de que caiga). */
    public double[] firstImpact() {
        GiantDie c = new GiantDie(x, y, z, vx, vy, vz, half, floorY, cx, cz, wallR, 0, 1L);
        for (int i = 0; i < 200 && !c.settled; i++) {
            c.step();
        }
        return new double[]{c.x, c.z, c.age};
    }
}
