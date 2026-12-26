package com.jetvalley.magiaclover.client.render;

import com.jetvalley.magiaclover.MagiaClover;
import com.jetvalley.magiaclover.magic.gambit.GiantDie;
import com.jetvalley.magiaclover.network.GambitFxPacket;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Efectos del cliente para la ultimate "La Casa Siempre Gana": guantes gigantes, dados que rebotan (misma física que el
 * servidor), cráteres con forma de puntos de dado, avisos en el suelo y la decoración de cada evento.
 */
public final class CasaFx {
    private static final ResourceLocation CRATER = new ResourceLocation(MagiaClover.MODID, "textures/fx/gb_crater.png");
    private static final Random RNG = new Random();

    // ---- sesión de la ultimate
    static boolean active;
    static Vec3 center = Vec3.ZERO;
    static double wallR = 9999;
    static double floorY;
    static double ang;
    static boolean arena;
    static boolean inPlace;
    static int tc;
    static int endAt = -1;
    /** Ronda mostrada en pantalla: 0 oculta, 1 a 5 y 6 = final. */
    static int round;
    static int roundAt;
    // ---- mini título del último evento
    static int bType = -1;
    static int bFace;
    static int bColor;
    static int bAge;
    static int bLife;
    static Vec3 bPos = Vec3.ZERO;

    private static final class G {
        int start = -1000;
        int hold;
        Vec3 s = Vec3.ZERO;
        Vec3 dir = new Vec3(1, 0, 0);
    }

    private static final G[] GL = {new G(), new G()};

    private static final class Crater {
        double x, y, z;
        int face;
        int age;
    }

    private static final List<Crater> CRATERS = new ArrayList<>();

    private static final class Fx {
        int kind;
        Vec3 pos;
        Vec3 dir;
        float a;
        float b;
        int life;
        int age;
        int extra;
        GiantDie die;
        Vec3 prev;
        int hold;
        int face;
        int side;
        int settleAge = -1;
        double rx, rz, rvx, rvz, dist;
    }

    private static final List<Fx> L = new ArrayList<>();

    public static void clear() {
        L.clear();
        CRATERS.clear();
        active = false;
        round = 0;
        bType = -1;
        endAt = -1;
        ultLife = 0;
    }

    /** Mundo en el que se recibió el estado actual; si cambia (teletransporte a la carpa, regreso, morir y reaparecer) todo lo anterior es basura. */
    private static ClientLevel trackLevel;
    /** Vida máxima de una partida (ticks) según el servidor: pasado ese tiempo sin noticias se descarta. */
    private static int ultLife;

    private static boolean sync(ClientLevel lv) {
        if (lv != trackLevel) {
            trackLevel = lv;
            clear();
            return true;
        }
        return false;
    }

    /** El jugador local reapareció: si quedó lejos de la partida, se descarta el estado (nunca recibirá el aviso de que terminó). */
    public static void onRespawn(net.minecraft.world.entity.player.Player np) {
        if (!active || np == null || center == null) {
            clear();
            return;
        }
        double dx = np.getX() - center.x, dz = np.getZ() - center.z;
        double r = Math.max(wallR, 40) + 24;
        if (dx * dx + dz * dz > r * r) {
            clear();
        }
    }

    // ---- datos para la pantalla (CasaHud)
    public static boolean hudActive() {
        return active || bType >= 0;
    }

    public static int hudRound() {
        return active ? round : 0;
    }

    public static int bannerType() {
        return bType;
    }

    public static int bannerAge() {
        return bAge;
    }

    public static int bannerLife() {
        return bLife;
    }

    public static int bannerColor() {
        return bColor;
    }

    public static int bannerFace() {
        return bFace;
    }

    static boolean handles(int k) {
        return k == GambitFxPacket.ULT || (k >= GambitFxPacket.GROW && k <= GambitFxPacket.WHEEL);
    }

    // ------------------------------------------------------------------ alta
    static void spawn(GambitFxPacket p) {
        ClientLevel lv = Minecraft.getInstance().level;
        if (lv == null) {
            return;
        }
        sync(lv);
        Vec3 pos = new Vec3(p.x, p.y, p.z);
        Vec3 dir = new Vec3(p.dx, p.dy, p.dz);
        switch (p.kind) {
            case GambitFxPacket.ULT -> {
                active = true;
                ultLife = Math.max(600, p.life) + 200;
                center = pos;
                wallR = p.a;
                floorY = p.b;
                ang = p.dx;
                inPlace = p.dy > 0.5;
                arena = (p.extra & 1) != 0;
                tc = 0;
                endAt = -1;
                round = 0;
                CRATERS.clear();
                GL[0].start = -1000;
                GL[1].start = -1000;
                return;
            }
            case GambitFxPacket.ROUND -> {
                if (p.extra == 0) {
                    endAt = tc;
                    round = 0;
                } else if (p.extra != 100) {
                    round = p.extra;
                    roundAt = tc;
                }
                return;
            }
            case GambitFxPacket.EVENT -> {
                bType = p.extra;
                bPos = pos;
                bFace = Mth.clamp((int) p.a, 0, 7);
                bColor = (int) p.b;
                bAge = 0;
                bLife = Math.max(60, p.life);
                Fx r = new Fx();
                r.kind = 200;
                r.pos = pos;
                r.life = 26;
                L.add(r);
                return;
            }
            default -> {
            }
        }
        Fx f = new Fx();
        f.kind = p.kind;
        f.pos = pos;
        f.dir = dir;
        f.a = p.a;
        f.b = p.b;
        f.life = Math.max(1, p.life);
        f.extra = p.extra;
        switch (f.kind) {
            case GambitFxPacket.GDIE -> {
                f.side = (p.extra >> 6) & 1;
                f.face = Mth.clamp(p.extra & 7, 1, 6);
                f.hold = (int) p.b;
                double cx = active ? center.x : pos.x;
                double cz = active ? center.z : pos.z;
                f.die = new GiantDie(pos.x, pos.y, pos.z, dir.x, dir.y, dir.z, GiantDie.HALF, p.a, cx, cz, active ? wallR : 9999,
                        (p.extra >> 3) & 7, (p.extra >> 8) & 0xFFFFFF);
                f.prev = pos;
                G g = GL[f.side];
                g.start = tc;
                g.hold = f.hold;
                g.s = pos;
                Vec3 dh = new Vec3(dir.x, 0, dir.z);
                g.dir = dh.lengthSqr() > 1.0E-6 ? dh.normalize() : new Vec3(1, 0, 0);
            }
            case GambitFxPacket.ROLL -> {
                f.rx = pos.x;
                f.rz = pos.z;
                f.rvx = dir.x;
                f.rvz = dir.z;
            }
            default -> {
            }
        }
        L.add(f);
    }

    private static void crater(Vec3 at, int face) {
        Crater c = new Crater();
        c.x = at.x;
        c.y = at.y;
        c.z = at.z;
        c.face = face;
        CRATERS.add(c);
        if (CRATERS.size() > 40) {
            CRATERS.remove(0);
        }
    }

    /** Impacto del dado de DROP_DIE (lo avisa GambitFx). */
    static void dropImpact(Vec3 at, int face) {
        crater(at, face);
        Fx r = new Fx();
        r.kind = 201;
        r.pos = at;
        r.a = 5f;
        r.life = 12;
        L.add(r);
    }

    // ------------------------------------------------------------------ tick
    /** La ultimate "existe" para la música mientras haya sesión activa o el círculo esté creciendo. */
    private static boolean musicWanted() {
        if (active) {
            return true;
        }
        for (Fx f : L) {
            if (f.kind == GambitFxPacket.GROW) {
                return true;
            }
        }
        return false;
    }

    static void tick() {
        ClientLevel lv = Minecraft.getInstance().level;
        if (lv == null) {
            trackLevel = null;
            clear();
            com.jetvalley.magiaclover.client.CasaMusic.tick(false, false);
            return;
        }
        sync(lv);
        if (active && ultLife > 0 && tc > ultLife) {
            clear();
        }
        com.jetvalley.magiaclover.client.CasaMusic.tick(musicWanted(), active && endAt >= 0);
        if (!active && L.isEmpty() && CRATERS.isEmpty()) {
            return;
        }
        if (active) {
            tc++;
            if (endAt >= 0 && tc - endAt > 40) {
                clear();
                return;
            }
            if (arena && tc % 4 == 0 && endAt < 0) {
                for (int k = 0, nk = GambitFx.pq(3); k < nk; k++) {
                    double a = RNG.nextDouble() * Math.PI * 2;
                    double r = Math.sqrt(RNG.nextDouble()) * 40;
                    float[][] cols = {{1f, 0.2f, 0.3f}, {1f, 0.85f, 0.2f}, {0.3f, 0.7f, 1f}, {1f, 1f, 1f}, {0.4f, 1f, 0.5f}};
                    float[] c = cols[RNG.nextInt(cols.length)];
                    lv.addParticle(new DustParticleOptions(new Vector3f(c[0], c[1], c[2]), 0.7f), center.x + Math.cos(a) * r,
                            floorY + 34 + RNG.nextDouble() * 6, center.z + Math.sin(a) * r, RNG.nextGaussian() * 0.01, -0.1, RNG.nextGaussian() * 0.01);
                }
            }
        }
        if (bType >= 0 && ++bAge > bLife) {
            bType = -1;
        }
        for (Crater c : CRATERS) {
            c.age++;
        }
        for (int i = L.size() - 1; i >= 0; i--) {
            Fx f = L.get(i);
            f.age++;
            switch (f.kind) {
                case GambitFxPacket.GDIE -> tickDie(lv, f);
                case GambitFxPacket.ROLL -> tickRoll(lv, f);
                case GambitFxPacket.CARD_DROP -> {
                    if (f.age == 22) {
                        GambitFx.confetti(lv, f.pos.add(0, 0.3, 0), 0.6f, 8);
                        lv.addParticle(ParticleTypes.CRIT, f.pos.x, f.pos.y + 0.4, f.pos.z, 0, 0.1, 0);
                    }
                }
                case GambitFxPacket.SHELL -> {
                    float u = Math.min(1f, f.age / (float) f.life);
                    Vec3 p = shellPos(f, u);
                    if (f.age % 2 == 0 && f.age < f.life) {
                        lv.addParticle(new DustParticleOptions(new Vector3f(1f, 0.4f + RNG.nextFloat() * 0.6f, 0.3f + RNG.nextFloat() * 0.5f), 0.9f),
                                p.x, p.y, p.z, 0, 0.02, 0);
                    }
                    if (f.age == f.life) {
                        GambitFx.confetti(lv, p, 2.4f, 70);
                        lv.addParticle(ParticleTypes.FLASH, p.x, p.y + 0.5, p.z, 0, 0, 0);
                    }
                    if (f.age == 2) {
                        GambitFx.confetti(lv, f.pos.add(f.dir.normalize().scale(2.2)), 0.8f, 18);
                    }
                }
                case GambitFxPacket.BOMB -> {
                    if (f.age == f.life) {
                        GambitFx.confetti(lv, f.pos.add(0, 2, 0), 3.4f, 140);
                        lv.addParticle(ParticleTypes.EXPLOSION_EMITTER, f.pos.x, f.pos.y + 2, f.pos.z, 0, 0, 0);
                        Fx r = new Fx();
                        r.kind = 201;
                        r.pos = f.pos;
                        r.a = f.a;
                        r.life = 16;
                        L.add(r);
                    }
                }
                case GambitFxPacket.PILLAR -> {
                    if (f.age == 22) {
                        GambitFx.confetti(lv, f.pos.add(0, 0.5, 0), 1.5f, 30);
                    }
                }
                case 200 -> {
                    if (f.age == 1) {
                        GambitFx.confetti(lv, f.pos.add(0, 1.5, 0), 2.0f, 60);
                    }
                }
                case 201 -> {
                }
                case GambitFxPacket.SHOCK -> {
                    if (f.age % 2 == 0) {
                        double r = f.a * f.age / (double) f.life;
                        for (int k = 0, nk = GambitFx.pq(14); k < nk; k++) {
                            double a = RNG.nextDouble() * Math.PI * 2;
                            lv.addParticle(new DustParticleOptions(new Vector3f(1f, 0.85f, 0.3f), 1.1f), f.pos.x + Math.cos(a) * r,
                                    f.pos.y + 0.4, f.pos.z + Math.sin(a) * r, 0, 0.15, 0);
                        }
                    }
                }
                default -> {
                }
            }
            if (f.age >= f.life) {
                L.remove(i);
            }
        }
    }

    private static void tickDie(ClientLevel lv, Fx f) {
        if (f.age == 1) {
            GambitFx.confetti(lv, f.pos, 0.7f, 14);
        }
        if (f.age < f.hold) {
            return;
        }
        GiantDie d = f.die;
        f.prev = new Vec3(d.x, d.y, d.z);
        if (f.age == f.hold) {
            GambitFx.confetti(lv, f.prev, 1.2f, 26);
        }
        double imp = d.step();
        if (!d.settled && f.age % 2 == 0) {
            lv.addParticle(new DustParticleOptions(new Vector3f(1f, 0.85f, 0.3f), 1.2f), d.x, d.y, d.z, 0, 0, 0);
        }
        if (imp > 0) {
            Vec3 at = new Vec3(d.x, d.floorY, d.z);
            crater(at, d.settled ? f.face : 1 + RNG.nextInt(6));
            Fx r = new Fx();
            r.kind = 201;
            r.pos = at;
            r.a = (float) (4.5 + imp * 1.4);
            r.life = 12;
            L.add(r);
            GambitFx.confetti(lv, at.add(0, 0.4, 0), 1.6f, 26);
            for (int k = 0; k < 8; k += GambitFx.pq() > 0.4f ? 2 : 4) {
                double a = k * Math.PI / 4;
                lv.addParticle(ParticleTypes.POOF, at.x + Math.cos(a) * 2.2, at.y + 0.2, at.z + Math.sin(a) * 2.2, Math.cos(a) * 0.25, 0.05, Math.sin(a) * 0.25);
            }
        }
        if (d.settled && f.settleAge < 0) {
            f.settleAge = f.age;
        }
        if (f.settleAge >= 0 && f.age == f.settleAge + 16) {
            GambitFx.confetti(lv, new Vec3(d.x, d.y + 1.5, d.z), 2.2f, 70);
        }
    }

    private static double lim(Fx f) {
        return Math.min(wallR, inPlace ? 40 : wallR) - f.a;
    }

    private static void tickRoll(ClientLevel lv, Fx f) {
        int mode = f.extra & 15;
        if (mode == 0) {
            f.rx += f.rvx;
            f.rz += f.rvz;
            double dx = f.rx - center.x, dz = f.rz - center.z;
            double d = Math.sqrt(dx * dx + dz * dz);
            double lm = lim(f);
            if (d > lm && d > 1.0E-6) {
                double nx = dx / d, nz = dz / d;
                f.rx = center.x + nx * lm;
                f.rz = center.z + nz * lm;
                double vn = f.rvx * nx + f.rvz * nz;
                if (vn > 0) {
                    f.rvx -= 2 * vn * nx;
                    f.rvz -= 2 * vn * nz;
                    GambitFx.confetti(lv, new Vec3(f.rx, f.pos.y + 1, f.rz), 1.2f, 18);
                }
            }
            f.dist += Math.hypot(f.rvx, f.rvz);
            if (f.age % 2 == 0) {
                lv.addParticle(new DustParticleOptions(new Vector3f(1f, 0.8f, 0.3f), 1.2f), f.rx - f.rvx * 3, f.pos.y + 0.3, f.rz - f.rvz * 3, 0, 0.05, 0);
            }
        }
    }

    private static Vec3 spotPos(Fx f) {
        double A = f.extra >> 8;
        return new Vec3(center.x + A * Math.cos(f.dir.x * f.age + f.dir.z), f.pos.y, center.z + A * Math.sin(f.dir.y * f.age + f.b));
    }

    private static Vec3 shellPos(Fx f, float u) {
        return f.pos.add(f.dir.scale(u)).add(0, f.a * 4 * u * (1 - u), 0);
    }

    // ------------------------------------------------------------------ render
    static void render(PoseStack ps, MultiBufferSource.BufferSource buffers, Vec3 cam, float partial) {
        if (!active && L.isEmpty() && CRATERS.isEmpty()) {
            return;
        }
        ps.pushPose();
        Matrix4f m = ps.last().pose();
        float tcf = tc + partial;
        craters(buffers, m, cam);
        spotRank = 0;
        float dark = darkness(partial);
        if (dark > 0.01f) {
            // lo ya dibujado (piso, cráteres) se oscurece; lo que sigue (dados, guantes, luces) queda brillante
            buffers.endBatch();
            veil(buffers, m, dark * (inPlace ? 0.45f : 0.7f));
        }
        if (active) {
            gloves(buffers, m, cam, tcf);
        }
        for (Fx f : new ArrayList<>(L)) {
            float t = f.age + partial;
            switch (f.kind) {
                case GambitFxPacket.GROW -> grow(buffers, m, cam, f, t);
                case GambitFxPacket.GDIE -> giantDie(buffers, m, cam, f, t, partial);
                case GambitFxPacket.CARD_DROP -> cardDrop(buffers, m, cam, f, t);
                case GambitFxPacket.SHELL -> shell(buffers, m, cam, f, t);
                case GambitFxPacket.WARN -> warn(buffers, m, cam, f, t);
                case GambitFxPacket.ROLL -> roll(buffers, m, cam, f, t, partial);
                case GambitFxPacket.TILES -> tiles(buffers, m, cam, f, t);
                case GambitFxPacket.PILLAR -> pillar(buffers, m, cam, f, t);
                case GambitFxPacket.BOMB -> bomb(buffers, m, cam, f, t);
                case GambitFxPacket.SHOCK -> shock(buffers, m, cam, f, t);
                case GambitFxPacket.SLOT_BIG -> slotBig(buffers, m, cam, f, t);
                case GambitFxPacket.SPOT -> spot(buffers, m, cam, f, t);
                case GambitFxPacket.WHEEL -> wheelZone(buffers, m, cam, f, t);
                case 200 -> reveal(buffers, m, cam, f, t);
                case 201 -> impactRing(buffers, m, cam, f, t);
                default -> {
                }
            }
        }
        title(m, cam, partial);
        ps.popPose();
    }

    // ------------------------------------------------------------------ show de luces
    private static final int[][] BEAM = {{255, 245, 205}, {255, 80, 205}, {90, 205, 255}, {255, 205, 70}, {255, 95, 95}, {150, 255, 150}};

    private static int spotRank;

    private static float darkness(float partial) {
        float d = 0;
        for (Fx f : L) {
            if (f.kind == GambitFxPacket.SPOT) {
                float t = f.age + partial;
                float in = Mth.clamp(t / 10f, 0f, 1f);
                float out = Mth.clamp((f.life - t) / 14f, 0f, 1f);
                d = Math.max(d, in * out);
            }
        }
        return d;
    }

    /** Velo negro translúcido alrededor de la cámara (cubo invertido, sin prueba de profundidad). */
    private static void veil(MultiBufferSource.BufferSource buffers, Matrix4f m, float alpha) {
        net.minecraft.client.renderer.RenderType rt = FxRenderTypes.translucentOnTop(GambitFx.SOLID);
        VertexConsumer vc = buffers.getBuffer(rt);
        int a = (int) (Mth.clamp(alpha, 0f, 1f) * 255);
        float h = 2.0f;
        float[][] v = {
                {-h, -h, -h}, {h, -h, -h}, {h, h, -h}, {-h, h, -h},
                {-h, -h, h}, {h, -h, h}, {h, h, h}, {-h, h, h}};
        int[][] faces = {{0, 1, 2, 3}, {4, 5, 6, 7}, {0, 1, 5, 4}, {3, 2, 6, 7}, {0, 3, 7, 4}, {1, 2, 6, 5}};
        for (int[] fc : faces) {
            for (int i = 0; i < 4; i++) {
                float[] p = v[fc[i]];
                vc.vertex(m, p[0], p[1], p[2]).color(0, 0, 0, a).uv(0.5f, 0.5f).endVertex();
            }
        }
        buffers.endBatch(rt);
    }

    private static void cone(VertexConsumer vc, Matrix4f m, Vec3 cam, Vec3 a, Vec3 b, float r0, float r1, int cr, int cg, int cb, int a0, int a1) {
        Vec3 d = b.subtract(a);
        double len = d.length();
        if (len < 0.1 || (a0 <= 1 && a1 <= 1)) {
            return;
        }
        d = d.scale(1.0 / len);
        Vec3 ref = Math.abs(d.y) < 0.95 ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0);
        Vec3 s = d.cross(ref).normalize();
        Vec3 u = s.cross(d).normalize();
        int seg = 8;
        for (int i = 0; i < seg; i++) {
            double q0 = Math.PI * 2 * i / seg, q1 = Math.PI * 2 * (i + 1) / seg;
            Vec3 o0 = s.scale(Math.cos(q0)).add(u.scale(Math.sin(q0)));
            Vec3 o1 = s.scale(Math.cos(q1)).add(u.scale(Math.sin(q1)));
            cv(vc, m, cam, a.add(o0.scale(r0)), cr, cg, cb, a0);
            cv(vc, m, cam, a.add(o1.scale(r0)), cr, cg, cb, a0);
            cv(vc, m, cam, b.add(o1.scale(r1)), cr, cg, cb, a1);
            cv(vc, m, cam, b.add(o0.scale(r1)), cr, cg, cb, a1);
        }
    }

    private static void cv(VertexConsumer vc, Matrix4f m, Vec3 cam, Vec3 p, int r, int g, int b, int a) {
        vc.vertex(m, (float) (p.x - cam.x), (float) (p.y - cam.y), (float) (p.z - cam.z)).color(r, g, b, Mth.clamp(a, 0, 255)).uv(0.5f, 0.5f).endVertex();
    }

    /** Reflectores que barren la pista con el redoble y al final apuntan al dado que decide el evento. */
    private static void spot(MultiBufferSource.BufferSource buffers, Matrix4f m, Vec3 cam, Fx f, float t) {
        float lead = f.a;
        float in = Mth.clamp(t / 8f, 0f, 1f);
        float out = Mth.clamp((f.life - t) / 14f, 0f, 1f);
        float inten = in * out;
        if (inten <= 0.01f) {
            return;
        }
        VertexConsumer vc = buffers.getBuffer(FxRenderTypes.additive(GambitFx.GLOW));
        Vec3 c = active ? center : f.pos;
        double fl = active ? floorY : f.pos.y - GiantDie.HALF;
        double apexH = fl + (arena ? 31 : 27);
        double apexR = arena ? 30 : 20;
        float conv = ease(Mth.clamp((t - (lead - 16f)) / 16f, 0f, 1f));
        float lock = conv * conv;
        Vec3 floorPt = new Vec3(f.pos.x, fl, f.pos.z);
        int n = 5;
        int shown = spotRank++ == 0 ? n : 2;
        for (int i = 0; i < shown; i++) {
            double ba = Math.PI * 2 * i / n + 0.5;
            Vec3 apex = new Vec3(c.x + Math.cos(ba) * apexR, apexH, c.z + Math.sin(ba) * apexR);
            double sw = t * (0.07 + 0.011 * i) * (i % 2 == 0 ? 1 : -1) + i * 1.3;
            double rad = 8 + 24 * (0.5 + 0.5 * Math.sin(t * 0.085 + i * 1.9));
            Vec3 sweep = new Vec3(c.x + Math.cos(sw) * rad, fl, c.z + Math.sin(sw) * rad);
            double ra = Math.PI * 2 * i / n + t * 0.18;
            Vec3 locked = new Vec3(floorPt.x + Math.cos(ra) * 1.6 * (1 - lock * 0.7), fl, floorPt.z + Math.sin(ra) * 1.6 * (1 - lock * 0.7));
            Vec3 tg = sweep.lerp(locked, conv);
            int[] col = BEAM[i % BEAM.length];
            float flick = 0.9f + 0.1f * Mth.sin(t * 1.7f + i);
            float k = inten * flick;
            float rBase = 2.4f + 1.1f * conv;
            cone(vc, m, cam, apex, tg, 0.2f, rBase, col[0], col[1], col[2], (int) (30 * k), (int) (11 * k));
            cone(vc, m, cam, apex, tg, 0.1f, rBase * 0.5f, 255, 255, 255, (int) (26 * k), (int) (10 * k));
            Vec3 pool = tg.add(0, 0.12, 0);
            disc(vc, m, cam, pool, rBase * 1.05f, col[0], col[1], col[2], (int) (70 * k));
            disc(vc, m, cam, pool.add(0, 0.02, 0), rBase * 0.55f, 255, 255, 255, (int) (50 * k));
        }
        if (conv > 0.01f) {
            // el dado queda iluminado: columna de luz, halo y anillo
            Vec3 top = floorPt.add(0, 34, 0);
            // si la cámara está pegada al dado, la columna y el halo se desvanecen (antes tapaban toda la pantalla)
            float colK = (float) Mth.clamp((Math.hypot(cam.x - floorPt.x, cam.z - floorPt.z) - 2.5) / 6.0, 0.0, 1.0);
            GambitFx.tube(vc, m, cam, floorPt, top, 1.7f, 255, 240, 190, (int) (16 * inten * lock * colK));
            GambitFx.tube(vc, m, cam, floorPt, top, 0.9f, 255, 255, 255, (int) (20 * inten * lock * colK));
            GambitFx.billboard(vc, m, cam, f.pos, 7f + 2f * Mth.sin(t * 0.8f), 255, 235, 170, (int) (95 * inten * lock));
            GambitFx.ring(vc, m, cam, floorPt.add(0, 0.16, 0), 3.4f + 0.5f * Mth.sin(t * 0.5f), 0.7f, 255, 225, 120, (int) (170 * inten * lock));
        }
    }

    /** Nombre del evento flotando en el mundo sobre el dado, grande y que se lee de lejos. */
    private static void title(Matrix4f m, Vec3 cam, float partial) {
        if (bType < 0 || bPos == null) {
            return;
        }
        float t = bAge + partial;
        final float life = 70f;
        if (t > life) {
            return;
        }
        float alpha = Mth.clamp(Math.min(t / 4f, (life - t) / 14f), 0f, 1f);
        Vec3 p = bPos.add(0, 5.5 + Math.min(t, 24f) * 0.07, 0);
        // cerca de la cámara el título del mundo se desvanece (el mini título del HUD ya dice lo mismo)
        alpha *= near(cam, p, 9, 20);
        int al = (int) (255 * alpha);
        if (al < 12) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        net.minecraft.client.gui.Font font = mc.font;
        double dist = Math.max(6.0, p.distanceTo(cam));
        float k = Mth.clamp(t / 7f, 0f, 1f);
        float pop = 1f + 0.25f * Mth.sin(k * (float) Math.PI) - (1f - k) * 0.6f;
        float sc = (float) Mth.clamp(dist * 0.0075, 0.1, 1.5) * pop;
        net.minecraft.network.chat.Component name = net.minecraft.network.chat.Component.translatable("event.magiaclover.casa." + bType)
                .withStyle(net.minecraft.ChatFormatting.BOLD);
        net.minecraft.network.chat.Component desc = net.minecraft.network.chat.Component.translatable("event.magiaclover.casa." + bType + ".desc");
        Matrix4f mat = new Matrix4f(m);
        mat.translate((float) (p.x - cam.x), (float) (p.y - cam.y), (float) (p.z - cam.z));
        mat.rotate(mc.gameRenderer.getMainCamera().rotation());
        mat.scale(-sc, -sc, sc);
        MultiBufferSource.BufferSource vb = mc.renderBuffers().bufferSource();
        int col = (al << 24) | 0xFFD54A;
        float w = font.width(name);
        font.drawInBatch(name, -w / 2f, -4f, col, true, mat, vb, net.minecraft.client.gui.Font.DisplayMode.SEE_THROUGH, 0, 15728880);
        Matrix4f m2 = new Matrix4f(mat);
        m2.translate(0f, 11f, 0f);
        m2.scale(0.5f, 0.5f, 0.5f);
        float w2 = font.width(desc);
        font.drawInBatch(desc, -w2 / 2f, 0f, (al << 24) | 0xFFF2CC, true, m2, vb, net.minecraft.client.gui.Font.DisplayMode.SEE_THROUGH, 0, 15728880);
        vb.endBatch();
    }

    private static void disc(VertexConsumer vc, Matrix4f m, Vec3 cam, Vec3 c, float r, int cr, int cg, int cb, int al) {
        if (al <= 1) {
            return;
        }
        int n = Mth.clamp((int) (r * 1.1f), 16, 40);
        for (int i = 0; i < n; i++) {
            double a0 = Math.PI * 2 * i / n, a1 = Math.PI * 2 * (i + 1) / n;
            GambitFx.quad(vc, m, cam, c, c.add(Math.cos(a0) * r, 0, Math.sin(a0) * r), c.add(Math.cos(a1) * r, 0, Math.sin(a1) * r), c,
                    0.5f, 0.5f, 0.5f, 0.5f, cr, cg, cb, al);
        }
    }

    private static void flatQuad(VertexConsumer vc, Matrix4f m, Vec3 cam, double x0, double z0, double x1, double z1, double y, int cr, int cg, int cb, int al) {
        GambitFx.quad(vc, m, cam, new Vec3(x0, y, z0), new Vec3(x1, y, z0), new Vec3(x1, y, z1), new Vec3(x0, y, z1), 0.5f, 0.5f, 0.5f, 0.5f, cr, cg, cb, al);
    }

    private static void colBox(VertexConsumer vc, Matrix4f m, Vec3 cam, Vec3 c, Vec3 ax, Vec3 ay, Vec3 az, float lx, float ly, float lz, int cr, int cg, int cb, int al) {
        Vec3 x = ax.normalize().scale(lx * 0.5f), y = ay.normalize().scale(ly * 0.5f), z = az.normalize().scale(lz * 0.5f);
        Vec3[][] faces = {{x, y, z}, {x.scale(-1), y, z}, {y, x, z}, {y.scale(-1), x, z}, {z, x, y}, {z.scale(-1), x, y}};
        float[] shade = {0.92f, 0.78f, 1.0f, 0.65f, 0.86f, 0.72f};
        for (int i = 0; i < 6; i++) {
            Vec3 n = faces[i][0], a = faces[i][1], b = faces[i][2];
            float sh = shade[i];
            GambitFx.quad(vc, m, cam, c.add(n).subtract(a).subtract(b), c.add(n).add(a).subtract(b), c.add(n).add(a).add(b), c.add(n).subtract(a).add(b),
                    0.4f, 0.4f, 0.6f, 0.6f, (int) (cr * sh), (int) (cg * sh), (int) (cb * sh), al);
        }
    }

    // ---- cráteres con forma de puntos de dado
    private static void craters(MultiBufferSource.BufferSource buffers, Matrix4f m, Vec3 cam) {
        if (CRATERS.isEmpty()) {
            return;
        }
        VertexConsumer vc = buffers.getBuffer(FxRenderTypes.translucent(CRATER));
        float out = endAt >= 0 ? Mth.clamp(1f - (tc - endAt) / 36f, 0f, 1f) : 1f;
        for (Crater c : CRATERS) {
            double dist = Math.sqrt((c.x - cam.x) * (c.x - cam.x) + (c.z - cam.z) * (c.z - cam.z));
            if (dist > 120) {
                continue;
            }
            float al = Mth.clamp(c.age / 4f, 0f, 1f) * out;
            float h = 3.6f;
            double y = c.y + 0.05 + dist * 0.0025;
            int val = c.face - 1;
            float u0 = (val % 3) / 3f, v0 = (val / 3) / 2f;
            float rot = (float) (Math.floorMod(c.face * 7 + (int) (c.x * 3), 4) * Math.PI / 2);
            Vec3 cc = new Vec3(c.x, y, c.z);
            Vec3 ex = new Vec3(Math.cos(rot) * h, 0, Math.sin(rot) * h);
            Vec3 ez = new Vec3(-Math.sin(rot) * h, 0, Math.cos(rot) * h);
            GambitFx.quad(vc, m, cam, cc.subtract(ex).subtract(ez), cc.add(ex).subtract(ez), cc.add(ex).add(ez), cc.subtract(ex).add(ez),
                    u0 + 0.002f, v0 + 0.003f, u0 + 1f / 3f - 0.002f, v0 + 0.5f - 0.003f, 255, 255, 255, (int) (235 * al));
        }
    }

    // ---- círculo que crece (antes del teletransporte)
    private static void grow(MultiBufferSource.BufferSource buffers, Matrix4f m, Vec3 cam, Fx f, float t) {
        float k = Mth.clamp(t / (f.life - 12f), 0f, 1f);
        float ease = 1f - (1f - k) * (1f - k) * (1f - k);
        float r = f.a * ease;
        float fade = Mth.clamp((f.life - t) / 6f, 0f, 1f);
        VertexConsumer g = buffers.getBuffer(FxRenderTypes.additive(GambitFx.GLOW));
        VertexConsumer tr = buffers.getBuffer(FxRenderTypes.translucent(GambitFx.SOLID));
        ClientLevel lv = Minecraft.getInstance().level;
        int n = Mth.clamp((int) (r * 0.9f), 24, 64);
        float pulse = 0.65f + 0.35f * Mth.sin(t * 0.5f);
        double[] hs = new double[n + 1];
        for (int i = 0; i <= n; i++) {
            double a = Math.PI * 2 * i / n;
            double x = f.pos.x + Math.cos(a) * r, z = f.pos.z + Math.sin(a) * r;
            double y = f.pos.y;
            if (lv != null) {
                y = Mth.clamp(lv.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(x), Mth.floor(z)), f.pos.y - 6, f.pos.y + 8);
            }
            hs[i] = y;
        }
        for (int i = 0; i < n; i++) {
            double a0 = Math.PI * 2 * i / n, a1 = Math.PI * 2 * (i + 1) / n;
            Vec3 p0 = new Vec3(f.pos.x + Math.cos(a0) * r, hs[i] + 0.15, f.pos.z + Math.sin(a0) * r);
            Vec3 p1 = new Vec3(f.pos.x + Math.cos(a1) * r, hs[i + 1] + 0.15, f.pos.z + Math.sin(a1) * r);
            boolean red = (i / 2) % 2 == 0;
            int cr = red ? 255 : 255, cg = red ? 70 : 215, cb = red ? 80 : 90;
            // cortina de luz vertical
            GambitFx.quad(g, m, cam, p0, p1, p1.add(0, 5.5, 0), p0.add(0, 5.5, 0), 0.5f, 0.5f, 0.5f, 0.5f, cr, cg, cb, (int) (110 * pulse * fade));
            GambitFx.quad(g, m, cam, p0, p1, p1.add(0, 1.2, 0), p0.add(0, 1.2, 0), 0.5f, 0.5f, 0.5f, 0.5f, 255, 255, 235, (int) (190 * fade));
        }
        for (int q = 1; q <= 3; q++) {
            float rr = r * q / 3.2f;
            GambitFx.ring(g, m, cam, f.pos.add(0, 0.12 + q * 0.02, 0), rr, 0.7f, 255, 215, 90, (int) (95 * pulse * fade));
        }
        // marca giratoria de puntos de dado en el centro
        for (int i = 0; i < 6; i++) {
            double a = t * 0.12 + i * Math.PI / 3;
            GambitFx.billboard(g, m, cam, f.pos.add(Math.cos(a) * r * 0.5, 0.5, Math.sin(a) * r * 0.5), 0.9f, 255, 235, 150, (int) (140 * fade));
        }
        GambitFx.billboard(g, m, cam, f.pos.add(0, 1.0, 0), 5f * ease, 255, 200, 90, (int) (120 * fade));
    }

    // ---- dado gigante lanzado por los guantes
    private static void giantDie(MultiBufferSource.BufferSource buffers, Matrix4f m, Vec3 cam, Fx f, float t, float partial) {
        GiantDie d = f.die;
        float fadeOut = Mth.clamp((f.life - t) / 12f, 0f, 1f);
        float size = (float) (GiantDie.HALF * 2);
        Vec3 p;
        Quaternionf q;
        if (f.age < f.hold) {
            float pop = Mth.clamp(t / 5f, 0.2f, 1f);
            p = f.pos;
            q = new Quaternionf().rotationYXZ(t * 0.25f, t * 0.17f, t * 0.11f);
            cube2(buffers, m, cam, p, size * pop, q, f.face, fadeOut);
            GambitFx.billboard(buffers.getBuffer(FxRenderTypes.additive(GambitFx.GLOW)), m, cam, p, size * 2.1f * pop, 255, 215, 90, (int) (90 * fadeOut * GambitFx.nearFade(p, cam, size)));
            return;
        }
        Vec3 cur = new Vec3(d.x, d.y, d.z);
        p = f.prev == null ? cur : f.prev.lerp(cur, partial);
        double tt = d.age + (d.settled ? 0 : partial);
        q = new Quaternionf().rotationYXZ((float) (d.ay + d.wy * (d.settled ? 0 : partial)), (float) (d.ax + d.wx * (d.settled ? 0 : partial)), (float) (d.az + d.wz * (d.settled ? 0 : partial)));
        if (d.settled) {
            float sb = Mth.clamp((f.age - f.settleAge) / 8f, 0f, 1f);
            Quaternionf flat = new Quaternionf().rotationY((float) (d.ay % (Math.PI / 2)));
            q.slerp(flat, sb * sb * (3 - 2 * sb));
        }
        // sombra en el suelo (más chica y fuerte mientras más cerca cae)
        double h = Math.max(0, d.y - GiantDie.HALF - d.floorY);
        float sh = (float) (GiantDie.HALF * (1.9 - Math.min(1.2, h / 22.0)));
        VertexConsumer tr = buffers.getBuffer(FxRenderTypes.translucent(GambitFx.SOLID));
        disc(tr, m, cam, new Vec3(d.x, d.floorY + 0.07, d.z), sh, 0, 0, 0, (int) (120 * fadeOut * (h < 30 ? 1f : 0f)));
        cube2(buffers, m, cam, p, size, q, f.face, fadeOut);
        VertexConsumer g = buffers.getBuffer(FxRenderTypes.additive(GambitFx.GLOW));
        fadeOut *= GambitFx.nearFade(p, cam, size);
        if (!d.settled) {
            GambitFx.billboard(g, m, cam, p, size * 2.2f, 255, 215, 90, (int) (70 * fadeOut));
        } else if (f.settleAge >= 0 && f.age >= f.settleAge + 8) {
            float rv = Mth.clamp((f.age + partial - f.settleAge - 8) / 24f, 0f, 1f);
            float flash = (float) Math.sin(Math.min(1f, rv * 1.4f) * Math.PI);
            GambitFx.billboard(g, m, cam, p.add(0, 1.2, 0), size * (1.6f + 2.2f * rv), 255, 235, 140, (int) (170 * flash * fadeOut));
            GambitFx.ring(g, m, cam, new Vec3(d.x, d.floorY + 0.12, d.z), 2.5f + rv * 7f, 0.8f, 255, 220, 100, (int) (160 * (1f - rv) * fadeOut));
        }
    }

    private static void cube2(MultiBufferSource.BufferSource buffers, Matrix4f m, Vec3 cam, Vec3 c, float size, Quaternionf q, int face, float fade) {
        GambitFx.cube(buffers, m, cam, c, size, q, face, 255, 255, 255, (int) (255 * fade));
    }

    // ---- gloves
    private static final Vec3 UP = new Vec3(0, 1, 0);

    private static final class Pose {
        Vec3 c;
        Vec3 pd;
        float roll;
    }

    private static Vec3 inward(double[] a) {
        Vec3 v = new Vec3(center.x - a[0], 0, center.z - a[2]);
        return v.lengthSqr() < 1.0E-6 ? new Vec3(1, 0, 0) : v.normalize();
    }

    private static Pose idlePose(int side, float t, float intro) {
        double[] a = GiantDie.glove(center.x, center.z, floorY, ang, side);
        Pose p = new Pose();
        p.c = new Vec3(a[0], a[1] + (1f - intro) * 34 + Math.sin(t * 0.07 + side * 2.1) * 0.7, a[2]);
        p.pd = inward(a).add(0, -0.25, 0).normalize();
        p.roll = 0f;
        return p;
    }

    private static Pose holdPose(int side, G g, float u, float s) {
        double[] a = GiantDie.glove(center.x, center.z, floorY, ang, side);
        Vec3 inw = inward(a);
        float w = Mth.clamp(u / Math.max(1, g.hold), 0f, 1f);
        float r = Mth.clamp((u - g.hold) / 5f, 0f, 1f);
        Vec3 windPd = inw.scale(0.8).add(0, 0.5, 0).normalize();
        Vec3 throwPd = g.dir.add(0, -0.3, 0).normalize();
        Pose p = new Pose();
        p.pd = windPd.lerp(throwPd, r).normalize();
        p.roll = (float) Math.PI * (1f - 0.5f * r);
        Vec3 lat = p.pd.cross(UP).normalize();
        Vec3 n0 = lat.cross(p.pd).normalize();
        Vec3 nrm = n0.scale(Math.cos(p.roll)).add(lat.scale(Math.sin(p.roll)));
        Vec3 dieLock = nrm.scale(-(0.7 * s + 1.9)).add(p.pd.scale(0.45 * s));
        p.c = g.s.subtract(dieLock).add(g.dir.scale(3.0 * r)).add(0, 0.6 * Math.sin(w * 3.0), 0);
        return p;
    }

    private static float ease(float k) {
        k = Mth.clamp(k, 0f, 1f);
        return k * k * (3 - 2 * k);
    }

    private static void gloves(MultiBufferSource.BufferSource buffers, Matrix4f m, Vec3 cam, float t) {
        float s = 3.0f;
        float intro = ease(t / 40f);
        float out = endAt >= 0 ? Mth.clamp(1f - (tc - endAt) / 30f, 0f, 1f) : 1f;
        float rise = endAt >= 0 ? (1f - out) * 30 : 0;
        for (int side = 0; side < 2; side++) {
            G g = GL[side];
            float u = t - g.start;
            Pose idle = idlePose(side, t, intro);
            Pose pose;
            if (u < 0 || u > g.hold + 24) {
                pose = idle;
            } else if (u <= g.hold + 5) {
                Pose h = holdPose(side, g, u, s);
                float k = ease(u / 6f);
                pose = new Pose();
                pose.c = idle.c.lerp(h.c, k);
                pose.pd = idle.pd.lerp(h.pd, k).normalize();
                pose.roll = Mth.lerp(k, idle.roll, h.roll);
            } else {
                Pose h = holdPose(side, g, g.hold + 5, s);
                float k = ease((u - g.hold - 5) / 19f);
                pose = new Pose();
                pose.c = h.c.lerp(idle.c, k);
                pose.pd = h.pd.lerp(idle.pd, k).normalize();
                pose.roll = Mth.lerp(k, h.roll, idle.roll);
            }
            Vec3 lat = pose.pd.cross(UP);
            if (lat.lengthSqr() < 1.0E-4) {
                lat = new Vec3(1, 0, 0);
            }
            lat = lat.normalize();
            Vec3 n0 = lat.cross(pose.pd).normalize();
            Vec3 nrm = n0.scale(Math.cos(pose.roll)).add(lat.scale(Math.sin(pose.roll))).normalize();
            Vec3 lat2 = pose.pd.cross(nrm).normalize();
            gloveFull(buffers, m, cam, pose.c.add(0, rise, 0), pose.pd, nrm, lat2, s, (int) (255 * out));
        }
    }

    private static void gloveFull(MultiBufferSource.BufferSource buffers, Matrix4f m, Vec3 cam, Vec3 c, Vec3 pd, Vec3 nrm, Vec3 lat, float s, int al) {
        if (al <= 2) {
            return;
        }
        VertexConsumer vc = buffers.getBuffer(FxRenderTypes.solid(GambitFx.GLOVE));
        GambitFx.box(vc, m, cam, c, pd, nrm, lat, 1.2f * s, 1.4f * s, 1.5f * s, al);
        for (int i = 0; i < 4; i++) {
            float len = (i == 1 || i == 2) ? 0.82f : 0.7f;
            Vec3 fc = c.add(pd.scale(1.2f * s)).add(lat.scale((i - 1.5f) * 0.38f * s)).add(nrm.scale((i == 1 || i == 2 ? 0.1f : 0f) * s));
            GambitFx.box(vc, m, cam, fc, pd, nrm, lat, len * s, 0.34f * s, 0.34f * s, al);
        }
        Vec3 th = c.add(pd.scale(0.35f * s)).add(nrm.scale(0.95f * s)).add(lat.scale(0.4f * s));
        GambitFx.box(vc, m, cam, th, nrm, pd, lat, 0.62f * s, 0.34f * s, 0.34f * s, al);
        VertexConsumer sol = buffers.getBuffer(FxRenderTypes.solid(GambitFx.SOLID));
        colBox(sol, m, cam, c.subtract(pd.scale(1.0f * s)), pd, nrm, lat, 0.8f * s, 1.5f * s, 1.6f * s, 225, 40, 60, al);
        colBox(sol, m, cam, c.subtract(pd.scale(0.62f * s)), pd, nrm, lat, 0.16f * s, 1.62f * s, 1.72f * s, 255, 205, 60, al);
        VertexConsumer g = buffers.getBuffer(FxRenderTypes.additive(GambitFx.GLOW));
        GambitFx.billboard(g, m, cam, c.add(nrm.scale(0.78f * s)), s * 0.5f, 255, 215, 90, (int) (al * 0.55f));
        GambitFx.billboard(g, m, cam, c, s * 3.2f, 255, 255, 235, (int) (al * 0.06f));
    }

    // ---- carta afilada que cae
    private static void cardDrop(MultiBufferSource.BufferSource buffers, Matrix4f m, Vec3 cam, Fx f, float t) {
        float fall = Mth.clamp(t / 22f, 0f, 1f);
        float fade = Mth.clamp((f.life - t) / 8f, 0f, 1f);
        float y = (float) (f.pos.y + f.a * (1f - fall * fall));
        VertexConsumer vc = buffers.getBuffer(FxRenderTypes.solid(GambitFx.CARDS));
        int suit = f.extra & 3;
        float u0 = suit / 5f, u1 = u0 + 0.2f;
        Vec3 c;
        Vec3 w;
        Vec3 hh;
        if (fall < 1f) {
            float spin = t * 0.7f;
            c = new Vec3(f.pos.x, y, f.pos.z);
            w = new Vec3(Math.cos(spin) * 0.7, 0, Math.sin(spin) * 0.7);
            hh = new Vec3(0, 1.05, 0);
        } else {
            // clavada en el suelo, ladeada
            float tilt = (float) (Math.floorMod(f.extra * 31 + (int) f.pos.x, 7) * 0.2 - 0.6);
            c = new Vec3(f.pos.x, f.pos.y + 0.8, f.pos.z);
            w = new Vec3(Math.cos(tilt) * 0.7, 0, Math.sin(tilt) * 0.7);
            hh = new Vec3(Math.sin(tilt) * 0.2, 1.0, -Math.cos(tilt) * 0.2);
        }
        int al = (int) (255 * fade);
        GambitFx.quad(vc, m, cam, c.subtract(w).subtract(hh), c.add(w).subtract(hh), c.add(w).add(hh), c.subtract(w).add(hh), u0, 0f, u1, 0.5f, 255, 255, 255, al);
        GambitFx.quad(vc, m, cam, c.add(w).subtract(hh), c.subtract(w).subtract(hh), c.subtract(w).add(hh), c.add(w).add(hh), u0, 0f, u1, 0.5f, 220, 220, 220, al);
        if (fall < 1f) {
            VertexConsumer g = buffers.getBuffer(FxRenderTypes.additive(GambitFx.GLOW));
            for (int k = 1; k < 5; k++) {
                GambitFx.billboard(g, m, cam, c.add(0, k * 1.4, 0), 0.7f * (1f - k / 5f), 255, 140 + k * 20, 170, 110 - k * 20);
            }
        } else {
            VertexConsumer tr = buffers.getBuffer(FxRenderTypes.additive(GambitFx.GLOW));
            GambitFx.ring(tr, m, cam, f.pos.add(0, 0.1, 0), 0.8f + (t - 22) * 0.12f, 0.35f, 255, 120, 150, (int) (120 * fade * Mth.clamp(1f - (t - 22) / 8f, 0f, 1f)));
        }
    }

    // ---- cañón y proyectil de confeti
    private static void shell(MultiBufferSource.BufferSource buffers, Matrix4f m, Vec3 cam, Fx f, float t) {
        VertexConsumer sol = buffers.getBuffer(FxRenderTypes.solid(GambitFx.SOLID));
        VertexConsumer g = buffers.getBuffer(FxRenderTypes.additive(GambitFx.GLOW));
        Vec3 d = f.dir.normalize();
        Vec3 dl = new Vec3(f.dir.x, 0, f.dir.z).normalize();
        Vec3 lat = d.cross(UP).normalize();
        Vec3 up = lat.cross(d).normalize();
        float recoil = (float) Math.max(0, 1.0 - t / 8.0) * 0.8f;
        float fadeC = Mth.clamp((f.life + 14 - t) / 8f, 0f, 1f);
        Vec3 bc = f.pos.subtract(d.scale(1.6 + recoil));
        colBox(sol, m, cam, bc, d, up, lat, 3.4f, 1.5f, 1.5f, 225, 40, 60, (int) (255 * fadeC));
        colBox(sol, m, cam, f.pos.subtract(d.scale(0.3 + recoil)), d, up, lat, 0.4f, 1.8f, 1.8f, 255, 205, 60, (int) (255 * fadeC));
        colBox(sol, m, cam, f.pos.subtract(dl.scale(2.0)).subtract(0, 0.9, 0), dl, UP, lat, 2.0f, 1.0f, 2.2f, 70, 50, 40, (int) (255 * fadeC));
        if (t < 4) {
            GambitFx.billboard(g, m, cam, f.pos.add(d.scale(0.6)), 3.4f * (1f - t / 4f), 255, 220, 140, 200);
        }
        float u = Mth.clamp(t / f.life, 0f, 1f);
        if (t < f.life) {
            Vec3 p = shellPos(f, u);
            Quaternionf q = new Quaternionf().rotationYXZ(t * 0.4f, t * 0.3f, 0);
            GambitFx.cube(buffers, m, cam, p, 1.4f, q, 6, 255, 90, 110, 255);
            GambitFx.billboard(g, m, cam, p, 3.0f, 255, 170, 90, 110);
            for (int k = 1; k < 7; k++) {
                Vec3 tp = shellPos(f, Math.max(0f, u - k * 0.012f));
                GambitFx.billboard(g, m, cam, tp, 1.2f * (1f - k / 8f), 255, 200 - k * 15, 100, 140 - k * 18);
            }
        } else {
            float k = (t - f.life) / 8f;
            Vec3 e = f.pos.add(f.dir);
            GambitFx.ring(g, m, cam, e.add(0, 0.15, 0), 1f + k * 6f, 1.2f, 255, 220, 120, (int) (170 * Mth.clamp(1f - k, 0f, 1f)));
        }
    }

    // ---- aviso en el suelo
    private static void warn(MultiBufferSource.BufferSource buffers, Matrix4f m, Vec3 cam, Fx f, float t) {
        float k = Mth.clamp(t / f.life, 0f, 1f);
        int[][] cols = {{255, 50, 60}, {255, 205, 70}, {255, 255, 255}, {80, 255, 130}};
        int[] c = cols[Mth.clamp(f.extra, 0, 3)];
        float fade = Mth.clamp((f.life - t) / 4f, 0f, 1f);
        float pulse = 0.55f + 0.45f * Mth.sin(t * (0.6f + k * 1.6f));
        Vec3 at = f.pos.add(0, 0.09, 0);
        VertexConsumer tr = buffers.getBuffer(FxRenderTypes.translucent(GambitFx.SOLID));
        VertexConsumer g = buffers.getBuffer(FxRenderTypes.additive(GambitFx.GLOW));
        disc(tr, m, cam, at, f.a, c[0], c[1], c[2], (int) ((30 + 55 * pulse * (0.4f + k)) * fade));
        GambitFx.ring(g, m, cam, at.add(0, 0.02, 0), f.a - 0.5f, 0.5f, c[0], c[1], c[2], (int) (200 * fade));
        GambitFx.ring(g, m, cam, at.add(0, 0.03, 0), Math.max(0.2f, f.a * (1f - k)), 0.4f, 255, 255, 255, (int) (230 * fade));
    }

    // ---- ficha rodante / reflector
    private static void roll(MultiBufferSource.BufferSource buffers, Matrix4f m, Vec3 cam, Fx f, float t, float partial) {
        int mode = f.extra & 15;
        float fade = Mth.clamp(Math.min(t / 8f, (f.life - t) / 10f), 0f, 1f);
        if (mode == 0) {
            double x = f.rx + f.rvx * partial, z = f.rz + f.rvz * partial;
            Vec3 dir = new Vec3(f.rvx, 0, f.rvz);
            dir = dir.lengthSqr() < 1.0E-6 ? new Vec3(1, 0, 0) : dir.normalize();
            double r = f.a;
            Vec3 c = new Vec3(x, f.pos.y + r + 0.05, z);
            Vec3 axis = new Vec3(-dir.z, 0, dir.x);
            float phi = (float) (f.dist / r);
            VertexConsumer top = buffers.getBuffer(FxRenderTypes.solid(GambitFx.CHIP));
            VertexConsumer side = buffers.getBuffer(FxRenderTypes.solid(GambitFx.CHIP_SIDE));
            int seg = 20;
            double th = 0.55;
            int al = (int) (255 * fade);
            for (int i = 0; i < seg; i++) {
                double a0 = Math.PI * 2 * i / seg, a1 = Math.PI * 2 * (i + 1) / seg;
                Vec3 o0 = dir.scale(Math.cos(a0) * r).add(0, Math.sin(a0) * r, 0);
                Vec3 o1 = dir.scale(Math.cos(a1) * r).add(0, Math.sin(a1) * r, 0);
                for (int sd = -1; sd <= 1; sd += 2) {
                    Vec3 cc = c.add(axis.scale(th * sd));
                    float uc0 = 0.5f + (float) Math.cos(a0 + phi) * 0.5f, vc0 = 0.5f + (float) Math.sin(a0 + phi) * 0.5f;
                    float uc1 = 0.5f + (float) Math.cos(a1 + phi) * 0.5f, vc1 = 0.5f + (float) Math.sin(a1 + phi) * 0.5f;
                    GambitFx.v(top, m, cc, cam, 0.5f, 0.5f, sd > 0 ? 255 : 190, sd > 0 ? 255 : 190, sd > 0 ? 255 : 190, al);
                    GambitFx.v(top, m, sd > 0 ? cc.add(o0) : cc.add(o1), cam, sd > 0 ? uc0 : uc1, sd > 0 ? vc0 : vc1, sd > 0 ? 255 : 190, sd > 0 ? 255 : 190, sd > 0 ? 255 : 190, al);
                    GambitFx.v(top, m, sd > 0 ? cc.add(o1) : cc.add(o0), cam, sd > 0 ? uc1 : uc0, sd > 0 ? vc1 : vc0, sd > 0 ? 255 : 190, sd > 0 ? 255 : 190, sd > 0 ? 255 : 190, al);
                    GambitFx.v(top, m, cc, cam, 0.5f, 0.5f, sd > 0 ? 255 : 190, sd > 0 ? 255 : 190, sd > 0 ? 255 : 190, al);
                }
                float u0 = (i % 2) * 0.5f, u1 = u0 + 0.5f;
                GambitFx.quad(side, m, cam, c.add(axis.scale(-th)).add(o0), c.add(axis.scale(-th)).add(o1), c.add(axis.scale(th)).add(o1), c.add(axis.scale(th)).add(o0), u0, 0f, u1, 1f, 235, 235, 235, al);
            }
            VertexConsumer g = buffers.getBuffer(FxRenderTypes.additive(GambitFx.GLOW));
            GambitFx.billboard(g, m, cam, c, (float) (r * 2.8), 255, 205, 90, (int) (45 * fade));
            VertexConsumer tr = buffers.getBuffer(FxRenderTypes.translucent(GambitFx.SOLID));
            disc(tr, m, cam, new Vec3(x, f.pos.y + 0.07, z), (float) r * 0.9f, 0, 0, 0, (int) (90 * fade));
        } else {
            Vec3 p = spotPos(f);
            Vec3 at = new Vec3(p.x, f.pos.y + 0.1, p.z);
            float pulse = 0.8f + 0.2f * Mth.sin(t * 0.5f);
            VertexConsumer tr = buffers.getBuffer(FxRenderTypes.additive(GambitFx.GLOW));
            VertexConsumer fl = buffers.getBuffer(FxRenderTypes.translucent(GambitFx.SOLID));
            disc(fl, m, cam, at, f.a, 255, 245, 190, (int) (80 * pulse * fade));
            GambitFx.ring(tr, m, cam, at.add(0, 0.02, 0), f.a - 0.6f, 0.6f, 255, 235, 150, (int) (230 * fade));
            GambitFx.ring(tr, m, cam, at.add(0, 0.03, 0), f.a * 0.55f, 0.35f, 255, 255, 255, (int) (170 * fade));
            for (int sg = 0; sg < 4; sg++) {
                GambitFx.tube(tr, m, cam, at.add(0, sg * 7.0, 0), at.add(0, sg * 7.0 + 7.0, 0), f.a * (0.55f - sg * 0.1f), 255, 240, 170, (int) ((40 - sg * 9) * fade));
            }
            GambitFx.billboard(tr, m, cam, at.add(0, 0.8, 0), f.a * 1.4f, 255, 240, 170, (int) (70 * fade));
        }
    }

    // ---- casillas marcadas
    private static void tiles(MultiBufferSource.BufferSource buffers, Matrix4f m, Vec3 cam, Fx f, float t) {
        int col = f.extra & 1;
        int bx0 = Mth.floor(f.pos.x), bz0 = Mth.floor(f.pos.z);
        float tele = Mth.clamp(t / 44f, 0f, 1f);
        float strike = t > 44 ? Mth.clamp(1f - (t - 44) / 18f, 0f, 1f) : 0f;
        VertexConsumer g = buffers.getBuffer(FxRenderTypes.additive(GambitFx.GLOW));
        for (int i = -8; i <= 8; i++) {
            for (int j = -8; j <= 8; j++) {
                if (((i + j) & 1) != col) {
                    continue;
                }
                double cx = 6.0 * i, cz = 6.0 * j;
                if (cx * cx + cz * cz > (f.a + 1) * (f.a + 1)) {
                    continue;
                }
                double x0 = bx0 + 6 * i - 2, z0 = bz0 + 6 * j - 2;
                int al;
                int cr, cg, cb;
                if (t <= 44) {
                    float blink = 0.5f + 0.5f * Mth.sin(t * (0.5f + tele * 0.9f));
                    al = (int) ((40 + 130 * tele * blink));
                    cr = col == 0 ? 255 : 255;
                    cg = col == 0 ? 60 : 245;
                    cb = col == 0 ? 60 : 235;
                } else {
                    al = (int) (230 * strike);
                    cr = 255;
                    cg = 255;
                    cb = 255;
                }
                flatQuad(g, m, cam, x0, z0, x0 + 5, z0 + 5, f.pos.y + 0.1, cr, cg, cb, al);
                if (t > 44 && strike > 0.2f) {
                    GambitFx.billboard(g, m, cam, new Vec3(x0 + 2.5, f.pos.y + 1.2 + (1f - strike) * 3, z0 + 2.5), 3.2f * strike, cr, cg, cb, (int) (90 * strike));
                }
            }
        }
    }


    // ---- ruleta del suelo del Casino Carmesí: sectores peligrosos
    private static void wheelZone(MultiBufferSource.BufferSource buffers, Matrix4f m, Vec3 cam, Fx f, float t) {
        int called = f.extra & 1;
        float tele = f.b;
        boolean strike = t > tele;
        float tk = Mth.clamp(t / tele, 0f, 1f);
        float fade = strike ? Mth.clamp(1f - (t - tele) / Math.max(1f, f.life - tele), 0f, 1f) : 1f;
        VertexConsumer g = buffers.getBuffer(FxRenderTypes.additive(GambitFx.GLOW));
        double cx = Math.floor(f.pos.x), cz = Math.floor(f.pos.z);
        float blink = 0.5f + 0.5f * Mth.sin(t * (0.5f + tk * 0.9f));
        int al = strike ? (int) (235 * fade) : (int) (30 + 120 * tk * blink);
        double step = Math.PI * 2 / 37;
        for (int k = 0; k < 37; k++) {
            boolean red = k % 2 == 1;
            boolean danger = k == 0 || (called == 1 ? !red : red);
            if (!danger) {
                continue;
            }
            int cr = strike ? 255 : k == 0 ? 80 : 255, cg = strike ? 255 : k == 0 ? 255 : 70, cb = strike ? 255 : k == 0 ? 120 : 70;
            double a0 = -Math.PI + k * step, a1 = a0 + step;
            for (int ri = 0; ri < 6; ri++) {
                double r0 = 7.0 + ri * (26.5 / 6), r1 = r0 + 26.5 / 6;
                Vec3 p0 = new Vec3(cx + Math.cos(a0) * r0, f.pos.y, cz + Math.sin(a0) * r0);
                Vec3 p1 = new Vec3(cx + Math.cos(a0) * r1, f.pos.y, cz + Math.sin(a0) * r1);
                Vec3 p2 = new Vec3(cx + Math.cos(a1) * r1, f.pos.y, cz + Math.sin(a1) * r1);
                Vec3 p3 = new Vec3(cx + Math.cos(a1) * r0, f.pos.y, cz + Math.sin(a1) * r0);
                GambitFx.quad(g, m, cam, p0, p1, p2, p3, 0.5f, 0.5f, 0.5f, 0.5f, cr, cg, cb, al);
            }
        }
    }

    // ---- rayo de la tragamonedas
    private static void pillar(MultiBufferSource.BufferSource buffers, Matrix4f m, Vec3 cam, Fx f, float t) {
        VertexConsumer g = buffers.getBuffer(FxRenderTypes.additive(GambitFx.GLOW));
        VertexConsumer tr = buffers.getBuffer(FxRenderTypes.translucent(GambitFx.SOLID));
        Vec3 at = f.pos.add(0, 0.09, 0);
        float fade = Mth.clamp((f.life - t) / 4f, 0f, 1f);
        if (t < 22) {
            float k = t / 22f;
            disc(tr, m, cam, at, f.a, 255, 40, 120, (int) (50 + 60 * Mth.sin(t * 0.9f) * Mth.sin(t * 0.9f)));
            GambitFx.ring(g, m, cam, at.add(0, 0.02, 0), f.a - 0.4f, 0.4f, 255, 70, 150, 210);
            GambitFx.ring(g, m, cam, at.add(0, 0.03, 0), Math.max(0.1f, f.a * (1f - k)), 0.3f, 255, 255, 255, 230);
        } else {
            float k = (t - 22f) / 12f;
            float r = f.a * (0.8f - 0.3f * k);
            for (int sg = 0; sg < 5; sg++) {
                GambitFx.tube(g, m, cam, f.pos.add(0, sg * 8.0, 0), f.pos.add(0, sg * 8.0 + 8.0, 0), r * (1f - sg * 0.08f), 255, 80, 170, (int) (120 * fade));
                GambitFx.tube(g, m, cam, f.pos.add(0, sg * 8.0, 0), f.pos.add(0, sg * 8.0 + 8.0, 0), r * 0.5f * (1f - sg * 0.08f), 255, 235, 245, (int) (200 * fade));
            }
            GambitFx.ring(g, m, cam, at.add(0, 0.05, 0), f.a * (0.5f + k * 1.2f), 0.9f, 255, 160, 210, (int) (200 * fade));
            GambitFx.billboard(g, m, cam, f.pos.add(0, 1.2, 0), f.a * 2.2f, 255, 190, 230, (int) (150 * fade));
        }
    }

    // ---- bomba del bufón
    private static void bomb(MultiBufferSource.BufferSource buffers, Matrix4f m, Vec3 cam, Fx f, float t) {
        float k = Mth.clamp(t / f.life, 0f, 1f);
        float fall = Mth.clamp(t / 50f, 0f, 1f);
        float fade = Mth.clamp((f.life + 6 - t) / 6f, 0f, 1f);
        float pulse = 0.5f + 0.5f * Mth.sin(t * (0.3f + k * 1.4f));
        VertexConsumer g = buffers.getBuffer(FxRenderTypes.additive(GambitFx.GLOW));
        VertexConsumer tr = buffers.getBuffer(FxRenderTypes.translucent(GambitFx.SOLID));
        Vec3 at = f.pos.add(0, 0.09, 0);
        disc(tr, m, cam, at, f.a, 255, 40, 50, (int) ((24 + 70 * pulse * (0.3f + k)) * fade));
        GambitFx.ring(g, m, cam, at.add(0, 0.02, 0), f.a - 0.6f, 0.6f, 255, 80, 60, (int) (220 * fade));
        GambitFx.ring(g, m, cam, at.add(0, 0.03, 0), Math.max(0.2f, f.a * (1f - k)), 0.5f, 255, 255, 255, (int) (230 * fade));
        if (t >= f.life) {
            float kk = (t - f.life) / 16f;
            GambitFx.ring(g, m, cam, at.add(0, 0.2, 0), f.a * (0.2f + kk), 2.2f, 255, 220, 120, (int) (230 * Mth.clamp(1f - kk, 0f, 1f)));
            return;
        }
        float y = (float) (f.pos.y + 2.6f + (1f - fall * fall) * 36f + 0.25f * Mth.sin(t * 0.4f) * fall);
        Vec3 c = new Vec3(f.pos.x, y, f.pos.z);
        float R = 2.4f * (1f + 0.07f * pulse * k * 3f);
        VertexConsumer sol = buffers.getBuffer(FxRenderTypes.solid(GambitFx.SOLID));
        int lon = 14, lat = 8;
        for (int i = 0; i < lon; i++) {
            double a0 = Math.PI * 2 * i / lon + t * 0.05, a1 = Math.PI * 2 * (i + 1) / lon + t * 0.05;
            boolean red = (i & 1) == 0;
            int cr = red ? 235 : 250, cg = red ? 40 : 245, cb = red ? 55 : 235;
            if (pulse > 0.8f && k > 0.5f) {
                cr = 255;
                cg = red ? 200 : 255;
                cb = red ? 120 : 255;
            }
            for (int j = 0; j < lat; j++) {
                double p0 = Math.PI * j / lat - Math.PI / 2, p1 = Math.PI * (j + 1) / lat - Math.PI / 2;
                Vec3 v00 = c.add(Math.cos(a0) * Math.cos(p0) * R, Math.sin(p0) * R, Math.sin(a0) * Math.cos(p0) * R);
                Vec3 v10 = c.add(Math.cos(a1) * Math.cos(p0) * R, Math.sin(p0) * R, Math.sin(a1) * Math.cos(p0) * R);
                Vec3 v11 = c.add(Math.cos(a1) * Math.cos(p1) * R, Math.sin(p1) * R, Math.sin(a1) * Math.cos(p1) * R);
                Vec3 v01 = c.add(Math.cos(a0) * Math.cos(p1) * R, Math.sin(p1) * R, Math.sin(a0) * Math.cos(p1) * R);
                float sh = 0.55f + 0.45f * (float) Math.max(0, Math.sin((p0 + p1) / 2) * 0.8 + 0.4);
                GambitFx.quad(sol, m, cam, v00, v10, v11, v01, 0.4f, 0.4f, 0.6f, 0.6f, (int) (cr * sh), (int) (cg * sh), (int) (cb * sh), (int) (255 * fade));
            }
        }
        colBox(sol, m, cam, c.add(0, R + 0.5, 0), UP, new Vec3(1, 0, 0), new Vec3(0, 0, 1), 1.0f, 0.5f, 0.5f, 60, 50, 50, (int) (255 * fade));
        GambitFx.billboard(g, m, cam, c.add(0, R + 1.2, 0), 1.6f + 0.8f * pulse, 255, 190, 80, (int) (230 * fade));
        GambitFx.billboard(g, m, cam, c, R * 3.2f, 255, 90, 70, (int) ((40 + 70 * pulse * k) * fade));
    }

    // ---- onda del 777
    private static void shock(MultiBufferSource.BufferSource buffers, Matrix4f m, Vec3 cam, Fx f, float t) {
        float k = Mth.clamp(t / f.life, 0f, 1f);
        float r = f.a * k;
        float fade = Mth.clamp(1f - k * 0.6f, 0f, 1f);
        VertexConsumer g = buffers.getBuffer(FxRenderTypes.additive(GambitFx.GLOW));
        int n = Mth.clamp((int) (r * 0.9f), 24, 72);
        for (int i = 0; i < n; i++) {
            double a0 = Math.PI * 2 * i / n, a1 = Math.PI * 2 * (i + 1) / n;
            Vec3 p0 = f.pos.add(Math.cos(a0) * r, 0.1, Math.sin(a0) * r);
            Vec3 p1 = f.pos.add(Math.cos(a1) * r, 0.1, Math.sin(a1) * r);
            boolean red = (i / 3) % 2 == 0;
            GambitFx.quad(g, m, cam, p0, p1, p1.add(0, 6, 0), p0.add(0, 6, 0), 0.5f, 0.5f, 0.5f, 0.5f, red ? 255 : 255, red ? 90 : 220, red ? 90 : 110, (int) (150 * fade));
            GambitFx.quad(g, m, cam, p0, p1, p1.add(0, 1.4, 0), p0.add(0, 1.4, 0), 0.5f, 0.5f, 0.5f, 0.5f, 255, 255, 240, (int) (230 * fade));
        }
        GambitFx.ring(g, m, cam, f.pos.add(0, 0.12, 0), Math.max(0.5f, r - 3f), 3f, 255, 235, 150, (int) (180 * fade));
        if (t < 8) {
            GambitFx.billboard(g, m, cam, f.pos.add(0, 3, 0), 26f * (1f - t / 8f), 255, 240, 200, 200);
        }
    }

    // ---- tragamonedas colosal (con patas)
    private static void slotBig(MultiBufferSource.BufferSource buffers, Matrix4f m, Vec3 cam, Fx f, float t) {
        float sc = f.a;
        GambitFx.slotAt(buffers, m, cam, f.pos, f.dir, f.extra, t, f.life, sc, (int) f.b, 12);
        VertexConsumer sol = buffers.getBuffer(FxRenderTypes.solid(GambitFx.SOLID));
        Vec3 fw = new Vec3(f.dir.x, 0, f.dir.z).normalize();
        Vec3 right = new Vec3(-fw.z, 0, fw.x);
        float pop = Mth.clamp(t / 6f, 0f, 1f);
        float fade = Mth.clamp((f.life - t) / 6f, 0f, 1f);
        double bottom = f.pos.y - 1.35 * 0.5 * sc * pop;
        double floor = f.pos.y - sc;
        for (int sd = -1; sd <= 1; sd += 2) {
            double off = sd * (sc * pop + 0.15);
            Vec3 lc = new Vec3(f.pos.x + right.x * off, (bottom + floor) * 0.5, f.pos.z + right.z * off);
            colBox(sol, m, cam, lc, UP, right, fw, (float) Math.max(0.1, bottom - floor), 1.1f, 1.1f, 255, 205, 60, (int) (255 * fade));
        }
        VertexConsumer g = buffers.getBuffer(FxRenderTypes.additive(GambitFx.GLOW));
        GambitFx.ring(g, m, cam, new Vec3(f.pos.x, floor + 0.12, f.pos.z), sc * 1.6f, 0.6f, 255, 215, 90, (int) (110 * fade));
    }

    // ---- destello al revelar un evento / onda de impacto
    private static void reveal(MultiBufferSource.BufferSource buffers, Matrix4f m, Vec3 cam, Fx f, float t) {
        VertexConsumer g = buffers.getBuffer(FxRenderTypes.additive(GambitFx.GLOW));
        float k = Mth.clamp(t / f.life, 0f, 1f);
        float fade = 1f - k;
        GambitFx.billboard(g, m, cam, f.pos.add(0, 1.5, 0), 4f + k * 14f, 255, 235, 150, (int) (200 * fade));
        GambitFx.ring(g, m, cam, f.pos.add(0, -GiantDie.HALF + 0.14, 0), 2f + k * 12f, 1.0f, 255, 220, 110, (int) (190 * fade));
    }

    private static void impactRing(MultiBufferSource.BufferSource buffers, Matrix4f m, Vec3 cam, Fx f, float t) {
        VertexConsumer g = buffers.getBuffer(FxRenderTypes.additive(GambitFx.GLOW));
        float k = Mth.clamp(t / f.life, 0f, 1f);
        float fade = 1f - k;
        GambitFx.ring(g, m, cam, f.pos.add(0, 0.12, 0), f.a * (0.2f + 0.8f * k), 0.9f + k * 0.8f, 255, 225, 140, (int) (200 * fade));
        GambitFx.billboard(g, m, cam, f.pos.add(0, 0.6, 0), f.a * 0.7f * (1f - k * 0.5f), 255, 200, 90, (int) (110 * fade));
    }

    /** 0 pegado a la cámara y 1 desde "outer" bloques: los destellos grandes nunca deben tapar la pantalla. */
    private static float near(Vec3 cam, Vec3 p, double inner, double outer) {
        return (float) Mth.clamp((cam.distanceTo(p) - inner) / (outer - inner), 0.0, 1.0);
    }

    private CasaFx() {
    }
}
