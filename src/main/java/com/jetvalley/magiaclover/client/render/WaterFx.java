package com.jetvalley.magiaclover.client.render;

import com.jetvalley.magiaclover.MagiaClover;
import com.jetvalley.magiaclover.network.GambitFxPacket;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.renderer.MultiBufferSource;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

/** Efectos del libro de Agua: el Dragón de Tormenta Marina (imagen generada con Tripo 3D, siempre de cara a la cámara). */
public final class WaterFx {
    private static final ResourceLocation DRAGON = new ResourceLocation(MagiaClover.MODID, "textures/fx/dragon_agua.png");
    private static final float ASPECT = 523f / 545f;

    private static final class Dragon {
        Vec3 c;          // centro (x, suelo, z)
        int age;
        int life;
        boolean big;
    }

    private static final List<Dragon> LIST = new ArrayList<>();

    public static void spawn(GambitFxPacket p) {
        Dragon d = new Dragon();
        d.c = new Vec3(p.x, p.y, p.z);
        d.life = Math.max(20, p.life);
        d.big = p.extra == 1;
        LIST.add(d);
    }

    public static void clear() {
        LIST.clear();
    }

    /** Misma trayectoria que el servidor (WaterSpells.dragon). */
    static Vec3 head(Dragon d, double k) {
        double prog = Mth.clamp(k / d.life, 0, 1);
        if (d.big) {
            double th = k * 0.07;
            double r = 7 + 11 * Math.sin(prog * Math.PI);
            return new Vec3(d.c.x + Math.cos(th) * r, d.c.y + 8.5 + 3.5 * Math.sin(k * 0.17), d.c.z + Math.sin(th) * r);
        }
        double th = k * 0.085;
        double r = 5 + 8 * Math.sin(prog * Math.PI);
        return new Vec3(d.c.x + Math.cos(th) * r, d.c.y + 6.5 + 3.0 * Math.sin(k * 0.19), d.c.z + Math.sin(th) * r);
    }

    public static void tick() {
        ClientLevel lv = Minecraft.getInstance().level;
        if (lv == null) {
            LIST.clear();
            return;
        }
        for (var it = LIST.iterator(); it.hasNext(); ) {
            Dragon d = it.next();
            d.age++;
            if (d.age > d.life + 16) {
                it.remove();
                continue;
            }
            Vec3 h = head(d, Math.min(d.age, d.life));
            if (d.age % 2 == 0 && d.age < d.life) {
                for (int i = 0; i < 6; i++) {
                    lv.addParticle(ParticleTypes.SPLASH, h.x + (Math.random() - 0.5) * 7, h.y + (Math.random() - 0.5) * 6, h.z + (Math.random() - 0.5) * 7, 0, 0.05, 0);
                }
                lv.addParticle(ParticleTypes.FALLING_WATER, h.x + (Math.random() - 0.5) * 6, h.y - 2, h.z + (Math.random() - 0.5) * 6, 0, 0, 0);
            }
        }
    }

    public static void render(PoseStack ps, MultiBufferSource.BufferSource buffers, Vec3 cam, float partial) {
        if (LIST.isEmpty()) {
            return;
        }
        Matrix4f m = ps.last().pose();
        for (Dragon d : LIST) {
            float t = d.age + partial;
            float fade = Mth.clamp(t / 12f, 0f, 1f) * Mth.clamp((d.life + 16 - t) / 16f, 0f, 1f);
            // tres copias: la principal y dos ecos que la siguen
            for (int e = 2; e >= 0; e--) {
                double k = Math.max(0, Math.min(t, d.life) - e * 7);
                Vec3 p = head(d, k);
                Vec3 v = head(d, k + 1).subtract(head(d, k - 1));
                Vec3 look = p.subtract(cam).normalize();
                Vec3 right = look.cross(new Vec3(0, 1, 0));
                if (right.lengthSqr() < 1e-4) {
                    continue;
                }
                right = right.normalize();
                Vec3 up = right.cross(look).normalize();
                boolean flip = v.dot(right) < 0;
                float w = (e == 0 ? 9.5f : 8.2f - e * 0.6f) * (d.big ? 1.55f : 1f);
                float h = w * ASPECT;
                double dist = p.distanceTo(cam);
                float near = (float) Mth.clamp((dist - w * 0.55) / (w * 0.6), 0, 1);
                int a = (int) (255 * fade * near * (e == 0 ? 0.95f : 0.30f - e * 0.07f));
                if (a <= 2) {
                    continue;
                }
                float u0 = flip ? 1f : 0f;
                float u1 = flip ? 0f : 1f;
                Vec3 r = right.scale(w);
                Vec3 u = up.scale(h);
                // la imagen tiene el hueco de la cola abajo: se baja un poco para centrar el cuerpo
                Vec3 c = p.add(up.scale(-h * 0.05));
                VertexConsumer vc = buffers.getBuffer(FxRenderTypes.translucent(DRAGON));
                GambitFx.quad(vc, m, cam, c.subtract(r).subtract(u), c.add(r).subtract(u), c.add(r).add(u), c.subtract(r).add(u), u0, 0f, u1, 1f, d.big ? 190 : 255, d.big ? 255 : 255, 255, a);
                if (e == 0) {
                    VertexConsumer vg = buffers.getBuffer(FxRenderTypes.additive(DRAGON));
                    Vec3 r2 = r.scale(1.05);
                    Vec3 u2 = u.scale(1.05);
                    GambitFx.quad(vg, m, cam, c.subtract(r2).subtract(u2), c.add(r2).subtract(u2), c.add(r2).add(u2), c.subtract(r2).add(u2), u0, 0f, u1, 1f, d.big ? 90 : 120, d.big ? 255 : 200, 255, (int) (a * (d.big ? 0.7f : 0.45f)));
                }
            }
        }
    }

    private WaterFx() {
    }
}
