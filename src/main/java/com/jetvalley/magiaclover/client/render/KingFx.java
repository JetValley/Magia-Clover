package com.jetvalley.magiaclover.client.render;

import com.jetvalley.magiaclover.MagiaClover;
import com.jetvalley.magiaclover.magic.king.KingForm;
import com.jetvalley.magiaclover.magic.king.KingMath;
import com.jetvalley.magiaclover.network.KingFormPacket;
import com.jetvalley.magiaclover.network.KingFxPacket;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLivingEvent;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Efectos visuales del Rey Maldito: cortes, pared de rejilla, telaraña, bola de fuego, flecha de fuego y la Forma Heian. */
public final class KingFx {
    private static final ResourceLocation GLOW = new ResourceLocation(MagiaClover.MODID, "textures/fx/king_glow.png");
    private static final ResourceLocation SOLID = new ResourceLocation(MagiaClover.MODID, "textures/fx/king_solid.png");
    private static final ResourceLocation LINE = new ResourceLocation(MagiaClover.MODID, "textures/fx/king_line.png");
    private static final Random RNG = new Random();

    private static final class Fx {
        int kind;
        Vec3 pos;
        Vec3 dir;
        float a;
        float b;
        int life;
        int age;
        int extra;
    }

    private static final List<Fx> LIST = new ArrayList<>();

    public static void spawn(KingFxPacket p) {
        Fx f = new Fx();
        f.kind = p.kind;
        f.pos = new Vec3(p.x, p.y, p.z);
        f.dir = new Vec3(p.dx, p.dy, p.dz);
        f.a = p.a;
        f.b = p.b;
        f.life = Math.max(1, p.life);
        f.extra = p.extra;
        if (f.kind == KingFxPacket.CUTS) {
            Entity e = level() == null ? null : level().getEntity(f.extra & 0x3FFFFFFF);
            if (e != null) {
                for (int i = 0; i < 3; i++) {
                    addCutOn(e, (f.extra & 0x40000000) != 0);
                }
            }
            return;
        }
        if (f.kind == KingFxPacket.AIM) {
            for (Fx o : LIST) {
                if (o.kind == KingFxPacket.AIM && o.extra == f.extra) {
                    o.age = 0;
                    o.life = f.life;
                    return;
                }
            }
        }
        LIST.add(f);
    }

    private static ClientLevel level() {
        return Minecraft.getInstance().level;
    }

    private static void addCutOn(Entity e, boolean cal) {
        Fx f = new Fx();
        f.kind = KingFxPacket.SLASH;
        double w = e.getBbWidth() * 0.5;
        f.pos = e.position().add((RNG.nextDouble() - 0.5) * w * 2, RNG.nextDouble() * e.getBbHeight(), (RNG.nextDouble() - 0.5) * w * 2);
        f.dir = Vec3.ZERO;
        f.a = (float) (RNG.nextDouble() * Math.PI);
        f.b = 0.5f + RNG.nextFloat() * 0.9f;
        f.life = 5;
        f.extra = cal ? 1 : 0;
        LIST.add(f);
    }

    public static void form(KingFormPacket p) {
        if (p.state == 0) {
            KingForm.ACTIVE.remove(p.id);
            KingForm.CHANGING.remove(p.id);
            KingForm.AGE.remove(p.id);
        } else if (p.state == 1) {
            KingForm.CHANGING.put(p.id, 0);
            KingForm.ACTIVE.remove(p.id);
            KingForm.AGE.put(p.id, 0);
        } else {
            KingForm.CHANGING.remove(p.id);
            KingForm.ACTIVE.add(p.id);
            KingForm.AGE.putIfAbsent(p.id, 60);
        }
        ClientLevel lv = level();
        if (lv != null && lv.getPlayerByUUID(p.id) != null) {
            lv.getPlayerByUUID(p.id).refreshDimensions();
        }
    }

    public static void tick() {
        ClientLevel lv = level();
        if (lv == null) {
            LIST.clear();
            return;
        }
        for (var e : KingForm.AGE.entrySet()) {
            e.setValue(e.getValue() + 1);
        }
        for (int i = LIST.size() - 1; i >= 0; i--) {
            Fx f = LIST.get(i);
            f.age++;
            if (f.kind == KingFxPacket.ARROW) {
                Vec3 p = f.pos.add(f.dir.scale(f.age));
                lv.addParticle(ParticleTypes.FLAME, p.x, p.y, p.z, 0, 0.02, 0);
                lv.addParticle(ParticleTypes.SMOKE, p.x, p.y, p.z, 0, 0.02, 0);
            } else if (f.kind == KingFxPacket.PILLAR) {
                // brasas que suben por la columna
                for (int k = 0; k < 5; k++) {
                    double ang = lv.random.nextDouble() * Math.PI * 2;
                    double rr = f.a * (0.4 + lv.random.nextDouble() * 1.4);
                    double hh = lv.random.nextDouble() * f.b * 0.8;
                    lv.addParticle(lv.random.nextInt(3) == 0 ? ParticleTypes.LAVA : ParticleTypes.FLAME,
                            f.pos.x + Math.cos(ang) * rr, f.pos.y + hh, f.pos.z + Math.sin(ang) * rr,
                            0, 0.25 + lv.random.nextDouble() * 0.3, 0);
                }
            } else if (f.kind == KingFxPacket.SLASH && f.dir.lengthSqr() > 0.01 && f.age % 2 == 0) {
                Vec3 p = f.pos.add(f.dir.scale(f.age));
                lv.addParticle(ParticleTypes.CRIT, p.x, p.y, p.z, 0, 0, 0);
            }
            if (f.age >= f.life) {
                LIST.remove(i);
            }
        }
        // cortes pequeños sobre los enemigos atrapados en el Tajo
        // (la lluvia de cortes se renueva con cada paquete CUTS del servidor)
    }

    // ------------------------------------------------------------------ Forma Heian: escala del cuerpo
    private static float growth(Player p, float partial) {
        Integer age = KingForm.AGE.get(p.getUUID());
        if (age == null || !KingForm.any(p.getUUID())) {
            return 0f;
        }
        float t = (age + partial - 28f) / 32f;
        return Mth.clamp(t, 0f, 1f) * Mth.clamp(t, 0f, 1f) * (3 - 2 * Mth.clamp(t, 0f, 1f));
    }

    public static float growthOf(Player p, float partial) {
        return growth(p, partial);
    }

    public static void pre(RenderLivingEvent.Pre<?, ?> event) {
        if (event.getEntity() instanceof Player p && KingForm.any(p.getUUID())) {
            float g = growth(p, event.getPartialTick());
            if (g > 0.001f) {
                float k = 1f + (4f / 1.8f - 1f) * g;
                event.getPoseStack().scale(k, k, k);
            }
        }
    }

    // ------------------------------------------------------------------ dibujo
    public static void render(PoseStack ps, MultiBufferSource.BufferSource buffers, Vec3 cam, float partial) {
        if (LIST.isEmpty()) {
            return;
        }
        ps.pushPose();
        Matrix4f m = ps.last().pose();
        for (Fx f : new ArrayList<>(LIST)) {
            float t = f.age + partial;
            float life = f.life;
            switch (f.kind) {
                case KingFxPacket.SLASH -> slash(buffers, m, cam, f, t, life);
                case KingFxPacket.GRID -> grid(buffers, m, cam, f, t, life);
                case KingFxPacket.WEB -> web(buffers, m, cam, f, t, life);
                case KingFxPacket.SPHERE -> sphere(buffers, m, cam, f, t, life);
                case KingFxPacket.ARROW -> arrow(buffers, m, cam, f.pos.add(f.dir.scale(t)), f.dir, f.a > 0 ? f.a : 1f, 1f);
                case KingFxPacket.AIM -> aim(buffers, m, cam, f, partial);
                case KingFxPacket.TEMPLE -> temple(buffers, m, cam, f, t, life);
                case KingFxPacket.PILLAR -> firePillar(buffers, m, cam, f, t, life);
                default -> {
                }
            }
        }
        ps.popPose();
    }

    private static void v(VertexConsumer vc, Matrix4f m, Vec3 p, Vec3 cam, float u, float w, int r, int g, int b, int a) {
        vc.vertex(m, (float) (p.x - cam.x), (float) (p.y - cam.y), (float) (p.z - cam.z)).color(r, g, b, a).uv(u, w).endVertex();
    }

    private static void quad(VertexConsumer vc, Matrix4f m, Vec3 cam, Vec3 p0, Vec3 p1, Vec3 p2, Vec3 p3, int r, int g, int b, int a) {
        v(vc, m, p0, cam, 0.5f, 0f, r, g, b, a);
        v(vc, m, p1, cam, 0f, 0.5f, r, g, b, a);
        v(vc, m, p2, cam, 0.5f, 1f, r, g, b, a);
        v(vc, m, p3, cam, 1f, 0.5f, r, g, b, a);
    }

    private static int alpha(float t, float life) {
        float k = 1f - Mth.clamp((t - life * 0.6f) / (life * 0.4f), 0f, 1f);
        return (int) (255 * k);
    }

    private static void slash(MultiBufferSource.BufferSource buf, Matrix4f m, Vec3 cam, Fx f, float t, float life) {
        VertexConsumer vc = buf.getBuffer(FxRenderTypes.additive(GLOW));
        boolean moving = f.dir.lengthSqr() > 0.01;
        Vec3 c = moving ? f.pos.add(f.dir.scale(t)) : f.pos;
        Vec3 d = moving ? f.dir.normalize() : cam.subtract(c).normalize();
        Vec3[] fr = KingMath.frame(d, f.a);
        int al = alpha(t, life);
        float b = f.b;
        for (int k = 0; k < (moving ? 4 : 1); k++) {
            Vec3 cc = c.subtract(f.dir.scale(k * 0.55));
            int ak = al / (1 + k);
            Vec3 u = fr[0].scale(b * (1 - k * 0.08));
            boolean cal = f.extra == 1;
            Vec3 w = fr[1].scale((moving ? 0.38 : 0.12) * (cal ? 1.9 : 1.0));
            quad(vc, m, cam, cc.subtract(u), cc.add(w), cc.add(u), cc.subtract(w), 255, 240, 240, ak);
            quad(vc, m, cam, cc.subtract(u), cc.add(w.scale(cal ? 3.0 : 2.2)), cc.add(u), cc.subtract(w.scale(cal ? 3.0 : 2.2)), 220, 20, 30, cal ? ak : ak / 2);
            if (moving) {
                // segundo plano (de canto) para que el corte se vea también de lado
                Vec3 w2 = d.scale(0.9);
                quad(vc, m, cam, cc.subtract(u), cc.add(w2), cc.add(u), cc.subtract(w2), 255, 255, 255, ak / 2);
            }
        }
    }

    private static void line(VertexConsumer vc, Matrix4f m, Vec3 cam, Vec3 a, Vec3 b, Vec3 side, int al) {
        v(vc, m, a.subtract(side), cam, 0f, 0f, 255, 255, 255, al);
        v(vc, m, a.add(side), cam, 1f, 0f, 255, 255, 255, al);
        v(vc, m, b.add(side), cam, 1f, 1f, 255, 255, 255, al);
        v(vc, m, b.subtract(side), cam, 0f, 1f, 255, 255, 255, al);
    }

    private static void grid(MultiBufferSource.BufferSource buf, Matrix4f m, Vec3 cam, Fx f, float t, float life) {
        VertexConsumer vc = buf.getBuffer(FxRenderTypes.translucent(LINE));
        Vec3 c = f.pos.add(f.dir.scale(t));
        Vec3[] fr = KingMath.frame(f.dir, 0f);
        Vec3 r = fr[2];
        Vec3 up = fr[3];
        float h = f.a;
        int n = 8;
        int al = Math.min(255, alpha(t, life) + 40) * Math.min(1, (int) (t * 2 + 1)) ;
        al = Math.max(0, Math.min(255, al));
        float thick = 0.18f + h * 0.02f;
        for (int i = 0; i <= n; i++) {
            float o = -h + 2 * h * i / n;
            Vec3 s1 = up.scale(thick);
            Vec3 s2 = r.scale(thick);
            line(vc, m, cam, c.add(r.scale(-h)).add(up.scale(o)), c.add(r.scale(h)).add(up.scale(o)), s1, al);
            line(vc, m, cam, c.add(up.scale(-h)).add(r.scale(o)), c.add(up.scale(h)).add(r.scale(o)), s2, al);
        }
    }

    private static void web(MultiBufferSource.BufferSource buf, Matrix4f m, Vec3 cam, Fx f, float t, float life) {
        VertexConsumer vc = buf.getBuffer(FxRenderTypes.translucent(LINE));
        float h = f.a * Mth.clamp(t / 4f, 0.2f, 1f);
        int al = alpha(t, life);
        Vec3 x = new Vec3(1, 0, 0);
        Vec3 z = new Vec3(0, 0, 1);
        int n = 6;
        float thick = 0.16f;
        for (int i = 0; i <= n; i++) {
            float o = -h + 2 * h * i / n;
            line(vc, m, cam, f.pos.add(x.scale(-h)).add(z.scale(o)), f.pos.add(x.scale(h)).add(z.scale(o)), z.scale(thick), al);
            line(vc, m, cam, f.pos.add(z.scale(-h)).add(x.scale(o)), f.pos.add(z.scale(h)).add(x.scale(o)), x.scale(thick), al);
        }
        Vec3 d1 = new Vec3(1, 0, 1).normalize();
        Vec3 d2 = new Vec3(1, 0, -1).normalize();
        line(vc, m, cam, f.pos.add(d1.scale(-h * 1.4f)), f.pos.add(d1.scale(h * 1.4f)), d2.scale(thick), al);
        line(vc, m, cam, f.pos.add(d2.scale(-h * 1.4f)), f.pos.add(d2.scale(h * 1.4f)), d1.scale(thick), al);
    }

    /** Pilar de luz hecho de fuego: columnas anidadas con núcleo blanco, llamas que ondulan, espirales y base con ondas. */
    private static void firePillar(MultiBufferSource.BufferSource buf, Matrix4f m, Vec3 cam, Fx f, float t, float life) {
        VertexConsumer vc = buf.getBuffer(FxRenderTypes.additive(GLOW));
        float grow = Mth.clamp(t / 10f, 0f, 1f);
        float height = f.b * (1f - (1f - grow) * (1f - grow));
        float fade = 1f - Mth.clamp((t - (life - 28f)) / 28f, 0f, 1f);
        float pulse = 0.92f + 0.08f * Mth.sin(t * 0.9f);
        float[] lm = {1.0f, 0.68f, 0.42f, 0.2f};
        int[][] lc = {{255, 60, 10, 46}, {255, 130, 25, 62}, {255, 215, 120, 84}, {255, 255, 235, 120}};
        final int slices = 16;
        final int seg = 20;
        for (int L = 0; L < lm.length; L++) {
            for (int i = 0; i < slices; i++) {
                float h0 = height * i / slices;
                float h1 = height * (i + 1) / slices;
                float p0 = prof(h0, f.b) * fade;
                float p1 = prof(h1, f.b) * fade;
                float r0 = pr(f.a * lm[L], h0, t, L) * pulse;
                float r1 = pr(f.a * lm[L], h1, t, L) * pulse;
                int a0 = (int) (lc[L][3] * p0);
                int a1 = (int) (lc[L][3] * p1);
                for (int j = 0; j < seg; j++) {
                    double b0 = 2 * Math.PI * j / seg + t * 0.03 * (L + 1);
                    double b1 = 2 * Math.PI * (j + 1) / seg + t * 0.03 * (L + 1);
                    Vec3 q00 = f.pos.add(Math.cos(b0) * r0, h0, Math.sin(b0) * r0);
                    Vec3 q01 = f.pos.add(Math.cos(b1) * r0, h0, Math.sin(b1) * r0);
                    Vec3 q11 = f.pos.add(Math.cos(b1) * r1, h1, Math.sin(b1) * r1);
                    Vec3 q10 = f.pos.add(Math.cos(b0) * r1, h1, Math.sin(b0) * r1);
                    v(vc, m, q00, cam, 0.5f, 0.5f, lc[L][0], lc[L][1], lc[L][2], a0);
                    v(vc, m, q01, cam, 0.5f, 0.5f, lc[L][0], lc[L][1], lc[L][2], a0);
                    v(vc, m, q11, cam, 0.5f, 0.5f, lc[L][0], lc[L][1], lc[L][2], a1);
                    v(vc, m, q10, cam, 0.5f, 0.5f, lc[L][0], lc[L][1], lc[L][2], a1);
                }
            }
        }
        // cortinas de líneas verticales de luz (como la columna de la referencia): muchas franjas finas que se ensanchan en la base
        for (int s = 0; s < 64; s++) {
            float rnd = hash01(s * 7 + 3);
            float rnd2 = hash01(s * 13 + 5);
            double ang = (s + rnd * 0.8) * Math.PI * 2 / 64;
            float len = height * (0.55f + 0.45f * rnd2);
            float flick = 0.6f + 0.4f * Mth.sin(t * (0.5f + rnd) + s);
            float rad = f.a * (0.2f + 1.05f * rnd);
            int n = 14;
            for (int i = 0; i < n; i++) {
                float h0 = len * i / n;
                float h1 = len * (i + 1) / n;
                float p0 = prof(h0, len) * fade * flick;
                float p1 = prof(h1, len) * fade * flick;
                float r0 = bowl(rad, h0) ;
                float r1 = bowl(rad, h1);
                Vec3 c0 = f.pos.add(Math.cos(ang) * r0, h0, Math.sin(ang) * r0);
                Vec3 c1 = f.pos.add(Math.cos(ang) * r1, h1, Math.sin(ang) * r1);
                Vec3 side = new Vec3(-Math.sin(ang), 0, Math.cos(ang)).scale(0.16 + 0.14 * rnd2);
                int a0 = (int) (170 * p0);
                int a1 = (int) (170 * p1);
                v(vc, m, c0.subtract(side), cam, 0.5f, 0.5f, 255, 235, 190, a0);
                v(vc, m, c0.add(side), cam, 0.5f, 0.5f, 255, 235, 190, a0);
                v(vc, m, c1.add(side), cam, 0.5f, 0.5f, 255, 200, 110, a1);
                v(vc, m, c1.subtract(side), cam, 0.5f, 0.5f, 255, 200, 110, a1);
            }
        }
        // base: disco brillante y ondas de choque
        float baseR = f.a * (3.4f + 0.25f * Mth.sin(t * 0.7f));
        for (int j = 0; j < seg; j++) {
            double b0 = 2 * Math.PI * j / seg;
            double b1 = 2 * Math.PI * (j + 1) / seg;
            Vec3 o = f.pos.add(0, 0.15, 0);
            int ab = (int) (120 * fade);
            v(vc, m, o, cam, 0.5f, 0.5f, 255, 220, 140, ab);
            v(vc, m, o, cam, 0.5f, 0.5f, 255, 220, 140, ab);
            v(vc, m, o.add(Math.cos(b1) * baseR, 0, Math.sin(b1) * baseR), cam, 0.5f, 0.5f, 255, 80, 15, 0);
            v(vc, m, o.add(Math.cos(b0) * baseR, 0, Math.sin(b0) * baseR), cam, 0.5f, 0.5f, 255, 80, 15, 0);
        }
        for (int w = 0; w < 3; w++) {
            float tw = t - w * 6f;
            if (tw < 0 || tw > 26) {
                continue;
            }
            float rw = 2f + tw * 1.5f;
            int aw = (int) (150 * (1f - tw / 26f) * fade);
            for (int j = 0; j < seg; j++) {
                double b0 = 2 * Math.PI * j / seg;
                double b1 = 2 * Math.PI * (j + 1) / seg;
                Vec3 o = f.pos.add(0, 0.3, 0);
                v(vc, m, o.add(Math.cos(b0) * rw, 0, Math.sin(b0) * rw), cam, 0.5f, 0.5f, 255, 150, 40, aw);
                v(vc, m, o.add(Math.cos(b1) * rw, 0, Math.sin(b1) * rw), cam, 0.5f, 0.5f, 255, 150, 40, aw);
                v(vc, m, o.add(Math.cos(b1) * (rw + 4.0), 0.8, Math.sin(b1) * (rw + 4.0)), cam, 0.5f, 0.5f, 255, 60, 10, 0);
                v(vc, m, o.add(Math.cos(b0) * (rw + 4.0), 0.8, Math.sin(b0) * (rw + 4.0)), cam, 0.5f, 0.5f, 255, 60, 10, 0);
            }
        }
    }

    /** Intensidad a lo largo de la altura: muy brillante abajo, se desvanece arriba. */
    private static float prof(float h, float full) {
        float k = Mth.clamp(h / full, 0f, 1f);
        return (float) Math.pow(1f - k, 0.7) * Mth.clamp(h / 1.5f + 0.35f, 0f, 1f);
    }

    private static float hash01(int x) {
        int h = x * 73856093;
        h ^= h >>> 13;
        h *= 1274126177;
        return (h & 1023) / 1023f;
    }

    /** Perfil de cuenco: la columna se abre en la base como la onda que barre la ciudad. */
    private static float bowl(float r, float h) {
        float k = Math.max(0f, 1f - h / 12f);
        return r * (1f + 1.9f * k * k);
    }

    /** Radio con ensanche en la base y ondulación de llama. */
    private static float pr(float base, float h, float t, int seed) {
        return bowl(base, h) * (1f + 0.1f * Mth.sin(t * 0.55f + h * 0.22f + seed * 1.7f));
    }

    private static void sphere(MultiBufferSource.BufferSource buf, Matrix4f m, Vec3 cam, Fx f, float t, float life) {
        VertexConsumer vc = buf.getBuffer(FxRenderTypes.additive(GLOW));
        float k = Mth.clamp(t / (life * 0.55f), 0f, 1f);
        float rad = f.a * (1f - (1f - k) * (1f - k));
        int al = (int) (85 * (1f - Mth.clamp((t - life * 0.3f) / (life * 0.7f), 0f, 1f)));
        int seg = 16;
        int rings = 10;
        for (int i = 0; i < rings; i++) {
            double a0 = Math.PI * i / rings - Math.PI / 2;
            double a1 = Math.PI * (i + 1) / rings - Math.PI / 2;
            for (int j = 0; j < seg; j++) {
                double b0 = 2 * Math.PI * j / seg;
                double b1 = 2 * Math.PI * (j + 1) / seg;
                Vec3 p00 = f.pos.add(Math.cos(a0) * Math.cos(b0) * rad, Math.sin(a0) * rad, Math.cos(a0) * Math.sin(b0) * rad);
                Vec3 p01 = f.pos.add(Math.cos(a0) * Math.cos(b1) * rad, Math.sin(a0) * rad, Math.cos(a0) * Math.sin(b1) * rad);
                Vec3 p11 = f.pos.add(Math.cos(a1) * Math.cos(b1) * rad, Math.sin(a1) * rad, Math.cos(a1) * Math.sin(b1) * rad);
                Vec3 p10 = f.pos.add(Math.cos(a1) * Math.cos(b0) * rad, Math.sin(a1) * rad, Math.cos(a1) * Math.sin(b0) * rad);
                v(vc, m, p00, cam, 0.5f, 0.5f, 255, 120, 30, al);
                v(vc, m, p01, cam, 0.5f, 0.5f, 255, 90, 20, al);
                v(vc, m, p11, cam, 0.5f, 0.5f, 255, 90, 20, al);
                v(vc, m, p10, cam, 0.5f, 0.5f, 255, 120, 30, al);
            }
        }
    }

    private static void arrow(MultiBufferSource.BufferSource buf, Matrix4f m, Vec3 cam, Vec3 c, Vec3 dir, float size, float alphaK) {
        VertexConsumer vc = buf.getBuffer(FxRenderTypes.additive(GLOW));
        Vec3 d = dir.normalize();
        Vec3[] fr = KingMath.frame(d, 0f);
        Vec3 len = d.scale(2.2 * size);
        int a = (int) (255 * alphaK);
        for (int i = 0; i < 3; i++) {
            Vec3 side = fr[0].scale(0.55 * size * Math.cos(i * Math.PI / 3)).add(fr[1].scale(0.55 * size * Math.sin(i * Math.PI / 3)));
            quad(vc, m, cam, c.subtract(len), c.add(side), c.add(len.scale(0.9)), c.subtract(side), 255, 130, 30, a);
            Vec3 s2 = side.scale(0.45);
            quad(vc, m, cam, c.subtract(len.scale(0.6)), c.add(s2), c.add(len.scale(0.8)), c.subtract(s2), 255, 245, 200, a);
        }
    }

    private static void box(VertexConsumer vc, Matrix4f m, Vec3 cam, Vec3 o, Vec3 rt, Vec3 up, Vec3 fw,
                            double x0, double y0, double z0, double x1, double y1, double z1, int r, int g, int b, int a) {
        Vec3[] c = new Vec3[8];
        for (int i = 0; i < 8; i++) {
            double x = (i & 1) == 0 ? x0 : x1;
            double y = (i & 2) == 0 ? y0 : y1;
            double z = (i & 4) == 0 ? z0 : z1;
            c[i] = o.add(rt.scale(x)).add(up.scale(y)).add(fw.scale(z));
        }
        int[][] faces = {{0, 1, 3, 2}, {4, 5, 7, 6}, {0, 1, 5, 4}, {2, 3, 7, 6}, {0, 2, 6, 4}, {1, 3, 7, 5}};
        float[] shade = {0.8f, 0.8f, 0.6f, 1.0f, 0.7f, 0.7f};
        for (int f = 0; f < 6; f++) {
            int sr = (int) (r * shade[f]);
            int sg = (int) (g * shade[f]);
            int sb = (int) (b * shade[f]);
            v(vc, m, c[faces[f][0]], cam, 0, 0, sr, sg, sb, a);
            v(vc, m, c[faces[f][1]], cam, 1, 0, sr, sg, sb, a);
            v(vc, m, c[faces[f][2]], cam, 1, 1, sr, sg, sb, a);
            v(vc, m, c[faces[f][3]], cam, 0, 1, sr, sg, sb, a);
        }
    }

    /** Santuario Malevolente: templo oscuro con techo de tres niveles y una calavera, que aparece detrás del jugador. */
    private static void temple(MultiBufferSource.BufferSource buf, Matrix4f m, Vec3 cam, Fx f, float t, float life) {
        float fade = Mth.clamp(t / 60f, 0f, 1f) * Mth.clamp((life - t) / 60f, 0f, 1f);
        int a = (int) (235 * fade);
        if (a < 4) {
            return;
        }
        boolean cal = f.b > 0.5f;
        VertexConsumer vc = buf.getBuffer(FxRenderTypes.translucent(SOLID));
        Vec3 fw = new Vec3(f.dir.x, 0, f.dir.z).normalize();
        Vec3 rt = fw.cross(new Vec3(0, 1, 0)).scale(-1).normalize();
        Vec3 up = new Vec3(0, 1, 0);
        Vec3 o = f.pos;
        float rise = (1f - fade) * -4f;
        o = o.add(0, rise, 0);
        int[] red = cal ? new int[]{120, 10, 16} : new int[]{100, 22, 26};
        int[] blk = {26, 22, 30};
        int[] gold = {215, 170, 60};
        int[] bone = {235, 228, 210};
        // plataforma y escalones
        box(vc, m, cam, o, rt, up, fw, -15, -0.2, -13, 15, 1.2, 13, blk[0], blk[1], blk[2], a);
        box(vc, m, cam, o, rt, up, fw, -9, -0.2, 13, 9, 0.5, 15, blk[0], blk[1], blk[2], a);
        // pilares
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int i = 0; i < 4; i++) {
                double z = -10 + i * 6.6;
                box(vc, m, cam, o, rt, up, fw, sx * 11 - 0.8, 1.2, z - 0.8, sx * 11 + 0.8, 10.5, z + 0.8, red[0], red[1], red[2], a);
            }
        }
        // pared del fondo y techo de 3 niveles con borde dorado
        box(vc, m, cam, o, rt, up, fw, -11, 1.2, -12.2, 11, 10.5, -11.2, blk[0], blk[1], blk[2], a);
        box(vc, m, cam, o, rt, up, fw, -17, 10.5, -15, 17, 11.8, 15, blk[0], blk[1], blk[2], a);
        box(vc, m, cam, o, rt, up, fw, -17.3, 11.6, -15.3, 17.3, 12.0, 15.3, gold[0], gold[1], gold[2], a);
        box(vc, m, cam, o, rt, up, fw, -12, 12.0, -10, 12, 13.4, 10, red[0], red[1], red[2], a);
        box(vc, m, cam, o, rt, up, fw, -12.3, 13.2, -10.3, 12.3, 13.6, 10.3, gold[0], gold[1], gold[2], a);
        box(vc, m, cam, o, rt, up, fw, -7, 13.6, -6, 7, 15.0, 6, blk[0], blk[1], blk[2], a);
        box(vc, m, cam, o, rt, up, fw, -3, 15.0, -3, 3, 16.6, 3, red[0], red[1], red[2], a);
        // aleros curvos hacia arriba en las esquinas
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                box(vc, m, cam, o, rt, up, fw, sx * 17 - (sx > 0 ? 0 : -2.4), 11.8, sz * 15 - (sz > 0 ? 0 : -2.4),
                        sx * 17 + (sx > 0 ? 2.4 : 0), 13.6, sz * 15 + (sz > 0 ? 2.4 : 0), gold[0], gold[1], gold[2], a);
            }
        }
        // calavera con cuernos sobre la entrada
        box(vc, m, cam, o, rt, up, fw, -2.4, 14.2, 13.2, 2.4, 18.0, 15.6, bone[0], bone[1], bone[2], a);
        box(vc, m, cam, o, rt, up, fw, -1.8, 15.8, 15.5, -0.5, 17.0, 15.9, 8, 6, 8, a);
        box(vc, m, cam, o, rt, up, fw, 0.5, 15.8, 15.5, 1.8, 17.0, 15.9, 8, 6, 8, a);
        box(vc, m, cam, o, rt, up, fw, -1.2, 14.4, 15.5, 1.2, 15.2, 15.9, 8, 6, 8, a);
        box(vc, m, cam, o, rt, up, fw, -5.0, 17.0, 13.4, -2.4, 18.2, 14.6, bone[0], bone[1], bone[2], a);
        box(vc, m, cam, o, rt, up, fw, 2.4, 17.0, 13.4, 5.0, 18.2, 14.6, bone[0], bone[1], bone[2], a);
        // brillo rojo en el suelo del santuario
        VertexConsumer glow = buf.getBuffer(FxRenderTypes.additive(GLOW));
        Vec3 g0 = o.add(0, 1.3, 0);
        quad(glow, m, cam, g0.add(rt.scale(-16)), g0.add(fw.scale(-16)), g0.add(rt.scale(16)), g0.add(fw.scale(16)), 255, 30, 40, (int) (120 * fade));
    }

    private static void aim(MultiBufferSource.BufferSource buf, Matrix4f m, Vec3 cam, Fx f, float partial) {
        Entity e = level() == null ? null : level().getEntity(f.extra);
        if (e == null) {
            return;
        }
        Vec3 look = e.getViewVector(partial);
        Vec3 right = look.cross(new Vec3(0, 1, 0));
        right = right.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : right.normalize();
        Vec3 o = e.getEyePosition(partial).add(look.scale(2.4)).add(right.scale(0.35)).add(0, -0.3, 0);
        float pulse = 0.85f + 0.15f * Mth.sin((f.age + partial) * 0.8f);
        arrow(buf, m, cam, o, look, pulse, 1f);
        ClientLevel lv = level();
        if (lv != null && f.age % 2 == 0) {
            lv.addParticle(ParticleTypes.FLAME, o.x, o.y, o.z, 0, 0.03, 0);
        }
    }

    public static void clear() {
        LIST.clear();
        KingForm.ACTIVE.clear();
        KingForm.CHANGING.clear();
        KingForm.AGE.clear();
    }

    private KingFx() {
    }
}
