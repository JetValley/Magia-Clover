package com.jetvalley.magiaclover.client.render;

import com.jetvalley.magiaclover.network.GambitFxPacket;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.List;

/**
 * Efectos 3D del libro de Marea: Aliento del Dragón (rayo con cabeza de dragón en la boca), Esfera Colosal que se mueve,
 * Corona de Gotas que orbita y Escamas de Cristal. Todo son mallas de agua con corriente visible, igual que el libro de Agua.
 * También dibuja los rayos de las cabezas de la Hidra (mismo rayo, más grueso y fijo en el espacio).
 */
final class TideFx {
    // ------------------------------------------------------------------ altas
    static void breath(GambitFxPacket p, List<WaterFx.Fx> list) {
        list.add(new Beam(p));
    }

    /** Rayo fijo que se actualiza cada tick (cabezas de aliento de la Hidra). */
    static void fixedBeam(GambitFxPacket p, List<WaterFx.Fx> list) {
        for (WaterFx.Fx f : list) {
            if (f instanceof Beam b && !b.follow && b.key == p.extra) {
                b.update(p);
                return;
            }
        }
        list.add(new Beam(p));
    }

    static void orb(GambitFxPacket p, List<WaterFx.Fx> list) {
        for (WaterFx.Fx f : list) {
            if (f instanceof Orb o && o.id == p.extra) {
                o.push(p);
                return;
            }
        }
        if (p.life >= 0) {
            list.add(new Orb(p));
        }
    }

    static void crown(GambitFxPacket p, List<WaterFx.Fx> list) {
        list.add(new Crown(p));
    }

    static void scales(GambitFxPacket p, List<WaterFx.Fx> list) {
        list.add(new Scales(p));
    }

    // ================================================================== ALIENTO
    static final class Beam extends WaterFx.Fx {
        final boolean follow;
        final boolean noHead;
        final int key;
        final float scale;
        final int total;
        Vec3 from;
        Vec3 end;
        int lastUpd;
        boolean ending;
        int endAge;

        Beam(GambitFxPacket p) {
            key = p.extra;
            follow = p.extra != 0 && p.dx == 0 && p.dy == 0 && p.dz == 0;
            scale = p.a > 0 ? p.a : 1f;
            noHead = p.b > 0.5f;
            total = Math.max(8, p.life);
            life = follow ? total + 7 : 100000;
            from = new Vec3(p.x, p.y, p.z);
            end = from.add(p.dx, p.dy, p.dz);
            pos = from;
        }

        void update(GambitFxPacket p) {
            from = new Vec3(p.x, p.y, p.z);
            end = from.add(p.dx, p.dy, p.dz);
            pos = from;
            lastUpd = age;
            ending = false;
            endAge = 0;
        }

        private boolean isSelfFirstPerson() {
            Entity self = Minecraft.getInstance().player;
            return follow && self != null && self.getId() == key && Minecraft.getInstance().options.getCameraType().isFirstPerson();
        }

        private Vec3[] ends(ClientLevel lv, float pt) {
            if (!follow) {
                return new Vec3[]{from, end};
            }
            Entity e = lv.getEntity(key);
            if (e == null) {
                return null;
            }
            Vec3 look = e.getViewVector(pt);
            Vec3 a = e.getEyePosition(pt).add(look.scale(0.7)).add(0, -0.3, 0);
            if (isSelfFirstPerson()) {
                a = a.add(look.scale(0.6)).add(0, -0.4, 0);
            }
            Vec3 b = a.add(look.scale(44));
            HitResult hr = lv.clip(new ClipContext(a, b, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, e));
            return new Vec3[]{a, hr.getType() == HitResult.Type.MISS ? b : hr.getLocation()};
        }

        @Override
        void tick(ClientLevel lv) {
            if (!follow) {
                if (age - lastUpd > 2) {
                    ending = true;
                }
                if (ending && ++endAge > 5) {
                    life = -1;
                    return;
                }
            }
            Vec3[] ab = ends(lv, 1f);
            if (ab == null) {
                return;
            }
            boolean fading = follow && age > total;
            if (!fading && !ending) {
                Vec3 b = ab[1];
                for (int i = 0; i < 3; i++) {
                    lv.addParticle(ParticleTypes.SPLASH, b.x + (Math.random() - 0.5) * 1.5 * scale, b.y + Math.random() * 0.8, b.z + (Math.random() - 0.5) * 1.5 * scale,
                            (Math.random() - 0.5) * 0.3, 0.2 + Math.random() * 0.2, (Math.random() - 0.5) * 0.3);
                }
            }
        }

        @Override
        void render(PoseStack ps, MultiBufferSource.BufferSource buf, Vec3 cam, float pt) {
            ClientLevel lv = Minecraft.getInstance().level;
            if (lv == null) {
                return;
            }
            Vec3[] ab = ends(lv, pt);
            if (ab == null) {
                return;
            }
            float t = time(pt);
            float grow = WaterMesh.ease(follow ? t / 5f : (age + pt) / 4f);
            float fade;
            if (follow) {
                fade = 1f - WaterMesh.smooth((t - total) / 6f);
            } else {
                fade = ending ? 1f - WaterMesh.smooth((endAge + pt) / 5f) : 1f;
            }
            if (fade <= 0.02f || grow <= 0.02f) {
                return;
            }
            Vec3 a = ab[0];
            Vec3 d3 = ab[1].subtract(a);
            final float len = (float) Math.max(0.5, d3.length()) * (follow ? Math.max(0.2f, grow) : 1f);
            Vec3 dir = d3.normalize();
            final Vector3f d = new Vector3f((float) dir.x, (float) dir.y, (float) dir.z);
            Vector3f n = new Vector3f();
            Vector3f b = new Vector3f();
            WaterFx.basis(dir, n, b);
            final float R = (0.5f + 1.0f * Math.min(1f, len / 20f)) * fade * scale;
            WaterFx.pop(ps, a, cam);
            Matrix4f m = ps.last().pose();
            WaterMesh.PathFn center = (s, out) -> {
                float dd = s * len;
                float sw = 0.18f * R * Mth.sin(s * 9f - t * 0.5f) * Math.min(1f, s * 4f);
                float sy = 0.14f * R * Mth.cos(s * 7f - t * 0.4f) * Math.min(1f, s * 4f);
                out.set(d.x * dd + n.x * sw + b.x * sy, d.y * dd + n.y * sw + b.y * sy, d.z * dd + n.z * sw + b.z * sy);
            };
            final boolean fp = isSelfFirstPerson();
            WaterMesh.RadFn rad = s -> {
                float base = fp ? 0.12f + 0.88f * WaterMesh.smooth(s * len / 11f) : 0.55f + 0.45f * WaterMesh.smooth(s * len / 7f);
                float tip = 1f - 0.25f * (float) Math.pow(s, 6);
                return R * base * tip * (1f + 0.09f * Mth.sin(s * len * 0.9f - t * 0.9f));
            };
            WaterMesh.Frames fr = new WaterMesh.Frames(center, 34);
            WaterMesh.tube(WaterMesh.trans(buf, WaterMesh.FLOW), m, fr, s -> rad.at(s) * 0.72f, 14, 34, 2, len / 3f, t * 2.2f, 1.4f, 0.10f, 0.36f, 0.88f, 0.92f * fade, 0.12f);
            WaterMesh.tube(WaterMesh.trans(buf, WaterMesh.CELLS), m, fr, rad, 20, 34, 5, len / 2.6f, t * 0.6f, 0f, 0.62f, 0.88f, 1f, 0.62f * fade, 0.16f);
            WaterMesh.tube(WaterMesh.add(buf, WaterMesh.FLOW), m, fr, s -> rad.at(s) * 1.32f, 12, 34, 2, len / 3.4f, t * 2.8f, -1.6f, 0.3f, 0.62f, 1f, 0.2f * fade, 0.2f);
            for (int j = 0; j < 3; j++) {
                final float ph = j * WaterMesh.TAU / 3f;
                final float turns = Math.max(2f, len / 4.5f);
                WaterMesh.PathFn helix = (s, out) -> {
                    center.at(s, out);
                    float rr = rad.at(s) * 1.16f;
                    float ang = s * WaterMesh.TAU * turns - t * 0.9f + ph;
                    float c = Mth.cos(ang) * rr;
                    float sn = Mth.sin(ang) * rr;
                    out.add(n.x * c + b.x * sn, n.y * c + b.y * sn, n.z * c + b.z * sn);
                };
                WaterMesh.tube(WaterMesh.add(buf, WaterMesh.FLOW), m, new WaterMesh.Frames(helix, 70), s -> 0.09f * R * (0.4f + 0.6f * Mth.sin(s * 3.14159f)) + 0.01f, 5, 70, 1, len / 1.6f, t * 3.4f, 0f, 0.92f, 0.98f, 1f, 0.9f * fade, 0.3f);
            }
            ps.popPose();
            // cabeza de dragón en la boca (se omite en primera persona para no tapar la vista)
            Entity self = Minecraft.getInstance().player;
            boolean firstPerson = follow && self != null && self.getId() == key && Minecraft.getInstance().options.getCameraType().isFirstPerson();
            if (!firstPerson && !noHead) {
                float hs = (follow ? 0.85f : 1.6f * scale) * fade * grow;
                Vector3f o = new Vector3f((float) (a.x - cam.x - dir.x * 2.5f * hs), (float) (a.y - cam.y - dir.y * 2.5f * hs), (float) (a.z - cam.z - dir.z * 2.5f * hs));
                ps.pushPose();
                Matrix4f m0 = ps.last().pose();
                WaterDragonFx.drawHead(buf, m0, o, d, new Vector3f(0, 1, 0), hs, t, fade, 0.7f + 0.08f * Mth.sin(t * 1.3f), follow ? 1 : 2);
                ps.popPose();
            }
            // salpicadura en el impacto
            WaterFx.pop(ps, ab[1], cam);
            Matrix4f m2 = ps.last().pose();
            float k = (t * 0.12f) % 1f;
            WaterMesh.crown(WaterMesh.trans(buf, WaterMesh.FLOW), m2, 2.6f * scale, 1.8f * scale, k, t, 0.85f, 0.96f, 1f, 0.8f * fade);
            ps.popPose();
        }
    }

    // ================================================================== ESFERA COLOSAL
    static final class Orb extends WaterFx.Fx {
        final int id;
        Vec3 prev;
        Vec3 cur;
        float rad;
        int updAge;
        boolean ending;
        int endAge;

        Orb(GambitFxPacket p) {
            id = p.extra;
            cur = new Vec3(p.x, p.y, p.z);
            prev = cur;
            pos = cur;
            rad = p.a;
            life = 100000;
        }

        void push(GambitFxPacket p) {
            if (p.life < 0) {
                ending = true;
                return;
            }
            prev = cur;
            cur = new Vec3(p.x, p.y, p.z);
            rad = p.a;
            updAge = age;
            pos = cur;
        }

        @Override
        void tick(ClientLevel lv) {
            if (age - updAge > 6 && !ending) {
                ending = true;
            }
            if (ending && ++endAge > 8) {
                life = -1;
                return;
            }
            if (age % 3 == 0 && !ending) {
                lv.addParticle(ParticleTypes.BUBBLE, cur.x + (Math.random() - 0.5) * rad * 1.6, cur.y + (Math.random() - 0.5) * rad * 1.6, cur.z + (Math.random() - 0.5) * rad * 1.6, 0, 0.05, 0);
            }
            if (endAge == 1) {
                for (int i = 0; i < 60; i++) {
                    lv.addParticle(ParticleTypes.SPLASH, cur.x + (Math.random() - 0.5) * rad * 1.8, cur.y + (Math.random() - 0.5) * rad * 1.8, cur.z + (Math.random() - 0.5) * rad * 1.8,
                            (Math.random() - 0.5) * 0.7, 0.3, (Math.random() - 0.5) * 0.7);
                }
            }
        }

        @Override
        void render(PoseStack ps, MultiBufferSource.BufferSource buf, Vec3 cam, float pt) {
            float t = time(pt);
            float popK = ending ? Mth.clamp((endAge + pt) / 8f, 0f, 1f) : 0f;
            float gr = WaterMesh.ease(t / 8f);
            float f = Mth.clamp(age - updAge + pt, 0f, 1f);
            Vec3 c = prev.lerp(cur, f);
            float R = rad * gr * (1f + 0.35f * popK);
            float al = 1f - popK;
            if (R < 0.05f || al <= 0.02f) {
                return;
            }
            WaterFx.pop(ps, c, cam);
            Matrix4f m = ps.last().pose();
            WaterMesh.sphere(WaterMesh.trans(buf, WaterMesh.FLOW), m, 0, 0, 0, R, 0.05f, t, 3, t * 0.16f, t * 0.014f, 36, 22, 0.55f, 0.85f, 1f, 0.56f * al, 0.12f);
            WaterMesh.sphere(WaterMesh.trans(buf, WaterMesh.CELLS), m, 0, 0, 0, R * 0.92f, 0.06f, t + 20f, 4, -t * 0.07f, -t * 0.016f, 28, 16, 0.7f, 0.92f, 1f, 0.34f * al, 0.1f);
            WaterMesh.sphere(WaterMesh.add(buf, WaterMesh.FLOW), m, 0, 0, 0, R * 1.07f, 0.035f, t + 9f, 1, t * 0.22f, t * 0.02f, 24, 14, 0.3f, 0.62f, 1f, 0.18f * al, 0.15f);
            WaterMesh.sphere(WaterMesh.add(buf, WaterMesh.FLOW), m, 0, 0, 0, R * 0.32f, 0.04f, t, 1, t * 0.3f, 0f, 12, 8, 0.6f, 0.9f, 1f, 0.5f * al, 0.4f);
            // corrientes en espiral por dentro
            for (int j = 0; j < 5; j++) {
                final float dirn = (j & 1) == 0 ? 1f : -1f;
                final float ph = j * 1.26f;
                final float rr = R * 1.02f;
                final int jj = j;
                WaterMesh.PathFn sp = (s, out) -> {
                    float th = s * 3.14159f;
                    float ang = s * WaterMesh.TAU * 2f * dirn + t * 0.13f * dirn + ph * 3f;
                    float r2 = rr * (0.96f + 0.03f * Mth.sin(s * 9f + t * 0.3f));
                    out.set(Mth.sin(th) * Mth.cos(ang) * r2, Mth.cos(th) * r2 * (jj % 2 == 0 ? 1f : 0.92f), Mth.sin(th) * Mth.sin(ang) * r2);
                };
                WaterMesh.tube(WaterMesh.add(buf, WaterMesh.FLOW), m, new WaterMesh.Frames(sp, 48), s -> 0.1f * R * 0.5f * (0.35f + 0.65f * Mth.sin(s * 3.14159f)) + 0.01f, 6, 48, 1, 6f, t * 3.2f * dirn, 0f, 0.85f, 0.95f, 1f, 0.85f * al, 0.3f);
            }
            for (int i = 0; i < 10; i++) {
                float ph = (t * 0.022f + i * 0.111f) % 1f;
                float y = (-0.8f + 1.6f * ph) * R;
                float ang = i * 2.4f + t * 0.05f;
                float rr = R * 0.62f * (0.3f + 0.7f * ((i * 0.37f) % 1f));
                float br = 0.08f + 0.09f * ((i * 0.61f) % 1f);
                WaterMesh.sphere(WaterMesh.add(buf, WaterMesh.FLOW), m, Mth.cos(ang) * rr, y, Mth.sin(ang) * rr, br, 0.02f, t, 1, 0, 0, 8, 6, 0.85f, 0.95f, 1f, 0.7f * al, 0.35f);
            }
            if (popK > 0f) {
                VertexConsumer vc = WaterMesh.trans(buf, WaterMesh.FLOW);
                WaterMesh.crown(vc, m, rad * 2.4f, rad * 1.5f, popK, t, 0.85f, 0.96f, 1f, 0.8f);
            }
            ps.popPose();
        }
    }

    // ================================================================== CORONA DE GOTAS
    static final class Crown extends WaterFx.Fx {
        final int id;
        final int total;

        Crown(GambitFxPacket p) {
            id = p.extra;
            total = Math.max(20, p.life);
            life = total + 12;
        }

        @Override
        void render(PoseStack ps, MultiBufferSource.BufferSource buf, Vec3 cam, float pt) {
            ClientLevel lv = Minecraft.getInstance().level;
            Entity e = lv == null ? null : lv.getEntity(id);
            if (e == null || !e.isAlive()) {
                return;
            }
            float t = time(pt);
            float fade = WaterMesh.ease(t / 8f) * (1f - WaterMesh.smooth((t - total) / 12f));
            if (fade <= 0.02f) {
                return;
            }
            Vec3 c = new Vec3(Mth.lerp(pt, e.xo, e.getX()), Mth.lerp(pt, e.yo, e.getY()) + 2.35, Mth.lerp(pt, e.zo, e.getZ()));
            WaterFx.pop(ps, c, cam);
            Matrix4f m = ps.last().pose();
            final float spin = t * 0.17f;
            // aro de agua por el que corren las gotas
            WaterMesh.PathFn hoop = (s, out) -> {
                float a = s * WaterMesh.TAU;
                float rr = 1.5f + 0.05f * Mth.sin(a * 5f + t * 0.3f);
                out.set(Mth.cos(a) * rr, 0.05f * Mth.sin(a * 3f + t * 0.2f), Mth.sin(a) * rr);
            };
            WaterMesh.tube(WaterMesh.trans(buf, WaterMesh.FLOW), m, new WaterMesh.Frames(hoop, 48), s -> 0.05f * fade, 6, 48, 1, 8f, -t * 0.12f * 20f, 0f, 0.55f, 0.88f, 1f, 0.7f * fade, 0.25f);
            for (int i = 0; i < 8; i++) {
                float a = spin + i * 0.7854f;
                float y = 0.15f * Mth.sin(t * 0.2f + i);
                float px = Mth.cos(a) * 1.5f;
                float pz = Mth.sin(a) * 1.5f;
                // gota con cola (sigue la órbita hacia atrás)
                final float tx = Mth.sin(a);
                final float tz = -Mth.cos(a);
                WaterMesh.sphere(WaterMesh.trans(buf, WaterMesh.FLOW), m, px, y, pz, 0.2f * fade, 0.05f, t + i, 1, t * 0.2f, 0f, 12, 8, 0.6f, 0.9f, 1f, 0.92f, 0.3f);
                WaterMesh.sphere(WaterMesh.add(buf, WaterMesh.FLOW), m, px, y, pz, 0.34f * fade, 0.04f, t + i, 1, t * 0.2f, 0f, 10, 6, 0.4f, 0.75f, 1f, 0.32f, 0.3f);
                final float fx0 = px;
                final float fy0 = y;
                final float fz0 = pz;
                WaterMesh.PathFn tail = (s, out) -> out.set(fx0 + tx * 0.95f * s, fy0 + 0.04f * Mth.sin(s * 6f - t * 0.5f), fz0 + tz * 0.95f * s);
                WaterMesh.tube(WaterMesh.add(buf, WaterMesh.FLOW), m, new WaterMesh.Frames(tail, 10), s -> 0.17f * (1f - s) * fade + 0.01f, 6, 10, 1, 2f, t * 2.4f, 0f, 0.8f, 0.95f, 1f, 0.8f, 0.3f);
            }
            // polvo de oro en el centro
            WaterMesh.sphere(WaterMesh.add(buf, WaterMesh.FLOW), m, 0, 0.3f, 0, 0.11f * fade, 0.05f, t, 1, 0, 0, 8, 6, 1f, 0.88f, 0.45f, 0.7f, 0.5f);
            ps.popPose();
        }
    }

    // ================================================================== ESCAMAS DE CRISTAL
    static final class Scales extends WaterFx.Fx {
        final int id;
        final int total;

        Scales(GambitFxPacket p) {
            id = p.extra;
            total = Math.max(20, p.life);
            life = total + 14;
        }

        @Override
        void render(PoseStack ps, MultiBufferSource.BufferSource buf, Vec3 cam, float pt) {
            ClientLevel lv = Minecraft.getInstance().level;
            Entity e = lv == null ? null : lv.getEntity(id);
            if (e == null || !e.isAlive()) {
                return;
            }
            float t = time(pt);
            float fade = WaterMesh.ease(t / 8f) * (1f - WaterMesh.smooth((t - total) / 12f));
            if (fade <= 0.02f) {
                return;
            }
            final float hw = e.getBbWidth() * 0.5f + 0.72f;
            final float hh = e.getBbHeight() * 0.5f + 0.42f;
            Vec3 c = new Vec3(Mth.lerp(pt, e.xo, e.getX()), Mth.lerp(pt, e.yo, e.getY()) + e.getBbHeight() * 0.5, Mth.lerp(pt, e.zo, e.getZ()));
            WaterFx.pop(ps, c, cam);
            Matrix4f m = ps.last().pose();
            final float grow = fade;
            for (int layer = 0; layer < 2; layer++) {
                final int ly = layer;
                ParamMesh.surface(WaterMesh.trans(buf, ly == 0 ? WaterMesh.CELLS : WaterMesh.FLOW), m, (u, v, out) -> {
                    float el = (v - 0.5f) * 3.14159f;
                    float k = ly == 0 ? 1f : 1.05f;
                    out.set(Mth.cos(el) * Mth.cos(u) * hw * k * grow, Mth.sin(el) * hh * k * grow, Mth.cos(el) * Mth.sin(u) * hw * k * grow);
                }, 30, 16, 0f, WaterMesh.TAU, 0f, 1f, (u, v, o) -> {
                    o[0] = u / WaterMesh.TAU * (ly == 0 ? 6f : 4f) + t * 0.004f;
                    o[1] = v * (ly == 0 ? 3f : 2f) - t * (ly == 0 ? 0.01f : 0.18f);
                }, ly == 0 ? 0.72f : 0.55f, ly == 0 ? 0.93f : 0.88f, 1f, (ly == 0 ? 0.24f : 0.14f) * fade, 0.18f);
            }
            // placas de cristal que flotan sobre la superficie
            for (int i = 0; i < 26; i++) {
                float h = 1f - 2f * (i + 0.5f) / 26f;
                float el = (float) Math.asin(h);
                float az = i * 2.39996f + t * 0.025f * (1f + (i % 3) * 0.3f);
                float rx = hw * 1.04f * grow;
                float ry = hh * 1.04f * grow;
                Vector3f cc = new Vector3f(Mth.cos(el) * Mth.cos(az) * rx, Mth.sin(el) * ry + 0.04f * Mth.sin(t * 0.13f + i), Mth.cos(el) * Mth.sin(az) * rx);
                Vector3f nn = new Vector3f(cc.x / (hw * hw), cc.y / (hh * hh), cc.z / (hw * hw)).normalize();
                Vector3f e1 = new Vector3f();
                nn.cross(new Vector3f(0, 1, 0), e1);
                if (e1.lengthSquared() < 1e-4f) {
                    e1.set(1, 0, 0);
                }
                e1.normalize();
                Vector3f e2 = new Vector3f();
                nn.cross(e1, e2);
                final float wv = (0.2f + 0.08f * ((i * 0.37f) % 1f)) * grow;
                final float hv = wv * 1.5f;
                final float lift = 0.05f + 0.03f * Mth.sin(t * 0.2f + i * 1.7f);
                final Vector3f cp = new Vector3f(cc).add(nn.x * lift, nn.y * lift, nn.z * lift);
                final float tw = t * 0.02f + i;
                ParamMesh.surface(WaterMesh.trans(buf, WaterMesh.FLOW), m, (u, v, out) -> {
                    float a = (u - 0.5f) * 2f;
                    float bq = (v - 0.5f) * 2f;
                    float sw = wv * (1f - Math.abs(bq)) ;
                    out.set(cp.x + e1.x * a * sw + e2.x * bq * hv + nn.x * 0.04f * Mth.sin(tw + a), cp.y + e1.y * a * sw + e2.y * bq * hv + nn.y * 0.04f * Mth.sin(tw + a),
                            cp.z + e1.z * a * sw + e2.z * bq * hv + nn.z * 0.04f * Mth.sin(tw + a));
                }, 2, 4, 0f, 1f, 0f, 1f, (u, v, o) -> {
                    o[0] = u;
                    o[1] = v * 0.5f - t * 0.05f;
                }, 0.82f, 0.97f, 1f, 0.85f * fade, 0.35f);
            }
            ps.popPose();
        }
    }

    private TideFx() {
    }
}
