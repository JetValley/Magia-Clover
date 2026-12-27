package com.jetvalley.magiaclover.client;

import com.jetvalley.magiaclover.entity.BroomEntity;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import org.joml.Vector3f;

/** Estelas cosméticas de la escoba (solo de tienda). Se llaman en el cliente, detrás de la paja. */
public final class BroomTrails {
    private BroomTrails() {
    }

    private static DustParticleOptions dust(float r, float g, float b, float size) {
        return new DustParticleOptions(new Vector3f(r, g, b), size);
    }

    /** Color del arcoíris (h en 0..1). */
    private static Vector3f hue(float h) {
        float r = Mth.clamp(Math.abs(h * 6f - 3f) - 1f, 0f, 1f);
        float g = Mth.clamp(2f - Math.abs(h * 6f - 2f), 0f, 1f);
        float b = Mth.clamp(2f - Math.abs(h * 6f - 4f), 0f, 1f);
        return new Vector3f(r, g, b);
    }

    public static void spawn(BroomEntity e, int id, double x, double y, double z, double yaw, double speed) {
        Level lv = e.level();
        var r = lv.random;
        double fx = -Math.sin(yaw);
        double fz = Math.cos(yaw);
        double lx = Math.cos(yaw);
        double lz = Math.sin(yaw);
        float fast = (float) Mth.clamp(speed / 0.5, 0.0, 1.6);
        int t = e.tickCount;
        switch (id) {
            case 1 -> { // corazones
                if (r.nextInt(3) == 0) {
                    lv.addParticle(ParticleTypes.HEART, x + r.nextGaussian() * 0.25, y + 0.1 + r.nextDouble() * 0.3, z + r.nextGaussian() * 0.25, 0, 0.02, 0);
                }
                int n = 2 + (int) (fast * 3);
                for (int i = 0; i < n; i++) {
                    float k = r.nextFloat();
                    lv.addParticle(dust(1f, 0.38f + 0.3f * k, 0.66f + 0.2f * k, 1.15f), x + r.nextGaussian() * 0.12 - fx * i * 0.18, y + r.nextGaussian() * 0.08, z + r.nextGaussian() * 0.12 - fz * i * 0.18, 0, 0.01, 0);
                }
                if (fast > 0.8f && r.nextInt(2) == 0) {
                    lv.addParticle(ParticleTypes.GLOW, x, y, z, r.nextGaussian() * 0.03, 0.03, r.nextGaussian() * 0.03);
                }
            }
            case 2 -> { // estrellas
                int n = 2 + (int) (fast * 3);
                for (int i = 0; i < n; i++) {
                    lv.addParticle(ParticleTypes.END_ROD, x + r.nextGaussian() * 0.14 - fx * i * 0.2, y + r.nextGaussian() * 0.1, z + r.nextGaussian() * 0.14 - fz * i * 0.2,
                            r.nextGaussian() * 0.01, -0.01 + r.nextGaussian() * 0.01, r.nextGaussian() * 0.01);
                }
                lv.addParticle(dust(1f, 0.82f, 0.25f, 1.3f), x + r.nextGaussian() * 0.1, y + r.nextGaussian() * 0.1, z + r.nextGaussian() * 0.1, 0, 0, 0);
                if (r.nextInt(4) == 0) {
                    lv.addParticle(ParticleTypes.WAX_ON, x + r.nextGaussian() * 0.2, y + r.nextGaussian() * 0.12, z + r.nextGaussian() * 0.2, 0, 0, 0);
                }
            }
            case 3 -> { // llama de almas
                int n = 2 + (int) (fast * 3);
                for (int i = 0; i < n; i++) {
                    lv.addParticle(ParticleTypes.SOUL_FIRE_FLAME, x + r.nextGaussian() * 0.1 - fx * i * 0.15, y + r.nextGaussian() * 0.07, z + r.nextGaussian() * 0.1 - fz * i * 0.15,
                            -fx * 0.02, 0.01, -fz * 0.02);
                }
                if (r.nextInt(3) == 0) {
                    lv.addParticle(ParticleTypes.SOUL, x + r.nextGaussian() * 0.2, y + 0.1, z + r.nextGaussian() * 0.2, 0, 0.03, 0);
                }
            }
            case 4 -> { // arcoíris: cinta plana de siete franjas que se queda flotando
                float base = (t * 0.01f) % 1f;
                int steps = 2 + (fast > 0.6f ? 1 : 0);
                for (int band = 0; band < 7; band++) {
                    Vector3f c = hue(band / 7f * 0.82f);
                    double off = (band - 3) * 0.1;
                    for (int j = 0; j < steps; j++) {
                        lv.addParticle(dust(c.x, c.y, c.z, 0.95f), x - fx * j * 0.2 + lx * off, y + 0.02, z - fz * j * 0.2 + lz * off, 0, 0, 0);
                    }
                }
                if (r.nextInt(3) == 0) {
                    Vector3f c = hue(base);
                    lv.addParticle(dust(c.x, c.y, c.z, 0.7f), x + r.nextGaussian() * 0.3, y + r.nextGaussian() * 0.15, z + r.nextGaussian() * 0.3, 0, 0.01, 0);
                }
            }
            case 5 -> { // notas
                if (r.nextInt(2) == 0) {
                    lv.addParticle(ParticleTypes.NOTE, x + r.nextGaussian() * 0.25, y + 0.2 + r.nextDouble() * 0.3, z + r.nextGaussian() * 0.25, r.nextInt(24) / 24.0, 0, 0);
                }
                if (r.nextInt(3) == 0) {
                    lv.addParticle(dust(0.72f, 0.89f, 0.42f, 1f), x + r.nextGaussian() * 0.15, y + r.nextGaussian() * 0.1, z + r.nextGaussian() * 0.15, 0, 0.02, 0);
                }
            }
            case 6 -> { // escarcha
                int n = 2 + (int) (fast * 3);
                for (int i = 0; i < n; i++) {
                    lv.addParticle(ParticleTypes.SNOWFLAKE, x + r.nextGaussian() * 0.18 - fx * i * 0.2, y + r.nextGaussian() * 0.12, z + r.nextGaussian() * 0.18 - fz * i * 0.2,
                            r.nextGaussian() * 0.015, -0.01, r.nextGaussian() * 0.015);
                }
                lv.addParticle(dust(0.72f, 0.92f, 1f, 1.1f), x + r.nextGaussian() * 0.12, y + r.nextGaussian() * 0.08, z + r.nextGaussian() * 0.12, 0, 0, 0);
                if (r.nextInt(5) == 0) {
                    lv.addParticle(ParticleTypes.CLOUD, x, y, z, -fx * 0.03, 0.01, -fz * 0.03);
                }
            }
            default -> {
            }
        }
    }

    /** Partículas propias de cada estilo de escoba (si no llevas una estela elegida). */
    public static void styleFx(BroomEntity e, int style, double x, double y, double z, double yaw, double speed) {
        Level lv = e.level();
        var r = lv.random;
        double fx = -Math.sin(yaw);
        double fz = Math.cos(yaw);
        double lx = Math.cos(yaw);
        double lz = Math.sin(yaw);
        float fast = (float) Mth.clamp(speed / 0.5, 0.0, 1.6);
        switch (style) {
            case 1 -> {
                if (r.nextInt(5) == 0) {
                    lv.addParticle(ParticleTypes.HEART, x + r.nextGaussian() * 0.2, y + 0.1 + r.nextDouble() * 0.2, z + r.nextGaussian() * 0.2, 0, 0.02, 0);
                }
                lv.addParticle(dust(1f, 0.6f, 0.82f, 1.0f), x + r.nextGaussian() * 0.12, y + r.nextGaussian() * 0.08, z + r.nextGaussian() * 0.12, 0, 0.01, 0);
            }
            case 2 -> {
                // dos escapes: llamitas azules, chispas y un hilo de humo
                for (int sd = -1; sd <= 1; sd += 2) {
                    double ex = x + lx * sd * 0.11;
                    double ez = z + lz * sd * 0.11;
                    lv.addParticle(ParticleTypes.SOUL_FIRE_FLAME, ex, y - 0.05, ez, -fx * 0.06, 0.0, -fz * 0.06);
                    if (fast > 0.5f || r.nextInt(2) == 0) {
                        lv.addParticle(dust(0.3f, 0.9f, 1f, 0.9f), ex - fx * 0.1, y - 0.04, ez - fz * 0.1, 0, 0, 0);
                    }
                    if (r.nextInt(4) == 0) {
                        lv.addParticle(ParticleTypes.ELECTRIC_SPARK, ex, y - 0.02, ez, -fx * 0.12 + r.nextGaussian() * 0.05, r.nextGaussian() * 0.05, -fz * 0.12 + r.nextGaussian() * 0.05);
                    }
                    if (r.nextInt(6) == 0) {
                        lv.addParticle(ParticleTypes.SMOKE, ex, y, ez, -fx * 0.03, 0.01, -fz * 0.03);
                    }
                }
            }
            case 3 -> {
                lv.addParticle(ParticleTypes.SOUL_FIRE_FLAME, x + r.nextGaussian() * 0.12, y + 0.1 + r.nextDouble() * 0.2, z + r.nextGaussian() * 0.12, 0, 0.03, 0);
                if (r.nextInt(5) == 0) {
                    lv.addParticle(ParticleTypes.SOUL, x + r.nextGaussian() * 0.2, y, z + r.nextGaussian() * 0.2, -fx * 0.02, 0.03, -fz * 0.02);
                }
                if (r.nextInt(6) == 0) {
                    lv.addParticle(dust(0.5f, 1f, 0.6f, 0.9f), x + r.nextGaussian() * 0.2, y + 0.1, z + r.nextGaussian() * 0.2, 0, 0.02, 0);
                }
            }
            case 4 -> {
                lv.addParticle(ParticleTypes.SNOWFLAKE, x + r.nextGaussian() * 0.15, y + r.nextGaussian() * 0.1, z + r.nextGaussian() * 0.15, r.nextGaussian() * 0.01, -0.01, r.nextGaussian() * 0.01);
                if (r.nextInt(2) == 0) {
                    lv.addParticle(dust(0.7f, 0.92f, 1f, 1.0f), x + r.nextGaussian() * 0.12, y + r.nextGaussian() * 0.08, z + r.nextGaussian() * 0.12, 0, 0, 0);
                }
            }
            case 5 -> {
                if (r.nextInt(2) == 0) {
                    lv.addParticle(dust(1f, 0.8f, 0.25f, 1.1f), x + r.nextGaussian() * 0.12, y + r.nextGaussian() * 0.1, z + r.nextGaussian() * 0.12, 0, 0.01, 0);
                }
                if (r.nextInt(5) == 0) {
                    lv.addParticle(ParticleTypes.WAX_ON, x + r.nextGaussian() * 0.2, y + r.nextGaussian() * 0.12, z + r.nextGaussian() * 0.2, 0, 0, 0);
                }
                if (r.nextInt(4) == 0) {
                    lv.addParticle(ParticleTypes.END_ROD, x + r.nextGaussian() * 0.15, y + r.nextGaussian() * 0.1, z + r.nextGaussian() * 0.15, 0, -0.01, 0);
                }
            }
            default -> {
            }
        }
    }
}
