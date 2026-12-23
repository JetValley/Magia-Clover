package com.jetvalley.magiaclover.client.render;

import com.jetvalley.magiaclover.MagiaClover;
import com.jetvalley.magiaclover.network.ShinFxPacket;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

/** Efectos de los jefes de Shinjuku: orbes, rayo del espíritu, meteorito, nova, anillos de aviso, amanecer y destello. */
public final class ShinFx {
    private static final ResourceLocation GLOW = new ResourceLocation(MagiaClover.MODID, "textures/fx/king_glow.png");
    private static final ResourceLocation SOLID = new ResourceLocation(MagiaClover.MODID, "textures/fx/king_solid.png");

    private static final int[][] PAL = {
            {90, 255, 170},   // 0 verde espíritu
            {255, 140, 40},   // 1 brasa
            {255, 80, 40},    // 2 rojo
            {110, 220, 255},  // 3 cian
            {255, 190, 60},   // 4 ámbar
            {255, 240, 200},  // 5 oro blanco
            {170, 110, 255},  // 6 violeta
            {190, 240, 255},  // 7 blanco lunar
    };

    private static final class Fx {
        int kind;
        Vec3 pos, dir;
        float a, b;
        int life, age, extra;
    }

    private static final List<Fx> LIST = new ArrayList<>();
    private static int clock;
    private static int flashStart = -1000, flashLife, flashColor;
    private static boolean dawnOn;
    private static int dawnStart = -1000, dawnEndAt = -1000;
    private static int cineStart = -1000, cineLife, cineType;
    private static int shakeStart = -1000, shakeLife;
    private static float shakeAmp;

    public static void spawn(ShinFxPacket p) {
        switch (p.kind) {
            case ShinFxPacket.FLASH -> {
                flashStart = clock;
                flashLife = Math.max(1, p.life);
                flashColor = p.extra;
            }
            case ShinFxPacket.CINE -> {
                cineStart = clock;
                cineLife = Math.max(1, p.life);
                cineType = p.extra;
            }
            case ShinFxPacket.SHAKE -> {
                shakeStart = clock;
                shakeLife = Math.max(1, p.life);
                shakeAmp = p.a;
            }
            case ShinFxPacket.DAWN -> {
                dawnOn = true;
                dawnStart = clock;
            }
            case ShinFxPacket.DAWN_END -> {
                if (dawnOn) {
                    dawnOn = false;
                    dawnEndAt = clock;
                }
            }
            default -> {
                Fx f = new Fx();
                f.kind = p.kind;
                f.pos = new Vec3(p.x, p.y, p.z);
                f.dir = new Vec3(p.dx, p.dy, p.dz);
                f.a = p.a;
                f.b = p.b;
                f.life = Math.max(1, p.life);
                f.extra = p.extra;
                LIST.add(f);
            }
        }
    }

    public static void tick() {
        clock++;
        if (Minecraft.getInstance().level == null) {
            LIST.clear();
            return;
        }
        for (int i = LIST.size() - 1; i >= 0; i--) {
            Fx f = LIST.get(i);
            if (++f.age >= f.life) {
                LIST.remove(i);
            }
        }
        if (dawnOn && clock - dawnStart > 700) {
            dawnOn = false;
            dawnEndAt = clock;
        }
    }

    public static void clear() {
        LIST.clear();
        dawnOn = false;
        dawnEndAt = -1000;
        flashStart = -1000;
        cineStart = -1000;
        shakeStart = -1000;
    }

    /** Temblor de cámara (jefe final). */
    public static float shake(Vec3 cam) {
        float k = clock - shakeStart;
        if (k < 0 || k >= shakeLife) {
            return 0f;
        }
        return shakeAmp * (1f - k / shakeLife);
    }

    private static int[] col(int i) {
        return PAL[Math.floorMod(i, PAL.length)];
    }

    // ------------------------------------------------------------------ dibujo
    private static void v(VertexConsumer vc, Matrix4f m, Vec3 p, Vec3 cam, float u, float w, int r, int g, int b, int a) {
        vc.vertex(m, (float) (p.x - cam.x), (float) (p.y - cam.y), (float) (p.z - cam.z)).color(r, g, b, Mth.clamp(a, 0, 255)).uv(u, w).endVertex();
    }

    private static void quad(VertexConsumer vc, Matrix4f m, Vec3 cam, Vec3 p0, Vec3 p1, Vec3 p2, Vec3 p3, int[] c, int a0, int a1) {
        v(vc, m, p0, cam, 0.5f, 0.5f, c[0], c[1], c[2], a0);
        v(vc, m, p1, cam, 0.5f, 0.5f, c[0], c[1], c[2], a0);
        v(vc, m, p2, cam, 0.5f, 0.5f, c[0], c[1], c[2], a1);
        v(vc, m, p3, cam, 0.5f, 0.5f, c[0], c[1], c[2], a1);
    }

    private static void billboard(VertexConsumer vc, Matrix4f m, Vec3 cam, Vec3 c, double size, int[] col, int a) {
        Vec3 f = cam.subtract(c).normalize();
        Vec3 up = Math.abs(f.y) > 0.95 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 r = f.cross(up).normalize().scale(size);
        Vec3 u = f.cross(r).normalize().scale(size);
        v(vc, m, c.subtract(r).subtract(u), cam, 0f, 0f, col[0], col[1], col[2], a);
        v(vc, m, c.add(r).subtract(u), cam, 1f, 0f, col[0], col[1], col[2], a);
        v(vc, m, c.add(r).add(u), cam, 1f, 1f, col[0], col[1], col[2], a);
        v(vc, m, c.subtract(r).add(u), cam, 0f, 1f, col[0], col[1], col[2], a);
    }

    private static void sphere(VertexConsumer vc, Matrix4f m, Vec3 cam, Vec3 c, double rad, int[] col, int al, int seg, int rings) {
        for (int i = 0; i < rings; i++) {
            double a0 = Math.PI * i / rings - Math.PI / 2, a1 = Math.PI * (i + 1) / rings - Math.PI / 2;
            for (int j = 0; j < seg; j++) {
                double b0 = 2 * Math.PI * j / seg, b1 = 2 * Math.PI * (j + 1) / seg;
                Vec3 p00 = c.add(Math.cos(a0) * Math.cos(b0) * rad, Math.sin(a0) * rad, Math.cos(a0) * Math.sin(b0) * rad);
                Vec3 p01 = c.add(Math.cos(a0) * Math.cos(b1) * rad, Math.sin(a0) * rad, Math.cos(a0) * Math.sin(b1) * rad);
                Vec3 p11 = c.add(Math.cos(a1) * Math.cos(b1) * rad, Math.sin(a1) * rad, Math.cos(a1) * Math.sin(b1) * rad);
                Vec3 p10 = c.add(Math.cos(a1) * Math.cos(b0) * rad, Math.sin(a1) * rad, Math.cos(a1) * Math.sin(b0) * rad);
                quad(vc, m, cam, p00, p01, p11, p10, col, al, al);
            }
        }
    }

    /** Orbe luminoso: capas de esferas aditivas y un halo. */
    private static void orb(MultiBufferSource.BufferSource buf, Matrix4f m, Vec3 cam, Vec3 c, double r, int[] col, float alpha) {
        VertexConsumer vs = buf.getBuffer(FxRenderTypes.additive(SOLID));
        int seg = r > 3 ? 20 : 14, rings = r > 3 ? 12 : 8;
        sphere(vs, m, cam, c, r * 1.25, col, (int) (36 * alpha), seg, rings);
        sphere(vs, m, cam, c, r, col, (int) (90 * alpha), seg, rings);
        sphere(vs, m, cam, c, r * 0.62, new int[]{255, 255, 255}, (int) (80 * alpha), 12, 8);
        VertexConsumer vg = buf.getBuffer(FxRenderTypes.additive(GLOW));
        billboard(vg, m, cam, c, r * 3.6, col, (int) (130 * alpha));
    }

    private static void ring(VertexConsumer vc, Matrix4f m, Vec3 cam, Vec3 c, double rad, double w, int[] col, int al) {
        int seg = 48;
        for (int j = 0; j < seg; j++) {
            double b0 = 2 * Math.PI * j / seg, b1 = 2 * Math.PI * (j + 1) / seg;
            Vec3 a0 = c.add(Math.cos(b0) * (rad - w), 0, Math.sin(b0) * (rad - w));
            Vec3 a1 = c.add(Math.cos(b0) * (rad + w), 0, Math.sin(b0) * (rad + w));
            Vec3 a2 = c.add(Math.cos(b1) * (rad + w), 0, Math.sin(b1) * (rad + w));
            Vec3 a3 = c.add(Math.cos(b1) * (rad - w), 0, Math.sin(b1) * (rad - w));
            quad(vc, m, cam, a0, a1, a2, a3, col, al, al);
        }
    }

    private static void disc(VertexConsumer vc, Matrix4f m, Vec3 cam, Vec3 c, double rad, int[] col, int al) {
        int seg = 40;
        for (int j = 0; j < seg; j++) {
            double b0 = 2 * Math.PI * j / seg, b1 = 2 * Math.PI * (j + 1) / seg;
            Vec3 a1 = c.add(Math.cos(b0) * rad, 0, Math.sin(b0) * rad);
            Vec3 a2 = c.add(Math.cos(b1) * rad, 0, Math.sin(b1) * rad);
            quad(vc, m, cam, c, c, a2, a1, col, al, al / 3);
        }
    }

    private static float fade(float t, float life) {
        return 1f - Mth.clamp((t - life * 0.75f) / (life * 0.25f), 0f, 1f);
    }

    public static void render(PoseStack ps, MultiBufferSource.BufferSource buf, Vec3 cam, float partial) {
        boolean dawn = dawnOn || clock - dawnEndAt < 10;
        if (LIST.isEmpty() && !dawn) {
            return;
        }
        ps.pushPose();
        Matrix4f m = ps.last().pose();
        if (dawn) {
            sun(buf, m, cam, partial);
        }
        for (Fx f : new ArrayList<>(LIST)) {
            float t = f.age + partial;
            float life = f.life;
            switch (f.kind) {
                case ShinFxPacket.ORB -> {
                    Vec3 c = f.pos.add(f.dir.scale(t));
                    float k = Mth.clamp(t / life, 0, 1);
                    double r = Mth.lerp(k, f.a, f.b);
                    float al = f.dir.lengthSqr() > 0.0001 ? (t < 2 ? t / 2 : 1f) : (f.a < f.b ? 1f : fade(t, life));
                    orb(buf, m, cam, c, r * (1 + 0.06 * Math.sin(t * 1.3)), col(f.extra), al);
                }
                case ShinFxPacket.AURA -> {
                    VertexConsumer vs = buf.getBuffer(FxRenderTypes.additive(SOLID));
                    float al = Math.min(1f, t / 3f) * fade(t, life);
                    double r = f.a * (1 + 0.03 * Math.sin(t * 0.9));
                    sphere(vs, m, cam, f.pos, r, col(f.extra), (int) (26 * al), 18, 10);
                    sphere(vs, m, cam, f.pos, r * 0.96, col(f.extra), (int) (14 * al), 18, 10);
                }
                case ShinFxPacket.BURST -> {
                    VertexConsumer vs = buf.getBuffer(FxRenderTypes.additive(SOLID));
                    float k = Mth.clamp(t / life, 0, 1);
                    double r = Mth.lerp(1 - (1 - k) * (1 - k), f.a, f.b);
                    int al = (int) (120 * (1 - k));
                    int seg = f.b > 20 ? 28 : 18, rings = f.b > 20 ? 16 : 10;
                    sphere(vs, m, cam, f.pos, r, col(f.extra), al, seg, rings);
                    sphere(vs, m, cam, f.pos, r * 0.8, new int[]{255, 255, 255}, al / 2, seg, rings);
                }
                case ShinFxPacket.RING -> {
                    VertexConsumer vs = buf.getBuffer(FxRenderTypes.additive(SOLID));
                    boolean warn = f.a == f.b;
                    float k = Mth.clamp(t / life, 0, 1);
                    double rad = warn ? f.a * (1 - k * 0.15) : f.a;
                    int al = warn ? (int) (70 + 60 * Math.sin(t * 0.6)) : (int) (160 * (1 - k));
                    int[] c = col(f.extra);
                    if (warn) {
                        ring(vs, m, cam, f.pos, rad, 0.16, c, Math.min(255, al + 80));
                        ring(vs, m, cam, f.pos, rad * k * 0.9, 0.1, c, al);
                        disc(vs, m, cam, f.pos.add(0, 0.02, 0), rad, c, 30);
                    } else {
                        ring(vs, m, cam, f.pos, f.a * (0.2 + 0.8 * k), 0.5, c, al);
                    }
                }
                case ShinFxPacket.AIMLINE -> {
                    VertexConsumer vs = buf.getBuffer(FxRenderTypes.additive(SOLID));
                    Vec3 d = f.dir.normalize();
                    Vec3 side = new Vec3(-d.z, 0, d.x).scale(f.b);
                    Vec3 e = f.pos.add(d.scale(f.a));
                    int[] c = col(f.extra);
                    int al = (int) (38 + 26 * Math.sin(t * 0.5) + 50 * (t / life));
                    quad(vs, m, cam, f.pos.subtract(side), f.pos.add(side), e.add(side), e.subtract(side), c, al, al);
                    Vec3 s2 = side.scale(0.06);
                    quad(vs, m, cam, f.pos.subtract(side).subtract(s2), f.pos.subtract(side).add(s2), e.subtract(side).add(s2), e.subtract(side).subtract(s2), c, 200, 200);
                    quad(vs, m, cam, f.pos.add(side).subtract(s2), f.pos.add(side).add(s2), e.add(side).add(s2), e.add(side).subtract(s2), c, 200, 200);
                }
                case ShinFxPacket.BEAM -> beam(buf, m, cam, f, t, life);
                case ShinFxPacket.METEOR -> meteor(buf, m, cam, f, t, life);
                case ShinFxPacket.CRESCENT -> crescent(buf, m, cam, f, t, life);
                case ShinFxPacket.ORBS -> orbs(buf, m, cam, f, t, life);
                case ShinFxPacket.HSLASH -> hslash(buf, m, cam, f, t, life);
                default -> {
                }
            }
        }
        ps.popPose();
    }

    private static void beam(MultiBufferSource.BufferSource buf, Matrix4f m, Vec3 cam, Fx f, float t, float life) {
        VertexConsumer vs = buf.getBuffer(FxRenderTypes.additive(SOLID));
        Vec3 d = f.dir.normalize();
        Vec3 up = Math.abs(d.y) > 0.95 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 r = d.cross(up).normalize();
        Vec3 u = d.cross(r).normalize();
        float env = Mth.clamp(t / 3f, 0, 1) * (1 - Mth.clamp((t - (life - 10)) / 10f, 0, 1));
        int[] c = col(f.extra);
        int sides = 12;
        int segs = (int) Math.ceil(f.a / 6.0);
        double[] layers = {1.0, 0.62, 0.3};
        int[] alph = {70, 120, 255};
        for (int ly = 0; ly < layers.length; ly++) {
            double rad = f.b * layers[ly] * env * (1 + 0.05 * Math.sin(t * 2 + ly));
            int[] cc = ly == 2 ? new int[]{255, 255, 255} : c;
            for (int s = 0; s < segs; s++) {
                double z0 = s * 6.0, z1 = Math.min(f.a, (s + 1) * 6.0);
                double w0 = 1 + 0.08 * Math.sin(z0 * 0.4 - t * 1.5), w1 = 1 + 0.08 * Math.sin(z1 * 0.4 - t * 1.5);
                for (int j = 0; j < sides; j++) {
                    double a0 = 2 * Math.PI * j / sides, a1 = 2 * Math.PI * (j + 1) / sides;
                    Vec3 o0 = r.scale(Math.cos(a0)).add(u.scale(Math.sin(a0)));
                    Vec3 o1 = r.scale(Math.cos(a1)).add(u.scale(Math.sin(a1)));
                    Vec3 p0 = f.pos.add(d.scale(z0)).add(o0.scale(rad * w0));
                    Vec3 p1 = f.pos.add(d.scale(z0)).add(o1.scale(rad * w0));
                    Vec3 p2 = f.pos.add(d.scale(z1)).add(o1.scale(rad * w1));
                    Vec3 p3 = f.pos.add(d.scale(z1)).add(o0.scale(rad * w1));
                    quad(vs, m, cam, p0, p1, p2, p3, cc, alph[ly], alph[ly]);
                }
            }
        }
        orb(buf, m, cam, f.pos, f.b * 1.5 * env, c, env);
        VertexConsumer vg = buf.getBuffer(FxRenderTypes.additive(GLOW));
        for (int i = 0; i < 6; i++) {
            Vec3 p = f.pos.add(d.scale(10 + i * 24 + (t * 8) % 24));
            if (p.subtract(f.pos).length() < f.a) {
                billboard(vg, m, cam, p, f.b * 2.4, c, (int) (70 * env));
            }
        }
    }

    private static void meteor(MultiBufferSource.BufferSource buf, Matrix4f m, Vec3 cam, Fx f, float t, float life) {
        VertexConsumer vs = buf.getBuffer(FxRenderTypes.additive(SOLID));
        float k = Mth.clamp(t / life, 0, 1);
        int[] orange = col(1), red = col(2);
        // zona de impacto en el suelo
        double zr = f.b * (0.7 + 0.3 * k);
        disc(vs, m, cam, f.pos.add(0, 0.05, 0), zr, red, (int) (16 + 20 * k));
        ring(vs, m, cam, f.pos.add(0, 0.06, 0), f.b, 0.5, orange, (int) (90 + 60 * Math.sin(t * 0.5)));
        // cuerpo
        double h = f.a * (1 - k * k);
        Vec3 c = f.pos.add(f.dir.scale(1 - k)).add(0, h, 0);
        double r = 6.5;
        orb(buf, m, cam, c, r, orange, 1f);
        sphere(vs, m, cam, c, r * 1.7, red, 40, 18, 10);
        // estela
        Vec3 back = f.dir.scale(0.12).add(0, 1, 0).normalize();
        for (int i = 1; i <= 9; i++) {
            Vec3 p = c.add(back.scale(i * 5.5));
            sphere(vs, m, cam, p, r * (1 - i * 0.08), i % 2 == 0 ? orange : red, 34 - i * 3, 12, 8);
        }
        VertexConsumer vg = buf.getBuffer(FxRenderTypes.additive(GLOW));
        billboard(vg, m, cam, c, r * 6, orange, 70);
    }

    private static void crescent(MultiBufferSource.BufferSource buf, Matrix4f m, Vec3 cam, Fx f, float t, float life) {
        VertexConsumer vs = buf.getBuffer(FxRenderTypes.additive(SOLID));
        Vec3 c = f.pos.add(f.dir.scale(t));
        Vec3 d = f.dir.lengthSqr() > 0.001 ? f.dir.normalize() : new Vec3(0, 0, 1);
        Vec3 side = new Vec3(-d.z, 0, d.x);
        int var = (int) f.b;
        Vec3 up = new Vec3(0, 1, 0);
        double tilt = var == 1 ? 0.7 : var == 2 ? -0.7 : var == 3 ? 0.0 : 0.35;
        Vec3 sx = side.scale(Math.cos(tilt)).add(up.scale(Math.sin(tilt)));
        float al = fade(t, life) * Mth.clamp(t / 2f, 0, 1);
        int[] cc = col(f.extra);
        int n = 14;
        double R = f.a;
        for (int i = 0; i < n; i++) {
            double a0 = -1.1 + 2.2 * i / n, a1 = -1.1 + 2.2 * (i + 1) / n;
            double th0 = 0.28 * Math.cos(a0 * 1.4), th1 = 0.28 * Math.cos(a1 * 1.4);
            Vec3 o0 = c.add(sx.scale(Math.sin(a0) * R)).add(d.scale(Math.cos(a0) * R * 0.6 - R * 0.6));
            Vec3 o1 = c.add(sx.scale(Math.sin(a1) * R)).add(d.scale(Math.cos(a1) * R * 0.6 - R * 0.6));
            Vec3 i0 = o0.add(d.scale(-th0 * 1.2));
            Vec3 i1 = o1.add(d.scale(-th1 * 1.2));
            quad(vs, m, cam, o0, o1, i1, i0, cc, (int) (230 * al), (int) (230 * al));
            Vec3 w0 = o0.add(d.scale(th0 * 2)), w1 = o1.add(d.scale(th1 * 2));
            quad(vs, m, cam, o0, o1, w1, w0, new int[]{255, 255, 255}, (int) (255 * al), 0);
        }
    }

    /** Aurelio: dos orbes (ámbar y cian) que giran, suben y se acercan hasta fundirse en una nova blanca y dorada. */
    private static void orbs(MultiBufferSource.BufferSource buf, Matrix4f m, Vec3 cam, Fx f, float t, float life) {
        int orbit = f.extra;
        double endY = f.a;
        VertexConsumer vs = buf.getBuffer(FxRenderTypes.additive(SOLID));
        if (t < orbit) {
            double k = t / orbit;
            double e = Math.pow(k, 1.4);
            double R = Mth.lerp(e, 10.0, 1.4);
            double th = t * 0.12 * (1 + 2.2 * e);
            double cy = f.pos.y + Mth.lerp(e, 1.5, 8.0);
            double r = Mth.lerp(e, 1.1, 2.6);
            Vec3 c0 = new Vec3(f.pos.x, cy, f.pos.z);
            for (int i = 0; i < 2; i++) {
                double a = th + i * Math.PI;
                Vec3 p = c0.add(Math.cos(a) * R, Math.sin(t * 0.07 + i * 3) * 0.8, Math.sin(a) * R);
                int[] cc = col(i == 0 ? 4 : 3);
                orb(buf, m, cam, p, r, cc, 1f);
                for (int s = 1; s <= 8; s++) {
                    double ap = a - s * 0.14 * (1 + 2.2 * e);
                    Vec3 pp = c0.add(Math.cos(ap) * (R + s * 0.2), 0, Math.sin(ap) * (R + s * 0.2));
                    sphere(vs, m, cam, pp, r * (1 - s * 0.1), cc, 34 - s * 3, 8, 5);
                }
            }
        } else {
            double k = (t - orbit) / (life - orbit);
            double fy0 = f.pos.y + 8.0;
            double cy = Mth.lerp(k * k * (3 - 2 * k), fy0, endY);
            Vec3 c = new Vec3(f.pos.x, cy, f.pos.z);
            double r = Mth.lerp(k, 3.0, 9.0) * (1 + 0.04 * Math.sin(t * 1.7));
            orb(buf, m, cam, c, r, col(5), 1f);
            sphere(vs, m, cam, c, r * 1.5, col(4), (int) (24 + 30 * k), 20, 12);
            // líneas de energía que convergen
            for (int i = 0; i < 14; i++) {
                double a = i * 2 * Math.PI / 14 + t * 0.2, ph = ((t * 0.07 + i * 0.37) % 1.0);
                double rr = Mth.lerp(ph, 26, r);
                Vec3 p0 = c.add(Math.cos(a) * rr, Math.sin(a * 2.3) * rr * 0.5, Math.sin(a) * rr);
                Vec3 p1 = c.add(Math.cos(a) * (rr + 4), Math.sin(a * 2.3) * (rr + 4) * 0.5, Math.sin(a) * (rr + 4));
                Vec3 sd = new Vec3(-Math.sin(a), 0, Math.cos(a)).scale(0.25);
                quad(vs, m, cam, p0.subtract(sd), p0.add(sd), p1.add(sd), p1.subtract(sd), col(4), (int) (200 * (1 - ph)), 0);
            }
        }
    }


    /** Tajo del Horizonte: una lámina vertical de luz que cruza toda la zona; deja una grieta que se apaga despacio. */
    private static void hslash(MultiBufferSource.BufferSource buf, Matrix4f m, Vec3 cam, Fx f, float t, float life) {
        VertexConsumer vs = buf.getBuffer(FxRenderTypes.additive(SOLID));
        Vec3 d = f.dir.normalize();
        Vec3 side = new Vec3(-d.z, 0, d.x);
        double len = f.a, hgt = f.b;
        float grow = Mth.clamp(t / 4f, 0f, 1f);
        float env = 1f - Mth.clamp((t - 6f) / (life - 6f), 0f, 1f);
        int[] c = col(f.extra);
        int[] white = {255, 255, 255};
        int segs = (int) Math.ceil(len / 8.0);
        for (int s = 0; s < segs; s++) {
            double z0 = s * 8.0, z1 = Math.min(len, (s + 1) * 8.0);
            if (z0 > len * grow) {
                break;
            }
            Vec3 b0 = f.pos.add(d.scale(z0)), b1 = f.pos.add(d.scale(Math.min(z1, len * grow)));
            double w0 = 0.35 + 0.15 * Math.sin(z0 * 0.7 - t), w1 = 0.35 + 0.15 * Math.sin(z1 * 0.7 - t);
            // lámina ancha tenue (los dos lados)
            for (int ly = 0; ly < 3; ly++) {
                double off = (ly - 1) * 0.9;
                int al = (int) ((ly == 1 ? 120 : 60) * env);
                Vec3 o = side.scale(off);
                quad(vs, m, cam, b0.add(o), b1.add(o), b1.add(o).add(0, hgt, 0), b0.add(o).add(0, hgt, 0), c, al, (int) (al * 0.4));
                quad(vs, m, cam, b0.add(o).add(0, -hgt * 0.25, 0), b1.add(o).add(0, -hgt * 0.25, 0), b1.add(o), b0.add(o), c, (int) (al * 0.2), al);
            }
            // filo blanco central
            Vec3 e0 = side.scale(w0), e1 = side.scale(w1);
            quad(vs, m, cam, b0.subtract(e0).add(0, -2, 0), b1.subtract(e1).add(0, -2, 0), b1.add(e1).add(0, hgt, 0), b0.add(e0).add(0, hgt, 0), white, (int) (255 * env), (int) (200 * env));
            quad(vs, m, cam, b0.add(e0).add(0, -2, 0), b1.add(e1).add(0, -2, 0), b1.subtract(e1).add(0, hgt, 0), b0.subtract(e0).add(0, hgt, 0), white, (int) (255 * env), (int) (200 * env));
            // franja sobre el suelo
            Vec3 g0 = side.scale(2.6);
            quad(vs, m, cam, b0.subtract(g0).add(0, 0.08, 0), b1.subtract(g0).add(0, 0.08, 0), b1.add(g0).add(0, 0.08, 0), b0.add(g0).add(0, 0.08, 0), c, (int) (90 * env), (int) (90 * env));
        }
    }

    // ------------------------------------------------------------------ amanecer
    private static float dawnEnv(float partial) {
        float tt = clock + partial;
        float in = Mth.clamp((tt - dawnStart) / 60f, 0, 1);
        float out = dawnOn ? 1f : 1f - Mth.clamp((tt - dawnEndAt) / 6f, 0, 1);
        return in * out;
    }

    private static void sun(MultiBufferSource.BufferSource buf, Matrix4f m, Vec3 cam, float partial) {
        float env = dawnEnv(partial);
        if (env <= 0.01f) {
            return;
        }
        Vec3 dir = new Vec3(0.86, 0.2 + 0.1 * env, -0.46).normalize();
        double dist = 150;
        Vec3 c = cam.add(dir.scale(dist));
        VertexConsumer vg = buf.getBuffer(FxRenderTypes.additive(GLOW));
        billboard(vg, m, cam, c, 150, new int[]{255, 170, 60}, (int) (90 * env));
        billboard(vg, m, cam, c, 78, new int[]{255, 210, 110}, (int) (170 * env));
        billboard(vg, m, cam, c, 34, new int[]{255, 250, 225}, (int) (255 * env));
        // rayos de luz
        VertexConsumer vs = buf.getBuffer(FxRenderTypes.additive(SOLID));
        Vec3 fw = dir.scale(-1);
        Vec3 r = fw.cross(new Vec3(0, 1, 0)).normalize();
        Vec3 u = fw.cross(r).normalize();
        for (int i = 0; i < 22; i++) {
            double a = i * 2 * Math.PI / 22 + 0.4 * Math.sin(clock * 0.01 + i);
            double len = 90 + 60 * Math.abs(Math.sin(i * 1.7 + clock * 0.02));
            double w = 3.5 + 2.5 * Math.sin(i * 2.3);
            Vec3 d = r.scale(Math.cos(a)).add(u.scale(Math.sin(a)));
            Vec3 p0 = c.add(d.scale(20));
            Vec3 p1 = c.add(d.scale(20 + len));
            Vec3 s = fw.cross(d).normalize().scale(w);
            quad(vs, m, cam, p0.subtract(s), p0.add(s), p1.add(s.scale(0.2)), p1.subtract(s.scale(0.2)), new int[]{255, 214, 120}, (int) (70 * env), 0);
        }
        // motas de luz dorada alrededor de la cámara
        for (int i = 0; i < 26; i++) {
            double ph = (clock * 0.004 + i * 0.137) % 1.0;
            double ang = i * 2.399;
            Vec3 p = cam.add(Math.cos(ang) * (6 + (i % 5) * 4), -4 + ph * 22, Math.sin(ang) * (6 + (i % 7) * 3));
            billboard(vg, m, cam, p, 0.35 + (i % 3) * 0.1, new int[]{255, 224, 140}, (int) (170 * env));
        }
    }


    /** Escena de invocación del jefe final: 0 = oscurecer y viñeta; 1 = rayas radiales blanco/negro con parpadeo invertido. */
    private static void cine(GuiGraphics g, float t, int w, int h) {
        if (cineType == 0) {
            float k = Mth.clamp(t / 20f, 0, 1) * (1f - Mth.clamp((t - (cineLife - 20)) / 20f, 0, 1));
            g.fill(0, 0, w, h, ((int) (150 * k) << 24));
            g.fillGradient(0, 0, w, h / 3, ((int) (140 * k) << 24), 0x00000000);
            g.fillGradient(0, h - h / 3, w, h, 0x00000000, ((int) (140 * k) << 24));
            return;
        }
        boolean inv = ((int) (t / 2.5f)) % 2 == 1;
        float fadeOut = 1f - Mth.clamp((t - (cineLife - 6)) / 6f, 0, 1);
        int bg = inv ? 0xFFFFFFFF : 0xFF000000, fg = inv ? 0xFF000000 : 0xFFFFFFFF;
        if (fadeOut < 1f) {
            bg = ((int) (255 * fadeOut) << 24) | (bg & 0xFFFFFF);
            fg = ((int) (255 * fadeOut) << 24) | (fg & 0xFFFFFF);
        }
        g.fill(0, 0, w, h, bg);
        java.util.Random r = new java.util.Random(7 + (long) (t / 2.5f) * 31);
        var ps = g.pose();
        ps.pushPose();
        ps.translate(w / 2f, h / 2f, 0);
        int n = 46;
        float reach = (float) Math.hypot(w, h);
        for (int i = 0; i < n; i++) {
            float ang = (float) (r.nextDouble() * 360.0);
            float th = 0.5f + r.nextFloat() * 2.2f;
            float start = r.nextFloat() * reach * 0.12f;
            ps.pushPose();
            ps.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(ang));
            g.fill((int) start, (int) -th, (int) reach, (int) th + 1, fg);
            ps.popPose();
        }
        ps.popPose();
    }

    // ------------------------------------------------------------------ HUD
    public static void overlay(GuiGraphics g, float partial, int w, int h) {
        float env = dawnEnv(partial);
        if (env > 0.01f) {
            g.fill(0, 0, w, h, ((int) (46 * env) << 24) | 0xFFB43C);
            int e = (int) (120 * env);
            g.fillGradient(0, 0, w, h / 3, (e << 24) | 0xFFC85A, 0x00FFC85A);
            g.fillGradient(0, h - h / 5, w, h, 0x00FF9628, ((int) (70 * env) << 24) | 0xFF9628);
        }
        float ct = clock - cineStart + partial;
        if (ct >= 0 && ct < cineLife) {
            cine(g, ct, w, h);
        }
        float ft = clock - flashStart + partial;
        if (ft >= 0 && ft < flashLife) {
            float a;
            if (flashLife >= 60) {
                a = ft < flashLife * 0.6f ? 1f : 1f - (ft - flashLife * 0.6f) / (flashLife * 0.4f);   // ciega unos 2 s y se disipa
            } else {
                a = 1f - ft / flashLife;
                a *= a;
            }
            int rgb = flashColor == 1 ? 0xFFB060 : 0xFFFFFF;
            g.fill(0, 0, w, h, ((int) (255 * Mth.clamp(a, 0, 1)) << 24) | rgb);
        }
    }
}
