package com.jetvalley.magiaclover.client.render;

import com.jetvalley.magiaclover.MagiaClover;
import com.jetvalley.magiaclover.network.SpellFxPacket;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Efectos 3D de los hechizos normales (modelos procedurales semi-realistas, sin cubos). */
public final class SpellFx {
    private static final class Inst {
        String id;
        Vec3 a;
        Vec3 b;
        int age;
        int life;
        float seed;
        Entity follow;
        Vec3 off = Vec3.ZERO;
        float yawFrom;
        float yawTo;
        float turnT = -99;
        float biteT = -99;
    }

    private static float yawNow(Inst in, float t) {
        float k = ss((t - in.turnT) / 6f);
        float d = Mth.wrapDegrees((float) Math.toDegrees(in.yawTo - in.yawFrom));
        return in.yawFrom + (float) Math.toRadians(d) * k;
    }

    private interface Path {
        void at(float s, Vector3f out);
    }

    private interface Rad {
        float at(float s);
    }

    private static float PARTIAL;
    private static boolean LOD;
    private static final List<Inst> LIST = new ArrayList<>();
    private static final Map<String, ResourceLocation> TEX = new HashMap<>();
    private static final String[] SOLID = {"sf_stem", "sf_leaf", "sf_bract", "sf_petal", "sf_petal_pink", "sf_trap", "sf_feather", "sf_disc", "sf_petal2", "sf_white"};
    private static final String[] ADD = {"sf_glow", "sf_beam", "sf_ring", "circle_cuervos_star", "circle_plantas_star"};
    private static final java.util.Set<String> FOLLOW = java.util.Set.of("cortina_flores", "tunica_princesa", "remedio_doctor", "torbellino_cuervos", "doctor_cuervo");

    // ---- utilidades públicas para otros renders (escoba) ----
    public static ResourceLocation fxTexture(String n) {
        return tex(n);
    }

    public static void drawCrow(VertexConsumer vc, Matrix4f m, Vector3f pos, Vector3f f, Vector3f up, Vector3f sd,
                                float size, float flap, float a, float emis) {
        crow(vc, m, pos, f, up, sd, size, flap, a, emis);
    }

    public static void drawLeaf(VertexConsumer vc, Matrix4f m, Vector3f at, Vector3f fwd, Vector3f side, float len, float wid,
                                float curl, float t, float a, float emis) {
        leaf(vc, m, at, fwd, side, len, wid, curl, t, a, emis);
    }

    public static void drawFlower(MultiBufferSource.BufferSource buffers, Matrix4f m, Vector3f c, Vector3f d, float size,
                                  float bloom, float t, float seed, int kind, float a, float emis) {
        flower(buffers, m, c, d, size, bloom, t, seed, kind, a, emis);
    }

    private static ResourceLocation tex(String n) {
        return TEX.computeIfAbsent(n, k -> new ResourceLocation(MagiaClover.MODID, "textures/fx/" + k + ".png"));
    }

    public static void spawn(SpellFxPacket p) {
        Inst i = new Inst();
        i.id = p.id;
        i.a = new Vec3(p.ax, p.ay, p.az);
        i.b = new Vec3(p.bx, p.by, p.bz);
        i.life = p.life;
        i.seed = (float) (Math.random() * 100);
        i.yawFrom = i.yawTo = (float) Math.atan2(i.b.z - i.a.z, i.b.x - i.a.x);
        if (p.id.equals("dionea_bite")) {
            for (Inst o : LIST) {
                if (o.id.equals("dionea_voraz") && o.a.distanceToSqr(i.a) < 1.0) {
                    float cur = yawNow(o, o.age);
                    o.yawFrom = cur;
                    o.yawTo = (float) Math.atan2(i.b.z - i.a.z, i.b.x - i.a.x);
                    o.turnT = o.age;
                    o.biteT = o.age + 5;
                }
            }
            return;
        }
        if (p.followId >= 0 && Minecraft.getInstance().level != null) {
            Entity e = Minecraft.getInstance().level.getEntity(p.followId);
            if (e != null) {
                i.follow = e;
                i.off = i.a.subtract(e.position());
            }
        } else if (FOLLOW.contains(p.id) && Minecraft.getInstance().level != null) {
            double best = 9;
            for (Entity e : Minecraft.getInstance().level.players()) {
                double dd = e.position().distanceToSqr(i.a);
                if (dd < best) {
                    best = dd;
                    i.follow = e;
                }
            }
        }
        LIST.add(i);
        if (p.id.equals("cesta_flores")) {
            MagicCircles.groundCircle(1, i.a.add(0, 0.06, 0), 6.4f, 110);
        }
        if (p.id.equals("noche_mil_alas")) {
            MagicCircles.groundCircle(2, i.a.add(0, 85, 0), 46f, 270, 40);
            MagicCircles.groundCircle(2, i.a.add(0, 0.08, 0), 30f, 230);
        }
        if (p.id.equals("dionea_voraz")) {
            MagicCircles.groundCircle(1, i.a.add(0, 0.06, 0), 2.6f, 30);
        }
    }

    public static void clear() {
        LIST.clear();
    }

    public static void tick() {
        ClientLevel lv = Minecraft.getInstance().level;
        if (lv == null) {
            LIST.clear();
            return;
        }
        for (int k = LIST.size() - 1; k >= 0; k--) {
            Inst in = LIST.get(k);
            in.age++;
            if (in.age > in.life) {
                LIST.remove(k);
                continue;
            }
            switch (in.id) {
                case "canon_flor" -> {
                    if (in.age < 10) {
                        Vec3 d = in.b.subtract(in.a);
                        for (int i = 0; i < 3; i++) {
                            Vec3 q = in.a.add(d.scale(lv.random.nextDouble()));
                            lv.addParticle(ParticleTypes.CHERRY_LEAVES, q.x, q.y, q.z, 0, 0, 0);
                        }
                    }
                }
                case "dionea_voraz" -> {
                    if (in.age % 20 == 10) {
                        lv.addParticle(ParticleTypes.SPORE_BLOSSOM_AIR, in.a.x, in.a.y + 1.6, in.a.z, 0, 0.02, 0);
                    }
                }
                default -> {
                }
            }
        }
    }

    // ---------- utilidades ----------
    private static float ss(float x) {
        return SunflowerFx.ss(x);
    }

    private static float cl(float x) {
        return SunflowerFx.cl(x);
    }

    /** Tubo orgánico a lo largo de una trayectoria. */
    private static void tube(VertexConsumer vc, Matrix4f m, Path path, Rad rad, int segs, int ring, float tile,
                             float r, float g, float b, float a, float emis) {
        final Vector3f p0 = new Vector3f();
        final Vector3f p1 = new Vector3f();
        ParamMesh.surface(vc, m, (th, s, out) -> {
            path.at(s, p0);
            path.at(Math.min(1.0001f, s + 0.004f), p1);
            if (p1.distanceSquared(p0) < 1e-10f) {
                path.at(Math.max(0, s - 0.004f), p1);
                p1.sub(p0).negate();
            } else {
                p1.sub(p0);
            }
            if (p1.lengthSquared() < 1e-10f) {
                p1.set(0, 1, 0);
            }
            Vector3f tg = new Vector3f(p1).normalize();
            Vector3f ref = Math.abs(tg.y) > 0.9f ? new Vector3f(1, 0, 0) : new Vector3f(0, 1, 0);
            Vector3f n1 = new Vector3f(tg).cross(ref).normalize();
            Vector3f n2 = new Vector3f(tg).cross(n1);
            float rr = rad.at(s);
            out.set(p0).add(n1.mul((float) Math.cos(th) * rr)).add(n2.mul((float) Math.sin(th) * rr));
        }, ring, segs, 0, (float) (Math.PI * 2), 0, 1, 0, 2, 0, tile, r, g, b, a, emis);
    }

    private static void leaf(VertexConsumer vc, Matrix4f m, Vector3f at, Vector3f fwd, Vector3f side, float len, float wid,
                             float curl, float t, float a, float emis) {
        final Vector3f n = new Vector3f(fwd).cross(side).normalize();
        ParamMesh.surface(vc, m, (u, v, out) -> {
            float w = (float) (Math.sin(Math.PI * Math.pow(u, 0.7)) * (1 - 0.25 * u));
            float lift = len * curl * (0.5f * u - 0.8f * u * u) + Math.abs(v) * w * wid * 0.22f
                    + (float) Math.sin(t * 0.2f + u * 2) * 0.03f * len * u;
            out.set(at).add(new Vector3f(fwd).mul(len * u)).add(new Vector3f(side).mul(v * w * wid))
                    .add(new Vector3f(n).mul(lift));
        }, 8, 6, 0, 1, -1, 1, (u, v, out) -> {
            out[0] = v * 0.5f + 0.5f;
            out[1] = u;
        }, 1, 1, 1, a, emis);
    }

    private static void prism(VertexConsumer vc, Matrix4f m, Vector3f start, Vector3f dir, float len, float radius,
                              float alpha, float r, float g, float b, float t) {
        if (radius < 0.02f || alpha < 0.01f) {
            return;
        }
        Vector3f ref = Math.abs(dir.y) > 0.95f ? new Vector3f(1, 0, 0) : new Vector3f(0, 1, 0);
        Vector3f e1 = new Vector3f(dir).cross(ref).normalize();
        Vector3f e2 = new Vector3f(dir).cross(e1).normalize();
        ParamMesh.surface(vc, m, (th, s, out) -> {
            float rr = radius * (0.92f + 0.08f * (float) Math.sin(s * 40 - t * 3));
            out.set(start).add(new Vector3f(dir).mul(len * s))
                    .add(new Vector3f(e1).mul((float) Math.cos(th + s * 3) * rr))
                    .add(new Vector3f(e2).mul((float) Math.sin(th + s * 3) * rr));
        }, 10, 20, 0, (float) (Math.PI * 2), 0, 1, (th, s, out) -> {
            out[0] = th / (float) Math.PI;
            out[1] = s * len / 9f - t * 0.35f;
        }, r * alpha, g * alpha, b * alpha, 1.0f, 0.3f);
    }

    // ---------- dibujo ----------
    public static void render(PoseStack ps, MultiBufferSource.BufferSource buffers, Vec3 cam, float partial) {
        PARTIAL = partial;
        if (LIST.isEmpty()) {
            return;
        }
        for (Inst in : LIST) {
            if (in.a.distanceToSqr(cam) > 140 * 140) {
                continue;
            }
            float t = in.age + partial;
            Vec3 o = in.follow != null && in.follow.isAlive() ? in.follow.getPosition(partial).add(in.off) : in.a;
            ps.pushPose();
            ps.translate(o.x - cam.x, o.y - cam.y, o.z - cam.z);
            Matrix4f m = ps.last().pose();
            Vector3f camL = new Vector3f((float) (cam.x - o.x), (float) (cam.y - o.y), (float) (cam.z - o.z));
            Vector3f bl = new Vector3f((float) (in.b.x - in.a.x), (float) (in.b.y - in.a.y), (float) (in.b.z - in.a.z));
            switch (in.id) {
                case "canon_flor" -> canon(buffers, m, camL, bl, t, in);
                case "latigo_vides" -> latigo(buffers, m, camL, bl, t, in);
                case "dionea_voraz" -> dionea(buffers, m, bl, t, in);
                case "dionea_root" -> deoRoot(buffers, m, camL, bl, t, in);
                case "poste_flores" -> poste(buffers, m, camL, bl, t, in);
                case "cortina_flores" -> cortina(buffers, m, camL, t, in);
                case "cesta_flores" -> cesta(buffers, m, camL, t, in);
                case "tunica_princesa" -> tunica(buffers, m, camL, t, in);
                case "plumas_afiladas" -> plumas(buffers, m, camL, bl, t, in);
                case "ojo_cuervo" -> ojo(buffers, m, camL, t, in);
                case "bandada_fugaz" -> bandada(buffers, m, camL, bl, t, in);
                case "peste_negra" -> peste(buffers, m, camL, t, in);
                case "remedio_doctor" -> remedio(buffers, m, camL, t, in);
                case "torbellino_cuervos" -> torbellino(buffers, m, camL, t, in);
                case "doctor_cuervo" -> doctor(buffers, m, camL, t, in, partial);
                case "noche_mil_alas" -> noche(buffers, m, camL, t, in);
                default -> {
                }
            }
            ps.popPose();
        }
        for (String n : SOLID) {
            buffers.endBatch(FxRenderTypes.solid(tex(n)));
        }
        buffers.endBatch(FxRenderTypes.translucent(tex("sf_glow")));
        buffers.endBatch(FxRenderTypes.translucent(tex("circle_cuervos_star")));
        for (String n : ADD) {
            buffers.endBatch(FxRenderTypes.additive(tex(n)));
        }
    }

    // ---- Cañón de Flor Mágica: flor rosada que florece y dispara un rayo con enredaderas en hélice ----
    private static void canon(MultiBufferSource.BufferSource buffers, Matrix4f m, Vector3f camL, Vector3f bl, float t, Inst in) {
        final float L = Math.max(0.5f, bl.length());
        final Vector3f d = new Vector3f(bl).normalize();
        Vector3f ref = Math.abs(d.y) > 0.95f ? new Vector3f(1, 0, 0) : new Vector3f(0, 1, 0);
        final Vector3f u = new Vector3f(d).cross(ref).normalize();
        final Vector3f v = new Vector3f(d).cross(u).normalize();
        final float env = ss(t / 2.5f) * (1 - ss((t - (in.life - 7)) / 7f));
        if (env < 0.02f) {
            return;
        }
        final float ext = ss(t / 3.5f);
        // vides en hélice
        VertexConsumer vc = buffers.getBuffer(FxRenderTypes.solid(tex("sf_stem")));
        for (int i = 0; i < 3; i++) {
            final float ph = i * (float) Math.PI * 2 / 3 + t * 0.7f;
            tube(vc, m, (s, out) -> {
                float ang = ph + s * L * 1.3f;
                float rr = 0.62f * (0.35f + 0.65f * ss(s * 6)) * env;
                out.set(d).mul(s * L * ext).add(new Vector3f(u).mul((float) Math.cos(ang) * rr))
                        .add(new Vector3f(v).mul((float) Math.sin(ang) * rr)).add(d.x * 1.0f, d.y * 1.0f, d.z * 1.0f);
            }, s -> 0.13f * env * (1 - 0.55f * s), 36, 6, L / 2f, 0.9f, 1f, 0.9f, 1f, 0.35f);
        }
        // hojitas y botones que van en la hélice
        VertexConsumer lvc = buffers.getBuffer(FxRenderTypes.solid(tex("sf_leaf")));
        for (int k = 0; k < 7; k++) {
            float s = (k + 1) / 8f;
            float ang = t * 0.7f + s * L * 1.3f;
            Vector3f at = new Vector3f(d).mul(s * L * ext + 1.0f).add(new Vector3f(u).mul((float) Math.cos(ang) * 0.62f * env))
                    .add(new Vector3f(v).mul((float) Math.sin(ang) * 0.62f * env));
            Vector3f out = new Vector3f(u).mul((float) Math.cos(ang)).add(new Vector3f(v).mul((float) Math.sin(ang)));
            Vector3f fwd = new Vector3f(out).mul(0.8f).add(new Vector3f(d).mul(0.6f)).normalize();
            Vector3f sd = new Vector3f(fwd).cross(d).normalize();
            leaf(lvc, m, at, fwd, sd, 0.55f * env, 0.22f * env, 0.5f, t, 1f, 0.2f);
        }
        // núcleo luminoso
        VertexConsumer bv = buffers.getBuffer(FxRenderTypes.additive(tex("sf_beam")));
        Vector3f start = new Vector3f(d).mul(1.0f);
        float len = L * ext;
        prism(bv, m, start, d, len, 0.28f * env, 0.8f, 1f, 0.75f, 0.9f, t);
        prism(bv, m, start, d, len, 0.62f * env, 0.35f, 0.7f, 1f, 0.75f, t * 1.2f);
        prism(bv, m, start, d, len, 1.05f * env, 0.14f, 0.7f, 0.9f, 1f, t * 0.8f);
        // flor rosada en la boca del cañón
        final float bloom = ss(t / 4f) * (1 - ss((t - (in.life - 4)) / 4f));
        final float hs = 0.2f * (0.3f + 0.7f * bloom);
        final Vector3f c = new Vector3f(d).mul(0.9f);
        VertexConsumer pv = buffers.getBuffer(FxRenderTypes.solid(tex("sf_petal_pink")));
        for (int i = 0; i < 22; i++) {
            SunflowerFx.petal(pv, m, c, u, v, d, i * (float) Math.PI * 2 / 22, 2.8f, 4.4f, 0.66f, (1 - bloom) * 1.35f - 0.1f,
                    0.6f, bloom, t, hs, 1, 1, 1, 1f, 0.35f, i * 1.3f, "p");
        }
        for (int i = 0; i < 16; i++) {
            SunflowerFx.petal(pv, m, c, u, v, d, (i + 0.5f) * (float) Math.PI * 2 / 16, 2.4f, 3.2f, 0.55f,
                    (1 - bloom) * 1.35f + 0.3f, 0.8f, bloom, t, hs, 1, 1, 1, 1f, 0.35f, i * 2.1f, "p");
        }
        VertexConsumer gv = buffers.getBuffer(FxRenderTypes.additive(tex("sf_glow")));
        SunflowerFx.billboard(gv, m, new Vector3f(c).add(new Vector3f(d).mul(0.15f)), camL, 1.3f * env, 0, 255, 200, 235, (int) (230 * env));
        SunflowerFx.billboard(gv, m, new Vector3f(c), camL, 2.6f * env, 0, 255, 150, 220, (int) (90 * env));
        // destello en el impacto
        float hit = ss(t / 4f) * (1 - ss((t - 6) / 8f));
        if (hit > 0.02f) {
            Vector3f e = new Vector3f(bl);
            SunflowerFx.billboard(gv, m, e, camL, 2.2f * hit, 0, 255, 200, 235, (int) (200 * hit));
        }
    }

    // ---- Látigo de Enredaderas: liana con hojas que se lanza, restalla y se retrae ----
    private static void latigo(MultiBufferSource.BufferSource buffers, Matrix4f m, Vector3f camL, Vector3f bl, float t, Inst in) {
        final float L = Math.max(0.5f, bl.length());
        final Vector3f d = new Vector3f(bl).normalize();
        Vector3f ref = Math.abs(d.y) > 0.95f ? new Vector3f(1, 0, 0) : new Vector3f(0, 1, 0);
        final Vector3f u = new Vector3f(d).cross(ref).normalize();
        final Vector3f v = new Vector3f(d).cross(u).normalize();
        final float ext = ss(t / 3.0f);
        final float st0 = ss((t - 7f) / 6f);
        if (ext - st0 < 0.01f) {
            return;
        }
        final float slack = 1 - ss((t - 2.5f) / 3.5f);
        final float A = 1.3f;
        final float fphase = t * 1.4f;
        final Path whip = (s, out) -> {
            float sp = st0 + (ext - st0) * s;
            float w1 = (float) Math.sin(sp * 11f - fphase) * A * slack * (0.3f + sp);
            float w2 = (float) Math.cos(sp * 7f - fphase * 0.8f) * A * 0.6f * slack * (0.3f + sp);
            float sag = (float) Math.sin(Math.PI * sp) * 0.25f * (1 - slack);
            out.set(d).mul(L * sp).add(new Vector3f(u).mul(w1)).add(new Vector3f(v).mul(w2)).add(0, -sag, 0);
        };
        VertexConsumer vc = buffers.getBuffer(FxRenderTypes.solid(tex("sf_stem")));
        tube(vc, m, whip, s -> 0.24f * (1 - 0.6f * s) * (1 - 0.5f * st0), 40, 6, L / 1.5f, 0.75f, 1f, 0.7f, 1f, 0.12f);
        VertexConsumer lvc = buffers.getBuffer(FxRenderTypes.solid(tex("sf_leaf")));
        final Vector3f p0 = new Vector3f();
        final Vector3f p1 = new Vector3f();
        for (int k = 0; k < 9; k++) {
            float s = 0.08f + k * 0.105f;
            whip.at(s, p0);
            whip.at(Math.min(1, s + 0.02f), p1);
            Vector3f tg = new Vector3f(p1).sub(p0).normalize();
            float ang = k * 2.3f + in.seed;
            Vector3f outv = new Vector3f(u).mul((float) Math.cos(ang)).add(new Vector3f(v).mul((float) Math.sin(ang)));
            Vector3f fwd = new Vector3f(outv).mul(0.9f).add(new Vector3f(tg).mul(0.45f)).normalize();
            Vector3f sd = new Vector3f(fwd).cross(tg).normalize();
            float size = (0.75f - 0.4f * s) * (1 - st0);
            leaf(lvc, m, p0, fwd, sd, size, size * 0.38f, 0.5f, t + k, 1f, 0.15f);
        }
        // chasquido en la punta
        Vector3f tip = new Vector3f();
        whip.at(1f, tip);
        float snap = ss((t - 2.8f) / 1.2f) * (1 - ss((t - 4f) / 5f));
        if (snap > 0.02f) {
            VertexConsumer gv = buffers.getBuffer(FxRenderTypes.additive(tex("sf_glow")));
            SunflowerFx.billboard(gv, m, tip, camL, 2.4f * snap, 0, 200, 255, 140, (int) (220 * snap));
        }
    }

    // ---- Dionea Voraz: planta carnívora gigante con mandíbulas, dientes y garganta roja ----
    private static float jaw(float age) {
        float p = age % 20f;
        float open = 0.95f;
        float shut = 0.08f;
        if (p < 8) {
            return open;
        }
        if (p < 11) {
            return open + (shut - open) * ss((p - 8) / 3f);
        }
        if (p < 14) {
            return shut;
        }
        return shut + (open - shut) * ss((p - 14) / 6f);
    }

    private static void dionea(MultiBufferSource.BufferSource buffers, Matrix4f m0, Vector3f bl, float t, Inst in) {
        final Matrix4f m = new Matrix4f(m0).scale(1.6f);
        final float g = ss(t / 14f) * (1 - ss((t - (in.life - 14)) / 14f));
        if (g < 0.02f) {
            return;
        }
        final float yawD = yawNow(in, t);
        final Vector3f f = new Vector3f((float) Math.cos(yawD), 0, (float) Math.sin(yawD));
        final Vector3f up = new Vector3f(0, 1, 0);
        final Vector3f sd = new Vector3f(f).cross(up).normalize();
        final float sway = (float) Math.sin(t * 0.09f + in.seed) * 0.12f;
        final float idle = 0.55f + 0.08f * (float) Math.sin(t * 0.12f);
        final float since = t - in.biteT;
        final float alpha;
        if (since < 0 || since > 36) {
            alpha = idle;
        } else if (since < 3) {
            alpha = idle + (0.05f - idle) * ss(since / 3f);
        } else if (since < 28) {
            alpha = 0.05f + 0.22f * Math.max(0f, (float) Math.sin((since - 3) * 0.9f));
        } else {
            alpha = 0.05f + (idle - 0.05f) * ss((since - 28) / 8f);
        }
        // tallo curvado con ligera ondulación
        final Path stem = (s, out) -> {
            float x = 0.55f * s * s + sway * s;
            float y = 1.9f * s + (float) Math.sin(t * 0.1f) * 0.02f;
            float z = (float) Math.sin(s * 3f + in.seed) * 0.12f * s;
            out.set(f).mul(x * g).add(new Vector3f(up).mul(y * g)).add(new Vector3f(sd).mul(z * g));
        };
        VertexConsumer vc = buffers.getBuffer(FxRenderTypes.solid(tex("sf_stem")));
        tube(vc, m, stem, s -> (0.27f * (1 - 0.35f * s) + 0.1f * ss((s - 0.85f) / 0.15f)) * g, 18, 8, 1.5f, 0.85f, 1f, 0.7f, 1f, 0.1f);
        // hojas en la base
        VertexConsumer lvc = buffers.getBuffer(FxRenderTypes.solid(tex("sf_leaf")));
        for (int k = 0; k < 4; k++) {
            float ang = k * 1.571f + 0.4f + in.seed * 0.01f;
            Vector3f fwd = new Vector3f(f).mul((float) Math.cos(ang)).add(new Vector3f(sd).mul((float) Math.sin(ang)));
            fwd.mul(0.92f).add(0, 0.3f, 0).normalize();
            Vector3f sd2 = new Vector3f(fwd).cross(up).normalize();
            leaf(lvc, m, new Vector3f(0, 0.12f * g, 0), fwd, sd2, 1.7f * g, 0.55f * g, 0.5f, t + k, 1f, 0.1f);
        }
        // cabeza: dos lóbulos articulados
        final Vector3f hc = new Vector3f();
        stem.at(1f, hc);
        hc.add(new Vector3f(f).mul(0.05f * g));
        final float L = 1.65f * g;
        final float W = 0.95f * g;
        VertexConsumer inner = buffers.getBuffer(FxRenderTypes.solid(tex("sf_trap")));
        VertexConsumer outer = buffers.getBuffer(FxRenderTypes.solid(tex("sf_bract")));
        for (int sgn = -1; sgn <= 1; sgn += 2) {
            final float sign = sgn;
            final float th = sign * alpha;
            final float ct = (float) Math.cos(th);
            final float st = (float) Math.sin(th);
            for (int layer = 0; layer < 2; layer++) {
                final float off = layer == 0 ? -0.05f : 0.03f;
                ParamMesh.surface(layer == 0 ? inner : outer, m, (u, v, out) -> {
                    float w = W * (float) Math.sin(Math.PI * Math.pow(u, 0.6)) * (1 - 0.12f * u);
                    float x = L * u;
                    float ruffle = 0.07f * g * (float) Math.sin(u * 24f + v * 2.5f) * Math.abs(v * v * v);
                    float y = sign * (0.62f * w * (1 - v * v) + off * g + ruffle + 0.1f * w * v * v * v * v);
                    float z = v * w;
                    float xr = x * ct - y * st;
                    float yr = x * st + y * ct;
                    out.set(hc).add(new Vector3f(f).mul(xr)).add(new Vector3f(up).mul(yr)).add(new Vector3f(sd).mul(z));
                }, 14, 12, 0, 1, -1, 1, (u, v, out) -> {
                    out[0] = v * 0.5f + 0.5f;
                    out[1] = u;
                }, layer == 0 ? 1f : 0.8f, layer == 0 ? 1f : 1f, layer == 0 ? 1f : 0.7f, 1f, layer == 0 ? 0.12f : 0.05f);
            }
            // dientes (cilios) en el borde
            for (int side = -1; side <= 1; side += 2) {
                for (int k = 0; k < 10; k++) {
                    float u = 0.1f + 0.085f * k;
                    float w = W * (float) Math.sin(Math.PI * Math.pow(u, 0.6)) * (1 - 0.12f * u);
                    float[] xs = {L * (u - 0.028f), L * (u + 0.028f), L * u};
                    float[] ys = {0, 0, -sign * 0.32f * g * (0.7f + 0.3f * (float) Math.sin(k * 1.7f))};
                    float[] us = {0, 1, 0.5f};
                    VertexConsumer tv = buffers.getBuffer(FxRenderTypes.solid(tex("sf_bract")));
                    Vector3f[] pts = new Vector3f[3];
                    for (int q = 0; q < 3; q++) {
                        float xr = xs[q] * ct - ys[q] * st;
                        float yr = xs[q] * st + ys[q] * ct;
                        pts[q] = new Vector3f(hc).add(new Vector3f(f).mul(xr)).add(new Vector3f(up).mul(yr))
                                .add(new Vector3f(sd).mul(side * w));
                    }
                    for (int q = 0; q < 4; q++) {
                        Vector3f p = pts[Math.min(q, 2)];
                        tv.vertex(m, p.x, p.y, p.z).color(255, 250, 200, 255).uv(us[Math.min(q, 2)], q < 2 ? 0 : 1).endVertex();
                    }
                }
            }
        }
        // resplandor de la garganta cuando se abre
        float gl = g * ss((alpha - 0.3f) / 0.5f);
        if (gl > 0.02f) {
            VertexConsumer gv = buffers.getBuffer(FxRenderTypes.additive(tex("sf_glow")));
            Vector3f c = new Vector3f(hc).add(new Vector3f(f).mul(0.8f * g)).add(0, 0.0f, 0);
            SunflowerFx.billboard(gv, m, c, new Vector3f(1, 1, 1).mul(10), 0.7f * gl, 0, 255, 60, 60, (int) (70 * gl));
        }
    }

    /** Raíz que corre por el suelo desde la planta hasta el lanzador; la energía de cada mordisco viaja por ella. */
    private static void deoRoot(MultiBufferSource.BufferSource buffers, Matrix4f m, Vector3f camL, Vector3f bl, float t, Inst in) {
        final float g = ss(t / 4f) * (1 - ss((t - (in.life - 6)) / 6f));
        if (g < 0.02f) {
            return;
        }
        final Vector3f d = new Vector3f(bl);
        final float len = Math.max(0.5f, d.length());
        final Vector3f side = new Vector3f(d.z, 0, -d.x).normalize();
        final float ext = ss(t / 5f);
        final Path path = (sn, out) -> {
            float w = (float) Math.sin(sn * 9f + in.seed + t * 0.15f) * 0.18f * (float) Math.sin(Math.PI * sn);
            out.set(d).mul(sn * ext).add(new Vector3f(side).mul(w)).add(0, 0.12f + 0.12f * (float) Math.sin(Math.PI * sn), 0);
        };
        VertexConsumer vc = buffers.getBuffer(FxRenderTypes.solid(tex("sf_stem")));
        tube(vc, m, path, sn -> 0.17f * g * (1 - 0.4f * sn), 22, 8, len * 0.8f, 1f, 1f, 1f, 1f, 0.2f);
        VertexConsumer lv2 = buffers.getBuffer(FxRenderTypes.solid(tex("sf_leaf")));
        for (int k = 0; k < 5; k++) {
            float sn = 0.12f + k * 0.18f;
            Vector3f at = new Vector3f();
            path.at(sn, at);
            Vector3f fw = new Vector3f(side).mul(k % 2 == 0 ? 1 : -1).add(0, 0.5f, 0).normalize();
            leaf(lv2, m, at, fw, new Vector3f(d).normalize(), 0.5f * g, 0.2f * g, 0.5f, t + k, 1f, 0.1f);
        }
        VertexConsumer gv = buffers.getBuffer(FxRenderTypes.additive(tex("sf_glow")));
        for (int k = 0; k < 3; k++) {
            float sn = 1f - (((t / 16f) + k / 3f) % 1f);
            Vector3f at = new Vector3f();
            path.at(sn, at);
            SunflowerFx.billboard(gv, m, at, camL, 0.55f * g, 0, 120, 255, 140, (int) (200 * g));
        }
    }

    // =====================================================================
    //  Modelos reutilizables
    // =====================================================================
    private static void feather(VertexConsumer vc, Matrix4f m, Vector3f root, Vector3f dir, Vector3f vane, float len,
                                float wid, float droop, float a, float cr, float cg, float cb, float emis) {
        if (len < 0.01f || a < 0.01f) {
            return;
        }
        ParamMesh.surface(vc, m, (u, v, out) -> {
            float w = wid * (float) Math.sin(Math.PI * Math.pow(Math.max(u, 0.0001f), 0.62f)) * (1 - 0.2f * u);
            float taper = v > 0 ? 1.0f : 0.8f;
            out.set(root).add(new Vector3f(dir).mul(len * u)).add(new Vector3f(vane).mul(v * w * taper))
                    .add(0, -droop * len * u * u, 0);
        }, LOD ? 4 : 8, LOD ? 2 : 4, 0, 1, -1, 1, (u, v, out) -> {
            out[0] = v * 0.5f + 0.5f;
            out[1] = u;
        }, cr, cg, cb, a, emis);
    }

    private static void ellipsoid(VertexConsumer vc, Matrix4f m, Vector3f c, Vector3f f, Vector3f up, Vector3f sd,
                                  float rx, float ry, float rz, float a, float emis) {
        ellipsoidC(vc, m, c, f, up, sd, rx, ry, rz, a, emis, 1, 1, 1);
    }

    private static void ellipsoidC(VertexConsumer vc, Matrix4f m, Vector3f c, Vector3f f, Vector3f up, Vector3f sd,
                                   float rx, float ry, float rz, float a, float emis, float cr, float cg, float cb) {
        ParamMesh.surface(vc, m, (la, lo, out) -> {
            float sl = (float) Math.sin(la);
            out.set(c).add(new Vector3f(f).mul((float) Math.cos(la) * rx))
                    .add(new Vector3f(up).mul(sl * (float) Math.sin(lo) * ry))
                    .add(new Vector3f(sd).mul(sl * (float) Math.cos(lo) * rz));
        }, LOD ? 5 : 10, LOD ? 7 : 14, 0, (float) Math.PI, 0, (float) (Math.PI * 2), 0.06f, 0.4f, 0.15f, 0.85f, cr, cg, cb, a, emis);
    }

    /** Cuervo detallado: cuerpo, cabeza, pico, cola en abanico y alas con plumas primarias que aletean. */
    private static void crow(VertexConsumer vc, Matrix4f m, Vector3f pos, Vector3f f, Vector3f up, Vector3f sd,
                             float size, float flap, float a, float emis) {
        if (a < 0.02f || size < 0.01f) {
            return;
        }
        ellipsoidC(vc, m, pos, f, up, sd, 0.42f * size, 0.2f * size, 0.19f * size, a, emis, 0.9f, 0.9f, 1.0f);
        Vector3f hc = new Vector3f(pos).add(new Vector3f(f).mul(0.5f * size)).add(new Vector3f(up).mul(0.1f * size));
        ellipsoidC(vc, m, hc, f, up, sd, 0.17f * size, 0.14f * size, 0.13f * size, a, emis, 0.9f, 0.9f, 1.0f);
        // pico
        final Vector3f bb = new Vector3f(hc).add(new Vector3f(f).mul(0.14f * size));
        ParamMesh.surface(vc, m, (th, u, out) -> {
            float r = 0.065f * size * (1 - u) * (1 - 0.3f * u);
            out.set(bb).add(new Vector3f(f).mul(0.26f * size * u)).add(new Vector3f(up).mul((float) Math.sin(th) * r - 0.03f * size * u * u))
                    .add(new Vector3f(sd).mul((float) Math.cos(th) * r * 0.8f));
        }, 6, 4, 0, (float) (Math.PI * 2), 0, 1, 0, 1, 0, 1, 0.8f, 0.8f, 0.9f, a, emis);
        // cola
        for (int i = 0; i < 5; i++) {
            float ang = (i - 2) * 0.17f;
            Vector3f dir = new Vector3f(f).mul(-(float) Math.cos(ang)).add(new Vector3f(sd).mul((float) Math.sin(ang))).normalize();
            feather(vc, m, new Vector3f(pos).sub(new Vector3f(f).mul(0.32f * size)), dir, new Vector3f(up), 0.62f * size,
                    0.075f * size, 0.0f, a, 1, 1, 1, emis);
        }
        // alas
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 0; i < 9; i++) {
                float psi = 0.05f + i * 0.15f;
                float beta = flap * (1 + i * 0.1f) - 0.06f * i;
                float dx = -(float) Math.sin(psi);
                float dz = (float) Math.cos(psi) * side;
                Vector3f dir = new Vector3f(f).mul(dx).add(new Vector3f(up).mul(Math.abs(dz) * (float) Math.sin(beta)))
                        .add(new Vector3f(sd).mul(dz * (float) Math.cos(beta))).normalize();
                Vector3f root = new Vector3f(pos).add(new Vector3f(up).mul(0.1f * size))
                        .add(new Vector3f(sd).mul(side * 0.13f * size)).add(new Vector3f(f).mul((0.15f - 0.045f * i) * size));
                float len = size * (0.5f + 0.55f * (float) Math.sin(Math.PI * (i + 1.5f) / 10.5f));
                feather(vc, m, root, dir, new Vector3f(f), len, 0.16f * size, 0.18f, a, 1, 1, 1, emis);
            }
        }
    }

    /** Flor completa: pétalos en dos capas, centro de semillas y sépalos; kind 0 rosa, 1 amarilla, 2 blanca. */
    private static void flower(MultiBufferSource.BufferSource buffers, Matrix4f m, Vector3f c, Vector3f d, float size,
                               float bloom, float t, float seed, int kind, float a, float emis) {
        if (a < 0.02f || size < 0.01f) {
            return;
        }
        Vector3f dn = new Vector3f(d).normalize();
        Vector3f ref = Math.abs(dn.y) > 0.95f ? new Vector3f(1, 0, 0) : new Vector3f(0, 1, 0);
        Vector3f u = new Vector3f(dn).cross(ref).normalize();
        Vector3f v = new Vector3f(dn).cross(u).normalize();
        float hs = size * (0.3f + 0.7f * bloom);
        VertexConsumer pv = buffers.getBuffer(FxRenderTypes.solid(tex(kind == 1 ? "sf_petal" : "sf_petal_pink")));
        float cr = kind == 2 ? 1.25f : 1f;
        float cg = kind == 2 ? 1.25f : kind == 1 ? 1.15f : 1f;
        float cb = kind == 2 ? 1.25f : kind == 1 ? 0.55f : 1f;
        for (int i = 0; i < 18; i++) {
            SunflowerFx.petal(pv, m, c, u, v, dn, i * (float) Math.PI * 2 / 18, 1.6f, 4.0f, 0.62f, (1 - bloom) * 1.35f - 0.1f,
                    0.6f, bloom, t, hs, cr, cg, cb, a, emis, seed + i * 1.3f, "p");
        }
        for (int i = 0; i < 12; i++) {
            SunflowerFx.petal(pv, m, c, u, v, dn, (i + 0.5f) * (float) Math.PI * 2 / 12, 1.4f, 3.0f, 0.55f,
                    (1 - bloom) * 1.35f + 0.35f, 0.9f, bloom, t, hs, cr, cg, cb, a, emis, seed + i * 2.1f, "p");
        }
        VertexConsumer dv = buffers.getBuffer(FxRenderTypes.solid(tex("sf_disc")));
        final float rd = 1.5f;
        ParamMesh.surface(dv, m, (rho, phi, out) -> out.set(c)
                .add(new Vector3f(u).mul((float) Math.cos(phi) * rho * rd * hs))
                .add(new Vector3f(v).mul((float) Math.sin(phi) * rho * rd * hs))
                .add(new Vector3f(dn).mul(0.5f * rd * (1 - rho * rho) * hs)), 5, 20, 0, 1, 0, (float) (Math.PI * 2), (rho, phi, out) -> {
            out[0] = 0.5f + 0.5f * rho * (float) Math.cos(phi);
            out[1] = 0.5f + 0.5f * rho * (float) Math.sin(phi);
        }, kind == 2 ? 1.3f : 1f, 1f, 0.8f, a, emis);
    }

    private static float fade(float t, Inst in, float inT, float outT) {
        return ss(t / inT) * (1 - ss((t - (in.life - outT)) / outT));
    }

    private static void stemTo(VertexConsumer vc, Matrix4f m, Vector3f from, Vector3f to, float bend, float rad, float g, float seed) {
        final Vector3f dd = new Vector3f(to).sub(from);
        final Vector3f side = new Vector3f(dd.z, 0, -dd.x);
        if (side.lengthSquared() > 1e-4f) {
            side.normalize();
        }
        tube(vc, m, (s, out) -> out.set(from).add(new Vector3f(dd).mul(s * g))
                        .add(new Vector3f(side).mul((float) Math.sin(Math.PI * s) * bend * g)),
                s -> rad * (1 - 0.35f * s) * Math.min(1, g * 3), 14, 6, 1.2f, 0.85f, 1f, 0.7f, 1f, 0.1f);
    }

    // =====================================================================
    //  PLANTAS
    // =====================================================================
    private static void poste(MultiBufferSource.BufferSource buffers, Matrix4f m, Vector3f camL, Vector3f bl, float t, Inst in) {
        float g = fade(t, in, 10, 12);
        if (g < 0.02f) {
            return;
        }
        float H = bl.y + 0.35f;
        Vector3f from = new Vector3f(0, H - 0.2f, 0);
        Vector3f to = new Vector3f(0, H + 1.0f, 0);
        VertexConsumer vc = buffers.getBuffer(FxRenderTypes.solid(tex("sf_stem")));
        stemTo(vc, m, from, to, 0.18f, 0.05f, ss(t / 8f), in.seed);
        VertexConsumer lvc = buffers.getBuffer(FxRenderTypes.solid(tex("sf_leaf")));
        leaf(lvc, m, new Vector3f(0, H + 0.25f, 0), new Vector3f(0.9f, 0.3f, 0.2f).normalize(), new Vector3f(-0.2f, 0, 0.9f).normalize(),
                0.5f * g, 0.2f * g, 0.5f, t, 1, 0.2f);
        Vector3f c = new Vector3f(0, H + 1.05f + (float) Math.sin(t * 0.2f + in.seed) * 0.04f, 0);
        Vector3f d = new Vector3f(camL).sub(c).normalize();
        flower(buffers, m, c, d, 0.085f, ss((t - 3) / 9f), t, in.seed, ((int) in.seed) % 3, g, 0.2f);
        VertexConsumer gv = buffers.getBuffer(FxRenderTypes.additive(tex("sf_glow")));
        SunflowerFx.billboard(gv, m, c, camL, 1.0f * g, 0, 255, 190, 230, (int) (110 * g));
        // pilar de luz suave sobre la flor
        VertexConsumer bv = buffers.getBuffer(FxRenderTypes.additive(tex("sf_beam")));
        prism(bv, m, new Vector3f(0, H, 0), new Vector3f(0, 1, 0), 4.5f, 0.1f * g, 0.5f, 1f, 0.7f, 0.9f, t);
    }

    private static void cortina(MultiBufferSource.BufferSource buffers, Matrix4f m, Vector3f camL, float t, Inst in) {
        float g = fade(t, in, 8, 10);
        if (g < 0.02f) {
            return;
        }
        VertexConsumer vc = buffers.getBuffer(FxRenderTypes.solid(tex("sf_stem")));
        VertexConsumer lvc = buffers.getBuffer(FxRenderTypes.solid(tex("sf_leaf")));
        for (int i = 0; i < 6; i++) {
            final float ph = i * (float) Math.PI * 2 / 6 + t * 0.12f;
            tube(vc, m, (s, out) -> {
                float ang = ph + s * 3.2f;
                float r = 1.15f + 0.15f * (float) Math.sin(s * 9 + ph);
                out.set((float) Math.cos(ang) * r, 0.05f + s * 2.3f * g, (float) Math.sin(ang) * r);
            }, s -> 0.045f * g, 28, 5, 3f, 0.8f, 1f, 0.75f, 1f, 0.1f);
            for (int k = 0; k < 3; k++) {
                float s = 0.2f + k * 0.3f;
                float ang = ph + s * 3.2f;
                Vector3f at = new Vector3f((float) Math.cos(ang) * 1.15f, 0.05f + s * 2.3f * g, (float) Math.sin(ang) * 1.15f);
                Vector3f outd = new Vector3f((float) Math.cos(ang), 0.2f, (float) Math.sin(ang)).normalize();
                leaf(lvc, m, at, outd, new Vector3f(0, 1, 0).cross(outd).normalize(), 0.36f * g, 0.13f * g, 0.5f, t + k, 1, 0.1f);
                if (k == 1) {
                    Vector3f c = new Vector3f(at).add(new Vector3f(outd).mul(0.08f));
                    flower(buffers, m, c, outd, 0.045f, ss((t - 4 - i) / 8f), t, in.seed + i, i % 3, g, 0.25f);
                }
            }
        }
        // anillos de pétalos flotantes (escudo)
        VertexConsumer pv = buffers.getBuffer(FxRenderTypes.solid(tex("sf_petal_pink")));
        for (int ring = 0; ring < 2; ring++) {
            float y = 0.45f + ring * 1.15f;
            for (int i = 0; i < 12; i++) {
                float ang = i * (float) Math.PI * 2 / 12 + t * (ring == 0 ? 0.09f : -0.07f);
                Vector3f c = new Vector3f((float) Math.cos(ang) * 1.5f, y + (float) Math.sin(t * 0.15f + i) * 0.06f, (float) Math.sin(ang) * 1.5f);
                Vector3f out = new Vector3f((float) Math.cos(ang), 0, (float) Math.sin(ang));
                SunflowerFx.petal(pv, m, c, new Vector3f(0, 1, 0), new Vector3f(out).cross(0, 1, 0).normalize(), out, 0, 0f, 2.4f, 0.55f,
                        0.2f, 0.4f, 1f, t, 0.12f, 1, 1, 1, g, 0.35f, i, "p");
            }
        }
        VertexConsumer gv = buffers.getBuffer(FxRenderTypes.additive(tex("sf_glow")));
        SunflowerFx.billboard(gv, m, new Vector3f(0, 1.0f, 0), camL, 2.0f * g, 0, 255, 180, 230, (int) (45 * g));
    }

    /** Cesta: un cuenco de enredaderas tejidas con borde florido y flores que flotan hacia arriba. */
    private static void cesta(MultiBufferSource.BufferSource buffers, Matrix4f m, Vector3f camL, float t, Inst in) {
        float gAll = fade(t, in, 16, 18);
        if (gAll < 0.02f) {
            return;
        }
        VertexConsumer vc = buffers.getBuffer(FxRenderTypes.solid(tex("sf_stem")));
        VertexConsumer lvc = buffers.getBuffer(FxRenderTypes.solid(tex("sf_leaf")));
        final float grow = ss(t / 16f);
        final float H = 2.3f;
        // costillas verticales tejidas (se curvan hacia afuera como un cuenco)
        int ribs = 18;
        for (int i = 0; i < ribs; i++) {
            final float a0 = i * (float) Math.PI * 2 / ribs;
            final float wv = (i % 2 == 0) ? 1 : -1;
            tube(vc, m, (u, out) -> {
                float r = 2.6f + 2.7f * (float) Math.pow(u, 0.75f);
                float aa = a0 + u * 0.55f * wv;
                float weave = (float) Math.sin(u * 14f) * 0.09f * wv;
                out.set((float) Math.cos(aa) * (r + weave), u * H * grow, (float) Math.sin(aa) * (r + weave));
            }, u -> 0.075f * gAll, 18, 5, 3f, 0.75f, 0.95f, 0.65f, 1f, 0.1f);
        }
        // aros horizontales que entran y salen entre las costillas
        for (int k = 0; k < 4; k++) {
            final float u = 0.18f + k * 0.24f;
            final float ph = k * 0.7f;
            final float r0 = 2.6f + 2.7f * (float) Math.pow(u, 0.75f);
            tube(vc, m, (s, out) -> {
                float aa = s * (float) Math.PI * 2;
                float rr = r0 + (float) Math.sin(aa * ribs + ph * 3) * 0.1f;
                out.set((float) Math.cos(aa) * rr, u * H * grow, (float) Math.sin(aa) * rr);
            }, s -> 0.07f * gAll, 96, 5, 14f, 0.7f, 0.9f, 0.6f, 1f, 0.1f);
        }
        // borde grueso con flores y hojas
        final float rimR = 5.3f;
        tube(vc, m, (s, out) -> {
            float aa = s * (float) Math.PI * 2;
            out.set((float) Math.cos(aa) * rimR, H * grow + (float) Math.sin(aa * 6) * 0.06f, (float) Math.sin(aa) * rimR);
        }, s -> 0.16f * gAll, 120, 6, 18f, 0.8f, 1f, 0.7f, 1f, 0.1f);
        int nf = 26;
        for (int i = 0; i < nf; i++) {
            float ang = i * (float) Math.PI * 2 / nf;
            float gi = ss((t - i * 0.5f) / 12f) * gAll;
            if (gi < 0.02f) {
                continue;
            }
            float ca = (float) Math.cos(ang);
            float sa = (float) Math.sin(ang);
            Vector3f at = new Vector3f(ca * rimR, H * grow + 0.05f, sa * rimR);
            Vector3f out = new Vector3f(ca, 0.7f, sa).normalize();
            if (i % 3 == 2) {
                leaf(lvc, m, at, out, new Vector3f(-sa, 0, ca), 0.8f * gi, 0.3f * gi, 0.5f, t + i, 1, 0.1f);
            } else {
                flower(buffers, m, at.add(0, 0.12f, 0), out, 0.13f + 0.05f * (i % 2), ss((t - 6 - i * 0.5f) / 10f), t, in.seed + i * 3, i % 3, gi, 0.25f);
            }
        }
        // asa: arco de enredadera con flores
        tube(vc, m, (s, out) -> {
            float aa = s * (float) Math.PI;
            out.set((float) Math.cos(aa) * rimR, H * grow + (float) Math.sin(aa) * 3.4f * grow, 0);
        }, s -> 0.13f * gAll, 40, 6, 6f, 0.85f, 1f, 0.7f, 1f, 0.1f);
        for (int k = 1; k < 7; k++) {
            float aa = k * (float) Math.PI / 7;
            Vector3f at = new Vector3f((float) Math.cos(aa) * rimR, H * grow + (float) Math.sin(aa) * 3.4f * grow, 0);
            flower(buffers, m, at, new Vector3f(0, 0, 1), 0.14f, ss((t - 10 - k) / 10f), t, in.seed + k * 5, k % 3, gAll, 0.25f);
        }
        // flores que brotan del centro y suben girando
        for (int i = 0; i < 14; i++) {
            float ph = (t * 0.018f + i / 14f) % 1f;
            float ang = i * 2.4f + t * 0.03f;
            float rr = 0.4f + 3.6f * (float) Math.abs(Math.sin(i * 1.7f));
            Vector3f c = new Vector3f((float) Math.cos(ang) * rr, 0.3f + ph * 3.2f, (float) Math.sin(ang) * rr);
            float gi = ss(ph * 5f) * (1 - ss((ph - 0.75f) * 4f)) * gAll * grow;
            if (gi > 0.03f) {
                flower(buffers, m, c, new Vector3f(0, 1, 0.2f).normalize(), 0.08f, 1f, t, in.seed + i, i % 3, gi, 0.35f);
            }
        }
        VertexConsumer gv = buffers.getBuffer(FxRenderTypes.additive(tex("sf_glow")));
        SunflowerFx.billboard(gv, m, new Vector3f(0, 1.0f, 0), camL, 8f * gAll, 0, 190, 255, 190, (int) (45 * gAll));
    }

    private static void tunica(MultiBufferSource.BufferSource buffers, Matrix4f m, Vector3f camL, float t, Inst in) {
        float g = fade(t, in, 14, 20);
        if (g < 0.02f) {
            return;
        }
        float yaw = in.follow != null ? (float) Math.toRadians(-in.follow.getYRot()) : 0;
        VertexConsumer pv = buffers.getBuffer(FxRenderTypes.solid(tex("sf_petal_pink")));
        VertexConsumer pv2 = buffers.getBuffer(FxRenderTypes.solid(tex("sf_petal2")));
        float bloom = ss(t / 18f);
        // falda de pétalos en tres capas
        float[][] lay = {{0.95f, 0.30f, 0.20f, -1.25f}, {0.88f, 0.26f, 0.22f, -1.05f}, {0.80f, 0.22f, 0.24f, -0.85f}};
        for (int j = 0; j < 3; j++) {
            int cnt = 16 - j * 2;
            for (int i = 0; i < cnt; i++) {
                float ang = i * (float) Math.PI * 2 / cnt + j * 0.2f + yaw * 0.3f + (float) Math.sin(t * 0.05f + i) * 0.03f;
                SunflowerFx.petal(j == 1 ? pv2 : pv, m, new Vector3f(0, lay[j][0], 0), new Vector3f(1, 0, 0), new Vector3f(0, 0, 1),
                        new Vector3f(0, 1, 0), ang, lay[j][1] * 10 * 0.5f, 5.5f, 0.75f, lay[j][3] * bloom + (1 - bloom) * 0.4f, 0.5f,
                        bloom, t, 0.14f, 1, 1, 1, g, 0.3f, i + j * 7, "p");
            }
        }
        // corpiño: pétalos ascendentes ceñidos
        for (int i = 0; i < 10; i++) {
            float ang = i * (float) Math.PI * 2 / 10;
            SunflowerFx.petal(pv, m, new Vector3f(0, 1.0f, 0), new Vector3f(1, 0, 0), new Vector3f(0, 0, 1), new Vector3f(0, 1, 0), ang,
                    1.2f, 2.8f, 0.5f, 1.35f * bloom, 0.1f, bloom, t, 0.14f, 1.1f, 1.1f, 1.1f, g, 0.35f, i, "p");
        }
        // enredaderas con flores subiendo en espiral
        VertexConsumer vc = buffers.getBuffer(FxRenderTypes.solid(tex("sf_stem")));
        VertexConsumer lvc = buffers.getBuffer(FxRenderTypes.solid(tex("sf_leaf")));
        for (int i = 0; i < 2; i++) {
            final float ph = i * (float) Math.PI + t * 0.04f;
            tube(vc, m, (s, out) -> {
                float ang = ph + s * 9f;
                float r = 0.46f - 0.12f * s;
                out.set((float) Math.cos(ang) * r, 0.1f + s * 1.5f * bloom, (float) Math.sin(ang) * r);
            }, s -> 0.035f * g, 40, 5, 4f, 0.8f, 1f, 0.75f, 1f, 0.1f);
            for (int k = 0; k < 5; k++) {
                float s = 0.15f + k * 0.17f;
                float ang = ph + s * 9f;
                float r = 0.46f - 0.12f * s;
                Vector3f at = new Vector3f((float) Math.cos(ang) * r, 0.1f + s * 1.5f * bloom, (float) Math.sin(ang) * r);
                Vector3f outd = new Vector3f((float) Math.cos(ang), 0.15f, (float) Math.sin(ang)).normalize();
                if (k % 2 == 0) {
                    flower(buffers, m, new Vector3f(at).add(new Vector3f(outd).mul(0.05f)), outd, 0.035f, bloom, t, in.seed + k + i * 7, (k + i) % 3, g, 0.25f);
                } else {
                    leaf(lvc, m, at, outd, new Vector3f(0, 1, 0).cross(outd).normalize(), 0.3f * g, 0.11f * g, 0.5f, t, 1, 0.1f);
                }
            }
        }
        // corona de flores
        for (int i = 0; i < 7; i++) {
            float ang = i * (float) Math.PI * 2 / 7 + t * 0.01f;
            Vector3f c = new Vector3f((float) Math.cos(ang) * 0.3f, 2.1f, (float) Math.sin(ang) * 0.3f);
            flower(buffers, m, c, new Vector3f((float) Math.cos(ang), 0.8f, (float) Math.sin(ang)), 0.03f, bloom, t, i * 3.3f, i % 3, g, 0.3f);
        }
        VertexConsumer gv = buffers.getBuffer(FxRenderTypes.additive(tex("sf_glow")));
        SunflowerFx.billboard(gv, m, new Vector3f(0, 1.1f, 0), camL, 2.4f * g, 0, 255, 190, 235, (int) (50 * g));
    }

    // =====================================================================
    //  CUERVOS
    // =====================================================================
    private static void plumas(MultiBufferSource.BufferSource buffers, Matrix4f m, Vector3f camL, Vector3f bl, float t, Inst in) {
        float L = Math.max(0.5f, bl.length());
        Vector3f d = new Vector3f(bl).normalize();
        float fly = ss(t / 5.5f);
        float a = 1 - ss((t - (in.life - 5)) / 5f);
        if (a < 0.02f) {
            return;
        }
        Vector3f up = Math.abs(d.y) > 0.95f ? new Vector3f(1, 0, 0) : new Vector3f(0, 1, 0);
        Vector3f vane = new Vector3f(d).cross(up).normalize();
        VertexConsumer fv = buffers.getBuffer(FxRenderTypes.solid(tex("sf_feather")));
        VertexConsumer gv = buffers.getBuffer(FxRenderTypes.additive(tex("sf_glow")));
        // estela: copias tenues detrás
        for (int k = 4; k >= 0; k--) {
            float fk = Math.max(0, fly - k * 0.06f);
            Vector3f p = new Vector3f(d).mul(L * fk);
            if (k > 0) {
                SunflowerFx.billboard(gv, m, p, camL, 0.7f - k * 0.1f, 0, 160, 90, 255, (int) (110 * a * (1 - k * 0.2f)));
            }
        }
        Vector3f root = new Vector3f(d).mul(L * fly - 1.5f * (1 - fly * 0.0f));
        float spin = (1 - fly) * 6f + t * 0.1f;
        Vector3f vv = new Vector3f(vane).mul((float) Math.cos(spin)).add(new Vector3f(up).mul((float) Math.sin(spin) * 0.6f)).normalize();
        feather(fv, m, root, d, vv, 1.7f, 0.2f, 0.0f, a, 1, 1, 1, 0.3f);
        // pluma secundaria más pequeña en el lado
        feather(fv, m, new Vector3f(root).add(new Vector3f(d).mul(0.6f)), new Vector3f(d).add(new Vector3f(vv).mul(0.18f)).normalize(), vv, 0.9f, 0.13f, 0.0f, a, 1, 1, 1, 0.3f);
        SunflowerFx.billboard(gv, m, new Vector3f(d).mul(L * fly), camL, 1.1f, 0, 170, 100, 255, (int) (160 * a));
    }

    private static void ojo(MultiBufferSource.BufferSource buffers, Matrix4f m, Vector3f camL, float t, Inst in) {
        float g = fade(t, in, 8, 14);
        if (g < 0.02f) {
            return;
        }
        // ojo de cuervo 2D (siempre mira a la cámara) con aureola violeta
        VertexConsumer gv = buffers.getBuffer(FxRenderTypes.additive(tex("sf_glow")));
        Vector3f c = new Vector3f(0, 0.25f + (float) Math.sin(t * 0.12f) * 0.08f, 0);
        float pulse = 1 + 0.06f * (float) Math.sin(t * 0.3f);
        SunflowerFx.billboard(gv, m, c, camL, 1.5f * g * pulse, 0, 150, 60, 230, (int) (70 * g));
        VertexConsumer ev = buffers.getBuffer(FxRenderTypes.translucent(tex("circle_cuervos_star")));
        SunflowerFx.billboard(ev, m, c, camL, 0.95f * g * pulse, 0, 255, 255, 255, (int) (255 * g));
        // cuervo que da vueltas sobre el marcado
        VertexConsumer fv = buffers.getBuffer(FxRenderTypes.solid(tex("sf_feather")));
        float ang = t * 0.16f;
        float r = 1.25f;
        Vector3f p = new Vector3f((float) Math.cos(ang) * r, 0.9f + (float) Math.sin(t * 0.3f) * 0.1f, (float) Math.sin(ang) * r);
        Vector3f f = new Vector3f(-(float) Math.sin(ang), 0, (float) Math.cos(ang));
        Vector3f sd = new Vector3f(f).cross(0, 1, 0).normalize();
        crow(fv, m, p, f, new Vector3f(0, 1, 0), sd, 0.55f * g, (float) Math.sin(t * 0.7f) * 0.8f, g, 0.15f);
    }

    private static void bandada(MultiBufferSource.BufferSource buffers, Matrix4f m, Vector3f camL, Vector3f bl, float t, Inst in) {
        float L = Math.max(0.5f, bl.length());
        Vector3f d = new Vector3f(bl).normalize();
        Vector3f up0 = Math.abs(d.y) > 0.95f ? new Vector3f(1, 0, 0) : new Vector3f(0, 1, 0);
        Vector3f sd = new Vector3f(d).cross(up0).normalize();
        Vector3f up = new Vector3f(sd).cross(d).normalize();
        float a = 1 - ss((t - (in.life - 5)) / 5f);
        if (a < 0.02f) {
            return;
        }
        VertexConsumer fv = buffers.getBuffer(FxRenderTypes.solid(tex("sf_feather")));
        VertexConsumer sv = buffers.getBuffer(FxRenderTypes.translucent(tex("sf_glow")));
        for (int i = 0; i < 11; i++) {
            float s = Math.min(1.15f, ss(t / 11f) * 1.2f - i * 0.025f);
            if (s < 0) {
                continue;
            }
            float ang = i * 2.1f + t * 0.5f;
            float rr = 0.9f * (1 - 0.35f * ss(s)) * (0.5f + 0.5f * (float) Math.sin(Math.PI * Math.min(1, s)));
            Vector3f p = new Vector3f(d).mul(L * s).add(new Vector3f(sd).mul((float) Math.cos(ang) * rr))
                    .add(new Vector3f(up).mul((float) Math.sin(ang) * rr));
            crow(fv, m, p, d, up, sd, 0.5f, (float) Math.sin(t * 0.9f + i) * 0.9f, a, 0.12f);
            SunflowerFx.billboard(sv, m, new Vector3f(p).sub(new Vector3f(d).mul(0.8f)), camL, 0.65f, 0, 40, 15, 70, (int) (120 * a));
        }
        VertexConsumer gv = buffers.getBuffer(FxRenderTypes.additive(tex("sf_glow")));
        SunflowerFx.billboard(gv, m, new Vector3f(d).mul(L * Math.min(1, ss(t / 11f))), camL, 1.8f, 0, 150, 90, 255, (int) (70 * a));
    }

    private static void peste(MultiBufferSource.BufferSource buffers, Matrix4f m, Vector3f camL, float t, Inst in) {
        float g = fade(t, in, 8, 14);
        if (g < 0.02f) {
            return;
        }
        VertexConsumer sv = buffers.getBuffer(FxRenderTypes.translucent(tex("sf_glow")));
        for (int i = 0; i < 9; i++) {
            float ang = i * 0.7f + t * 0.1f * (i % 2 == 0 ? 1 : -1);
            float r = 0.35f + 0.25f * (i % 3);
            Vector3f c = new Vector3f((float) Math.cos(ang) * r, -0.5f + i * 0.14f + (float) Math.sin(t * 0.1f + i) * 0.08f, (float) Math.sin(ang) * r);
            SunflowerFx.billboard(sv, m, c, camL, 0.8f * g, 0, 45, 10, 70, (int) (150 * g));
        }
        // zarcillos con espinas que se enroscan
        VertexConsumer vc = buffers.getBuffer(FxRenderTypes.solid(tex("sf_feather")));
        for (int i = 0; i < 6; i++) {
            final float ph = i * 1.047f + t * 0.08f;
            tube(vc, m, (s, out) -> {
                float ang = ph + s * 5f;
                float r = 0.2f + 0.8f * s;
                out.set((float) Math.cos(ang) * r, -0.6f + s * 1.5f + (float) Math.sin(t * 0.2f + ph) * 0.05f, (float) Math.sin(ang) * r);
            }, s -> 0.06f * (1 - s) * g, 24, 5, 3f, 1f, 1f, 1f, g, 0.25f);
        }
        VertexConsumer gv = buffers.getBuffer(FxRenderTypes.additive(tex("sf_glow")));
        SunflowerFx.billboard(gv, m, new Vector3f(0, 0.2f, 0), camL, 1.2f * g, 0, 130, 255, 90, (int) (40 * g));
        // cuervos que sobrevuelan
        VertexConsumer fv = buffers.getBuffer(FxRenderTypes.solid(tex("sf_feather")));
        for (int i = 0; i < 3; i++) {
            float ang = t * 0.14f + i * 2.094f;
            Vector3f p = new Vector3f((float) Math.cos(ang) * 1.5f, 1.0f + i * 0.2f, (float) Math.sin(ang) * 1.5f);
            Vector3f f = new Vector3f(-(float) Math.sin(ang), 0, (float) Math.cos(ang));
            crow(fv, m, p, f, new Vector3f(0, 1, 0), new Vector3f(f).cross(0, 1, 0).normalize(), 0.45f * g, (float) Math.sin(t * 0.8f + i) * 0.8f, g, 0.1f);
        }
    }

    private static void remedio(MultiBufferSource.BufferSource buffers, Matrix4f m, Vector3f camL, float t, Inst in) {
        float g = fade(t, in, 6, 14);
        if (g < 0.02f) {
            return;
        }
        VertexConsumer lvc = buffers.getBuffer(FxRenderTypes.solid(tex("sf_leaf")));
        for (int i = 0; i < 14; i++) {
            float s = ((t * 0.045f + i / 14f) % 1f);
            float ang = i * 1.9f + s * 7f;
            float r = 0.75f * (1 - 0.4f * s);
            Vector3f at = new Vector3f((float) Math.cos(ang) * r, 0.1f + s * 2.2f, (float) Math.sin(ang) * r);
            Vector3f fwd = new Vector3f(-(float) Math.sin(ang), 0.5f, (float) Math.cos(ang)).normalize();
            leaf(lvc, m, at, fwd, new Vector3f(fwd).cross(0, 1, 0).normalize(), 0.32f * g, 0.12f * g, 0.5f, t + i, 1, 0.6f);
        }
        VertexConsumer gv = buffers.getBuffer(FxRenderTypes.additive(tex("sf_glow")));
        SunflowerFx.billboard(gv, m, new Vector3f(0, 1.0f, 0), camL, 2.0f * g, 0, 140, 255, 170, (int) (22 * g));
        SunflowerFx.billboard(gv, m, new Vector3f(0, 1.0f, 0), camL, 1.1f * g, 0, 190, 130, 255, (int) (28 * g));
        VertexConsumer bv = buffers.getBuffer(FxRenderTypes.additive(tex("sf_beam")));
        prism(bv, m, new Vector3f(0, 0, 0), new Vector3f(0, 1, 0), 2.6f, 0.4f * g, 0.14f, 0.6f, 1f, 0.7f, t);
    }

    private static void torbellino(MultiBufferSource.BufferSource buffers, Matrix4f m, Vector3f camL, float t, Inst in) {
        float g = fade(t, in, 10, 14);
        if (g < 0.02f) {
            return;
        }
        VertexConsumer fv = buffers.getBuffer(FxRenderTypes.solid(tex("sf_feather")));
        for (int i = 0; i < 12; i++) {
            float ang = t * 0.2f + i * (float) Math.PI * 2 / 12 * 1.0f;
            float h = 0.3f + ((i * 0.23f + t * 0.012f) % 1f) * 2.3f;
            float r = 1.5f + 0.9f * (h / 2.6f);
            Vector3f p = new Vector3f((float) Math.cos(ang) * r, h, (float) Math.sin(ang) * r);
            Vector3f f = new Vector3f(-(float) Math.sin(ang), 0.08f, (float) Math.cos(ang)).normalize();
            Vector3f sd = new Vector3f(f).cross(0, 1, 0).normalize();
            Vector3f up = new Vector3f(sd).cross(f).normalize();
            crow(fv, m, p, f, up, sd, 1.05f * g, (float) Math.sin(t * 0.8f + i) * 0.9f, g, 0.3f);
        }
        VertexConsumer sv = buffers.getBuffer(FxRenderTypes.translucent(tex("sf_glow")));
        for (int i = 0; i < 12; i++) {
            float ang = t * 0.2f + i * (float) Math.PI * 2 / 12 * 1.0f;
            float h = 0.3f + ((i * 0.23f + t * 0.012f) % 1f) * 2.3f;
            float r = 1.5f + 0.9f * (h / 2.6f);
            Vector3f p = new Vector3f((float) Math.cos(ang) * r, h, (float) Math.sin(ang) * r);
            Vector3f f = new Vector3f(-(float) Math.sin(ang), 0.08f, (float) Math.cos(ang)).normalize();
            SunflowerFx.billboard(sv, m, new Vector3f(p).sub(new Vector3f(f).mul(1.0f)), camL, 0.45f, 0, 40, 15, 70, (int) (110 * g));
        }
        for (int i = 0; i < 10; i++) {
            float ang = -t * 0.12f + i * 0.9f;
            float h = 0.2f + i * 0.26f;
            float r = 0.9f + 0.7f * h / 2.6f;
            SunflowerFx.billboard(sv, m, new Vector3f((float) Math.cos(ang) * r, h, (float) Math.sin(ang) * r), camL, 0.9f * g, 0, 35, 12, 60, (int) (70 * g));
        }
        VertexConsumer gv = buffers.getBuffer(FxRenderTypes.additive(tex("sf_glow")));
        SunflowerFx.billboard(gv, m, new Vector3f(0, 1.1f, 0), camL, 2.6f * g, 0, 140, 80, 255, (int) (35 * g));
    }

    // ---- Doctor Cuervo: alas enormes de cuervo en la espalda, con frascos de remedio y peste orbitando ----
    private static void doctor(MultiBufferSource.BufferSource buffers, Matrix4f m, Vector3f camL, float t, Inst in, float partial) {
        float g = fade(t, in, 16, 20);
        if (g < 0.02f) {
            return;
        }
        float yaw = in.follow != null ? (float) Math.toRadians(Mth.rotLerp(partial, ((net.minecraft.world.entity.LivingEntity) in.follow).yBodyRotO,
                ((net.minecraft.world.entity.LivingEntity) in.follow).yBodyRot)) : 0;
        final Vector3f f = new Vector3f(-(float) Math.sin(yaw), 0, (float) Math.cos(yaw));
        final Vector3f up = new Vector3f(0, 1, 0);
        final Vector3f sd = new Vector3f(f).cross(up).normalize();
        float open = ss(t / 14f);
        float flap = (float) Math.sin(t * 0.16f) * 0.35f + 0.55f;
        VertexConsumer fv = buffers.getBuffer(FxRenderTypes.solid(tex("sf_feather")));
        for (int side = -1; side <= 1; side += 2) {
            // brazo del ala: hueso curvo
            for (int row = 0; row < 3; row++) {
                int n = row == 0 ? 11 : row == 1 ? 9 : 7;
                for (int i = 0; i < n; i++) {
                    float k = i / (float) (n - 1);
                    float psi = 0.15f + k * (1.45f - row * 0.25f);
                    float beta = (flap + 0.5f) * open * (1 + 0.25f * k) - 0.15f * k + row * 0.08f;
                    Vector3f dir = new Vector3f(f).mul(-(float) Math.sin(psi)).add(new Vector3f(up).mul((float) Math.sin(beta) * 0.9f * (0.3f + k) * (float) Math.cos(psi)))
                            .add(new Vector3f(sd).mul(side * (float) Math.cos(psi) * (float) Math.cos(beta))).normalize();
                    Vector3f root = new Vector3f(0, 1.35f - row * 0.12f, 0).add(new Vector3f(f).mul(-0.22f - row * 0.03f))
                            .add(new Vector3f(sd).mul(side * 0.18f));
                    float len = (1.9f - row * 0.45f) * (0.55f + 0.5f * (float) Math.sin(Math.PI * (k * 0.9f + 0.1f))) * open;
                    feather(fv, m, root, dir, new Vector3f(f), len, 0.27f - row * 0.04f, 0.22f, g, 1, 1, 1, 0.12f + row * 0.03f);
                }
            }
        }
        // frascos de remedio que orbitan
        VertexConsumer wv = buffers.getBuffer(FxRenderTypes.solid(tex("sf_white")));
        VertexConsumer glass = buffers.getBuffer(FxRenderTypes.translucent(tex("sf_white")));
        for (int i = 0; i < 3; i++) {
            float ang = t * 0.07f + i * 2.094f;
            Vector3f c = new Vector3f((float) Math.cos(ang) * 1.1f, 1.5f + (float) Math.sin(t * 0.1f + i) * 0.15f, (float) Math.sin(ang) * 1.1f);
            ellipsoid(glass, m, c, new Vector3f(1, 0, 0), new Vector3f(0, 1, 0), new Vector3f(0, 0, 1), 0.1f * g, 0.13f * g, 0.1f * g, 0.45f * g, 0.3f);
            ellipsoid(wv, m, new Vector3f(c).add(0, -0.03f * g, 0), new Vector3f(1, 0, 0), new Vector3f(0, 1, 0), new Vector3f(0, 0, 1),
                    0.075f * g, 0.08f * g, 0.075f * g, g, 0.8f);
            ellipsoid(wv, m, new Vector3f(c).add(0, 0.16f * g, 0), new Vector3f(1, 0, 0), new Vector3f(0, 1, 0), new Vector3f(0, 0, 1),
                    0.03f * g, 0.05f * g, 0.03f * g, g, 0.0f);
        }
        VertexConsumer gv = buffers.getBuffer(FxRenderTypes.additive(tex("sf_glow")));
        SunflowerFx.billboard(gv, m, new Vector3f(0, 1.3f, 0), camL, 2.4f * g, 0, 150, 80, 255, (int) (28 * g));
    }

    // ---- Noche de Mil Alas: el lanzador se vuelve una nube de cuervos; al final se dispersan ----
    private static void noche(MultiBufferSource.BufferSource buffers, Matrix4f m, Vector3f camL, float t, Inst in) {
        float g = fade(t, in, 12, 30);
        if (g < 0.02f) {
            return;
        }
        float spread = ss((t - 30) / 60f);
        LOD = true;
        VertexConsumer fv = buffers.getBuffer(FxRenderTypes.solid(tex("sf_feather")));
        // bandadas por toda el área: empiezan junto al lanzador y se reparten hasta 54 bloques
        int n = 44;
        for (int i = 0; i < n; i++) {
            float k = i / (float) n;
            float rr = (4f + 50f * (float) Math.sqrt((k * 7.7f) % 1f)) * (0.1f + 0.9f * spread);
            float ang = t * (0.012f + 0.006f * (i % 3)) * (i % 2 == 0 ? 1 : -1) + i * 2.4f;
            float h = 5f + ((k * 13.1f) % 1f) * 28f + (float) Math.sin(t * 0.05f + i) * 2f;
            Vector3f p = new Vector3f((float) Math.cos(ang) * rr, h, (float) Math.sin(ang) * rr);
            float dirSign = i % 2 == 0 ? 1 : -1;
            Vector3f f = new Vector3f(-(float) Math.sin(ang) * dirSign, 0.05f, (float) Math.cos(ang) * dirSign).normalize();
            Vector3f sd = new Vector3f(f).cross(0, 1, 0).normalize();
            Vector3f up = new Vector3f(sd).cross(f).normalize();
            crow(fv, m, p, f, up, sd, 1.6f * g, (float) Math.sin(t * 0.8f + i * 1.3f) * 0.9f, g, 0.35f);
        }
        LOD = false;
        // cuervo colosal de magia: se forma en lo alto y se lanza contra el suelo
        float form = ss((t - 70) / 90f);
        float dive = ss((t - 200) / 28f);
        if (form > 0.02f && t < 245) {
            float size = 24f * (0.3f + 0.7f * form);
            float ga = g * form * (1 - ss((t - 232) / 12f));
            Vector3f c = new Vector3f(0, 80f * (1 - dive) + 10f * dive, 0);
            Vector3f f = new Vector3f(0.6f, -1.4f * dive, 0.8f).normalize();
            Vector3f sd = new Vector3f(f).cross(0, 1, 0).normalize();
            Vector3f up = new Vector3f(sd).cross(f).normalize();
            float flap = (float) Math.sin(t * 0.18f) * (0.6f * (1 - dive) + 0.2f) + 0.4f * dive;
            crow(fv, m, c, f, up, sd, size, flap, ga * 0.75f, 0.9f);
            VertexConsumer gv = buffers.getBuffer(FxRenderTypes.additive(tex("sf_glow")));
            for (int i = 0; i < 26; i++) {
                float u = -1f + 2f * i / 25f;
                Vector3f q = new Vector3f(c).add(new Vector3f(f).mul(u * size * 0.45f))
                        .add(new Vector3f(sd).mul((float) Math.sin(i * 1.9f + t * 0.1f) * size * 0.5f * (1 - Math.abs(u))))
                        .add(0, (float) Math.cos(i * 1.3f) * size * 0.12f, 0);
                SunflowerFx.billboard(gv, m, q, camL, size * 0.22f, 0, 150, 60, 255, (int) (60 * ga));
            }
            SunflowerFx.billboard(gv, m, c, camL, size * 1.3f, 0, 140, 50, 230, (int) (80 * ga));
        }
        // onda oscura en el impacto
        float ti = t - 228;
        if (ti > 0 && ti < 40) {
            VertexConsumer rg = buffers.getBuffer(FxRenderTypes.additive(tex("sf_ring")));
            float rr = 4 + 36 * ss(ti / 34f);
            SunflowerFx.billboard(rg, m, new Vector3f(0, 0.3f, 0), camL, 0.01f, 0, 0, 0, 0, 0);
            Vector3f ctr = new Vector3f(0, 0.4f, 0);
            Vector3f ax = new Vector3f(rr, 0, 0);
            Vector3f az = new Vector3f(0, 0, rr);
            quadFlat(rg, m, ctr, ax, az, 160, 80, 255, (int) (230 * (1 - ss(ti / 40f))));
        }
    }

    private static void quadFlat(VertexConsumer vc, Matrix4f m, Vector3f c, Vector3f ax, Vector3f ay, int r, int g, int b, int a) {
        vc.vertex(m, c.x - ax.x - ay.x, c.y, c.z - ax.z - ay.z).color(r, g, b, a).uv(0, 1).endVertex();
        vc.vertex(m, c.x + ax.x - ay.x, c.y, c.z + ax.z - ay.z).color(r, g, b, a).uv(1, 1).endVertex();
        vc.vertex(m, c.x + ax.x + ay.x, c.y, c.z + ax.z + ay.z).color(r, g, b, a).uv(1, 0).endVertex();
        vc.vertex(m, c.x - ax.x + ay.x, c.y, c.z - ax.z + ay.z).color(r, g, b, a).uv(0, 0).endVertex();
    }
}
