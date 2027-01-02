package com.jetvalley.magiaclover.client.render;

import com.jetvalley.magiaclover.MagiaClover;
import com.jetvalley.magiaclover.network.CircleFxPacket;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/** Círculos mágicos por capas giratorias (disco, estrella, dos anillos y un halo), ambientados según el libro. */
public final class MagicCircles {
    private static final class Circle {
        int book;
        Vec3 pos;
        Vec3 normal;
        float radius;
        int delay;
        int life;
        int age;
        float spin;          // sentido y velocidad relativa
        boolean ground;
        net.minecraft.world.entity.Entity follow;
        Vec3 off = Vec3.ZERO;
        float roll;          // giro inicial
    }

    private static final List<Circle> CIRCLES = new ArrayList<>();
    private static final ResourceLocation[][] TEX = new ResourceLocation[8][6];
    private static final String[] NAMES = {"disc", "disc2", "star", "ring1", "ring2", "emblem"};

    private static ResourceLocation tex(int book, int layer) {
        int b = book == 7 ? 7 : book == 6 ? 6 : book == 5 ? 5 : book == 4 ? 4 : book == 3 ? 3 : book == 2 ? 2 : 1;
        if (TEX[b][layer] == null) {
            TEX[b][layer] = new ResourceLocation(MagiaClover.MODID,
                    "textures/fx/circle_" + (b == 1 ? "plantas" : b == 3 ? "godspeed" : b == 4 ? "rey_maldito" : b == 5 ? "baraja" : b == 6 ? "agua" : b == 7 ? "marea" : "cuervos") + "_" + NAMES[layer] + ".png");
        }
        return TEX[b][layer];
    }

    public static void spawn(CircleFxPacket p) {
        Vec3 look = new Vec3(p.lx, p.ly, p.lz).normalize();
        Vec3 eye = new Vec3(p.x, p.y + p.eyeHeight, p.z);
        Vec3 feet = new Vec3(p.x, p.y + 0.06, p.z);
        Vec3 up = new Vec3(0, 1, 0);
        int before = CIRCLES.size();
        switch (p.style) {
            case CircleFxPacket.TUNNEL -> {
                for (int i = 0; i < 3; i++) {
                    add(p.book, eye.add(look.scale(1.7 + i * 0.95)).add(0, -0.15, 0), look.scale(-1),
                            1.05f - i * 0.17f, i * 3, 24, (i % 2 == 0 ? 1 : -1), false);
                }
            }
            case CircleFxPacket.BEHIND -> {
                // un solo círculo vertical a la espalda, entre la cabeza y la espalda, de cara al exterior
                Vec3 flat = new Vec3(look.x, 0, look.z);
                flat = flat.lengthSqr() < 1.0E-4 ? new Vec3(0, 0, 1) : flat.normalize();
                Vec3 pos = new Vec3(p.x, p.y + p.eyeHeight - 0.35, p.z).subtract(flat.scale(1.05));
                add(p.book, pos, flat, 1.15f, 0, 20, 1, false);
            }
            case CircleFxPacket.GROUND -> {
                add(p.book, feet, up, 2.3f, 0, 38, 1, true);
                add(p.book, feet.add(0, 1.0, 0), up, 1.5f, 6, 30, -1, true);
            }
            case CircleFxPacket.ULTIMATE -> {
                add(p.book, feet, up, 5.8f, 0, 80, 1, true);
                add(p.book, feet.add(0, 0.9, 0), up, 3.6f, 8, 72, -1, true);
                add(p.book, eye.add(look.scale(6.5)).add(0, 0.6, 0), look.scale(-1), 3.0f, 10, 64, 1, false);
                for (int i = 0; i < 6; i++) {
                    double a = i * Math.PI / 3 + 0.4;
                    Vec3 c = new Vec3(p.x + Math.cos(a) * 3.4, p.y + 1.7, p.z + Math.sin(a) * 3.4);
                    Vec3 n = new Vec3(-Math.cos(a), 0, -Math.sin(a));
                    add(p.book, c, n, 0.95f, 14 + i * 2, 54, (i % 2 == 0 ? 1 : -1), false);
                }
            }
            default -> add(p.book, eye.add(look.scale(1.9)).add(0, -0.1, 0), look.scale(-1), 1.15f, 0, 24, 1, false);
        }
        if (p.follow && Minecraft.getInstance().level != null) {
            net.minecraft.world.entity.Entity who = null;
            double best = 4;
            for (net.minecraft.world.entity.Entity e : Minecraft.getInstance().level.players()) {
                double dd = e.position().distanceToSqr(p.x, p.y, p.z);
                if (dd < best) {
                    best = dd;
                    who = e;
                }
            }
            if (who != null) {
                for (int i = before; i < CIRCLES.size(); i++) {
                    CIRCLES.get(i).follow = who;
                    CIRCLES.get(i).off = CIRCLES.get(i).pos.subtract(who.position());
                }
            }
        }
    }

    private static void add(int book, Vec3 pos, Vec3 normal, float radius, int delay, int life, int spinDir, boolean ground) {
        Circle c = new Circle();
        c.book = book;
        c.pos = pos;
        c.normal = normal;
        c.radius = radius;
        c.delay = delay;
        c.life = life;
        c.spin = spinDir;
        c.ground = ground;
        c.roll = (float) (Math.random() * Math.PI * 2);
        CIRCLES.add(c);
    }

    /** Círculo plano en el suelo (para efectos grandes como el Girasol). */
    public static void groundCircle(int book, Vec3 pos, float radius, int life) {
        groundCircle(book, pos, radius, life, 0);
    }

    public static void groundCircle(int book, Vec3 pos, float radius, int life, int delay) {
        add(book, pos, new Vec3(0, 1, 0), radius, delay, life, 1, true);
    }

    public static void tick() {
        if (++surfAge > 40) {
            SURF.clear();
            surfAge = 0;
        }
        ClientLevel level = Minecraft.getInstance().level;
        for (Circle c : CIRCLES) {
            if (c.follow != null && c.follow.isAlive()) {
                c.pos = c.follow.position().add(c.off);
            }
        }
        Iterator<Circle> it = CIRCLES.iterator();
        while (it.hasNext()) {
            Circle c = it.next();
            if (c.delay > 0) {
                c.delay--;
                continue;
            }
            c.age++;
            if (c.age > c.life) {
                it.remove();
                continue;
            }
            if (level != null) {
                particles(level, c);
            }
        }
    }

    private static void basis(Vec3 n, Vec3[] out) {
        Vec3 ref = Math.abs(n.y) > 0.95 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 right = n.cross(ref).normalize();
        Vec3 up = right.cross(n).normalize();
        out[0] = right;
        out[1] = up;
    }

    private static float appear(Circle c, float partial) {
        float t = c.age + partial;
        float in = Mth.clamp(t / 7.0f, 0, 1);
        float over = in < 1 ? (float) (1 - Math.pow(1 - in, 3) + Math.sin(in * Math.PI) * 0.12f) : 1;
        float out = Mth.clamp((c.life - t) / 10.0f, 0, 1);
        return over * (0.9f + 0.1f * out) ;
    }

    private static float alpha(Circle c, float partial) {
        float t = c.age + partial;
        return Mth.clamp(t / 4.0f, 0, 1) * Mth.clamp((c.life - t) / 10.0f, 0, 1);
    }

    private static void particles(ClientLevel level, Circle c) {
        Vec3[] b = new Vec3[2];
        basis(c.normal, b);
        float r = c.radius * appear(c, 0) * 0.93f;
        boolean plant = c.book != 2;
        boolean water = c.book == 6 || c.book == 7;
        Vector3f color = water ? new Vector3f(0.35f, 0.85f, 1.0f) : plant ? new Vector3f(0.55f, 1.0f, 0.35f) : new Vector3f(0.7f, 0.45f, 1.0f);
        int n = c.ground ? 2 : 1;
        for (int i = 0; i < n; i++) {
            double a = Math.random() * Math.PI * 2;
            Vec3 edge = c.pos.add(b[0].scale(Math.cos(a) * r)).add(b[1].scale(Math.sin(a) * r));
            Vec3 v = c.ground ? new Vec3(0, 0.05 + Math.random() * 0.05, 0) : c.normal.scale(0.02);
            level.addParticle(new DustParticleOptions(color, 0.7f), edge.x, edge.y, edge.z, v.x, v.y, v.z);
            if (Math.random() < 0.06) {
                level.addParticle(ParticleTypes.END_ROD, edge.x, edge.y, edge.z, v.x * 0.6, v.y * 0.6 + 0.01, v.z * 0.6);
            }
        }
    }

    // ---- círculos mientras se mantiene R (carga o apuntado)
    private static boolean holdOn;
    private static int holdBook;
    private static float holdFrac;
    private static Vec3 holdAim;
    private static int holdAge;

    public static void setHold(int book, float frac, Vec3 aim) {
        if (!holdOn) {
            holdAge = 0;
        }
        holdOn = true;
        holdBook = book;
        holdFrac = frac;
        holdAim = aim;
        holdAge++;
        ClientLevel level = Minecraft.getInstance().level;
        var pl = Minecraft.getInstance().player;
        if (level != null && pl != null && book == 3) {
            double a = Math.random() * Math.PI * 2;
            double rr = (1.1 + 0.7 * frac);
            level.addParticle(ParticleTypes.ELECTRIC_SPARK, pl.getX() + Math.cos(a) * rr, pl.getY() + 0.1, pl.getZ() + Math.sin(a) * rr, 0, 0.05, 0);
        } else if (level != null && pl != null) {
            Vec3 look = pl.getLookAngle();
            Vec3 center = pl.getEyePosition().add(look.scale(1.6)).add(0, -0.15, 0);
            Vec3[] b = new Vec3[2];
            basis(look.scale(-1), b);
            boolean plant = holdBook != 2;
            Vector3f color = plant ? new Vector3f(0.55f, 1.0f, 0.35f) : new Vector3f(0.7f, 0.45f, 1.0f);
            float r = (0.55f + 0.65f * holdFrac) * 0.93f;
            double a = Math.random() * Math.PI * 2;
            Vec3 edge = center.add(b[0].scale(Math.cos(a) * r)).add(b[1].scale(Math.sin(a) * r));
            level.addParticle(new DustParticleOptions(color, 0.7f), edge.x, edge.y, edge.z, 0, 0, 0);
            if (holdFrac >= 1f && Math.random() < 0.5) {
                level.addParticle(ParticleTypes.END_ROD, edge.x, edge.y, edge.z, 0, 0.01, 0);
            }
        }
    }

    public static void clearHold() {
        holdOn = false;
        holdAim = null;
    }

    private static void renderHold(PoseStack ps, MultiBufferSource.BufferSource buffers, Vec3 cam, float partial) {
        var pl = Minecraft.getInstance().player;
        if (pl == null) {
            return;
        }
        Vec3 look = pl.getViewVector(partial);
        Vec3 eye = pl.getEyePosition(partial);
        float t = holdAge + partial;
        float grow = Mth.clamp(t / 6f, 0, 1);
        // círculo principal delante de la mano, crece con la carga; uno menor más adelante
        Circle c = new Circle();
        c.book = holdBook;
        c.normal = look.scale(-1);
        c.spin = 1;
        c.roll = 0;
        c.pos = eye.add(look.scale(1.6)).add(0, -0.15, 0);
        c.radius = (0.55f + 0.65f * holdFrac) * grow;
        float fp = Minecraft.getInstance().options.getCameraType().isFirstPerson() ? 0.15f : 1f;
        if (holdBook == 3) {
            // Godspeed: un único círculo a los pies (la velocidad nace de las piernas)
            Circle f = new Circle();
            f.book = 3;
            f.normal = new Vec3(0, 1, 0);
            f.spin = 1;
            f.ground = true;
            Vec3 feet = pl.getPosition(partial);
            f.pos = feet.add(0, 0.06, 0);
            f.radius = (1.1f + 0.7f * holdFrac) * grow;
            drawCircle(f, ps, buffers, cam, t, 0.9f, 1);
            for (int book = 1; book <= 6; book++) {
                for (int l = 0; l < 5; l++) {
                    buffers.endBatch(FxRenderTypes.additive(tex(book, l)));
                    buffers.endBatch(FxRenderTypes.translucent(tex(book, l)));
                }
            }
            return;
        }
        drawCircle(c, ps, buffers, cam, t, 1f * fp, 1);
        Circle c2 = new Circle();
        c2.book = holdBook;
        c2.normal = look.scale(-1);
        c2.spin = -1;
        c2.pos = eye.add(look.scale(2.5)).add(0, -0.15, 0);
        c2.radius = (0.3f + 0.4f * holdFrac) * grow;
        drawCircle(c2, ps, buffers, cam, t, 0.8f * fp, 1);
        if (holdAim != null) {
            Circle g = new Circle();
            g.book = holdBook;
            g.normal = new Vec3(0, 1, 0);
            g.spin = 1;
            g.ground = true;
            g.pos = holdAim.add(0, 0.07, 0);
            g.radius = 2.6f * grow;
            drawCircle(g, ps, buffers, cam, t, 0.85f, 1);
        }
        for (int book = 1; book <= 7; book++) {
            for (int l = 0; l < (book == 7 ? 6 : 5); l++) {
                buffers.endBatch(FxRenderTypes.additive(tex(book, l)));
                buffers.endBatch(FxRenderTypes.translucent(tex(book, l)));
            }
        }
    }

    private static void drawCircle(Circle c, PoseStack ps, MultiBufferSource.BufferSource buffers, Vec3 cam, float t, float al, int unused) {
        Vec3[] b = new Vec3[2];
        basis(c.normal, b);
        ps.pushPose();
        ps.translate(c.pos.x - cam.x, c.pos.y - cam.y, c.pos.z - cam.z);
        gOrigin = c.pos;
        Matrix4f m = ps.last().pose();
        float dir = c.spin;
        float sc = c.radius;
        layer(buffers, m, b, c, 0, c.roll + t * 0.012f * dir, sc, al * 0.92f, false);
        layer(buffers, m, b, c, 1, c.roll - t * 0.020f * dir, sc, al * 0.55f, true);
        layer(buffers, m, b, c, 2, c.roll - t * 0.035f * dir, sc, al * 0.85f, true);
        layer(buffers, m, b, c, 3, c.roll + t * 0.050f * dir, sc, al, true);
        layer(buffers, m, b, c, 3, c.roll - t * 0.030f * dir, sc * 1.10f, al * 0.30f, true);
        layer(buffers, m, b, c, 4, c.roll - t * 0.022f * dir, sc, al, true);
        emblem(buffers, m, b, c, t, sc, al);
        ps.popPose();
    }

    public static void render(PoseStack ps, MultiBufferSource.BufferSource buffers, Vec3 cam, float partial) {
        if (holdOn) {
            renderHold(ps, buffers, cam, partial);
        }
        if (CIRCLES.isEmpty()) {
            return;
        }
        for (Circle c : CIRCLES) {
            if (c.delay > 0) {
                continue;
            }
            float t = c.age + partial;
            float sc = c.radius * appear(c, partial);
            float al = alpha(c, partial);
            if (Minecraft.getInstance().options.getCameraType().isFirstPerson() && c.follow == Minecraft.getInstance().player) {
                al *= 0.17f;
            }
            if (al <= 0.01f) {
                continue;
            }
            Vec3[] b = new Vec3[2];
            basis(c.normal, b);
            ps.pushPose();
            Vec3 cp = c.follow != null && c.follow.isAlive() ? c.follow.getPosition(partial).add(c.off) : c.pos;
            ps.translate(cp.x - cam.x, cp.y - cam.y, cp.z - cam.z);
            gOrigin = cp;
            Matrix4f m = ps.last().pose();
            float dir = c.spin;
            // capa: textura, giro (rad/tick), escala relativa, alpha, aditivo
            layer(buffers, m, b, c, 0, c.roll + t * 0.012f * dir, sc, al * 0.92f, false);
            layer(buffers, m, b, c, 1, c.roll - t * 0.020f * dir, sc, al * 0.55f, true);
            layer(buffers, m, b, c, 2, c.roll - t * 0.035f * dir, sc, al * 0.85f, true);
            layer(buffers, m, b, c, 3, c.roll + t * 0.050f * dir, sc, al, true);
            layer(buffers, m, b, c, 3, c.roll - t * 0.030f * dir, sc * 1.10f, al * 0.30f, true);  // halo en remolino
            layer(buffers, m, b, c, 4, c.roll - t * 0.022f * dir, sc, al, true);
            emblem(buffers, m, b, c, t, sc, al);
            ps.popPose();
        }
        for (int book = 1; book <= 7; book++) {
            for (int l = 0; l < (book == 7 ? 6 : 5); l++) {
                buffers.endBatch(FxRenderTypes.additive(tex(book, l)));
                buffers.endBatch(FxRenderTypes.translucent(tex(book, l)));
            }
        }
    }

    /** Emblema central del círculo de Marea (la gran ola): no gira con las capas, solo se mece despacio. */
    private static void emblem(MultiBufferSource.BufferSource buffers, Matrix4f m, Vec3[] b, Circle c, float t, float sc, float al) {
        if (c.book != 7) {
            return;
        }
        float pulse = 1f + 0.025f * Mth.sin(t * 0.18f);
        layer(buffers, m, b, c, 5, 0.05f * Mth.sin(t * 0.05f), sc * pulse, al, false);
    }

    private static void layer(MultiBufferSource.BufferSource buffers, Matrix4f m, Vec3[] b, Circle c, int layer,
                              float rot, float scale, float alpha, boolean additive) {
        ResourceLocation t = tex(c.book, layer);
        RenderType type = additive ? FxRenderTypes.additive(t) : FxRenderTypes.translucent(t);
        VertexConsumer vc = buffers.getBuffer(type);
        float s = scale / 0.98f;
        float cr = (float) Math.cos(rot) * s;
        float sr = (float) Math.sin(rot) * s;
        // ejes del plano, rotados
        Vec3 ax = b[0].scale(cr).add(b[1].scale(sr));
        Vec3 ay = b[1].scale(cr).subtract(b[0].scale(sr));
        int a = (int) (Mth.clamp(alpha, 0, 1) * 255);
        if (c.ground && gOrigin != null) {
            groundMesh(vc, m, ax, ay, a, scale);
            return;
        }
        corner(vc, m, ax, ay, -1, -1, 0, 1, a);
        corner(vc, m, ax, ay, 1, -1, 1, 1, a);
        corner(vc, m, ax, ay, 1, 1, 1, 0, a);
        corner(vc, m, ax, ay, -1, 1, 0, 0, a);
    }

    // ---- círculos de suelo: malla que sigue el relieve (un plano recto se hundía en cuestas, nieve, arena...)
    private static Vec3 gOrigin;
    private static final Map<Long, Float> SURF = new HashMap<>();
    private static int surfAge;

    private static float surface(int ix, int iz, int ry) {
        long key = ((long) (ix & 0x3FFFFFF) << 38) | ((long) (iz & 0x3FFFFFF) << 12) | ((ry + 64) & 0xFFF);
        Float v = SURF.get(key);
        if (v != null) {
            return v;
        }
        ClientLevel lv = Minecraft.getInstance().level;
        float res = ry;
        if (lv != null) {
            BlockPos.MutableBlockPos bp = new BlockPos.MutableBlockPos();
            for (int y = ry + 2; y >= ry - 5; y--) {
                bp.set(ix, y, iz);
                BlockState st = lv.getBlockState(bp);
                if (st.isAir()) {
                    continue;
                }
                if (!st.getFluidState().isEmpty()) {
                    res = y + Math.max(0.2f, st.getFluidState().getHeight(lv, bp));
                    break;
                }
                if (st.is(Blocks.SNOW)) {
                    res = y + 0.125f * st.getValue(SnowLayerBlock.LAYERS);
                    break;
                }
                VoxelShape sh = st.getCollisionShape(lv, bp);
                if (!sh.isEmpty()) {
                    res = (float) (y + sh.max(Direction.Axis.Y));
                    break;
                }
            }
        }
        if (SURF.size() > 6000) {
            SURF.clear();
        }
        SURF.put(key, res);
        return res;
    }

    /** Altura del suelo en un punto: el máximo de las columnas vecinas, para que el plano nunca quede bajo el bloque. */
    private static float groundH(double wx, double wz, int ry) {
        float h = -1e9f;
        for (int dx = -1; dx <= 1; dx += 2) {
            for (int dz = -1; dz <= 1; dz += 2) {
                h = Math.max(h, surface(Mth.floor(wx + dx * 0.3), Mth.floor(wz + dz * 0.3), ry));
            }
        }
        return h;
    }

    private static void groundMesh(VertexConsumer vc, Matrix4f m, Vec3 ax, Vec3 ay, int a, float scale) {
        int n = Mth.clamp(Math.round(scale * 2.2f), 4, 18);
        int ry = Mth.floor(gOrigin.y);
        // por encima de las alfombras (ruleta, pisos), cuyo despegue del suelo crece con la distancia a la cámara
        Vec3 cp = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        double dd = Math.sqrt(gOrigin.distanceToSqr(cp));
        double lift = 0.09 + 0.004 * dd;
        float[] ys = new float[(n + 1) * (n + 1)];
        for (int i = 0; i <= n; i++) {
            float sx = -1f + 2f * i / n;
            for (int j = 0; j <= n; j++) {
                float sy = -1f + 2f * j / n;
                double wx = gOrigin.x + ax.x * sx + ay.x * sy;
                double wz = gOrigin.z + ax.z * sx + ay.z * sy;
                ys[i * (n + 1) + j] = (float) (groundH(wx, wz, ry) + lift - gOrigin.y);
            }
        }
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                for (int k = 0; k < 4; k++) {
                    int ii = i + ((k == 1 || k == 2) ? 1 : 0);
                    int jj = j + (k >= 2 ? 1 : 0);
                    float sx = -1f + 2f * ii / n;
                    float sy = -1f + 2f * jj / n;
                    vc.vertex(m, (float) (ax.x * sx + ay.x * sy), ys[ii * (n + 1) + jj], (float) (ax.z * sx + ay.z * sy))
                            .color(255, 255, 255, a).uv((sx + 1f) * 0.5f, (1f - sy) * 0.5f).endVertex();
                }
            }
        }
    }

    private static void corner(VertexConsumer vc, Matrix4f m, Vec3 ax, Vec3 ay, int sx, int sy, float u, float v, int a) {
        vc.vertex(m, (float) (ax.x * sx + ay.x * sy), (float) (ax.y * sx + ay.y * sy), (float) (ax.z * sx + ay.z * sy))
                .color(255, 255, 255, a).uv(u, v).endVertex();
    }

    public static void clear() {
        CIRCLES.clear();
        holdOn = false;
    }

    private MagicCircles() {
    }
}
