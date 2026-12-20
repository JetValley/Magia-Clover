package com.jetvalley.magiaclover.client.render;

import com.jetvalley.magiaclover.network.TowerSyncPacket;
import com.jetvalley.magiaclover.registry.ModItems;
import com.jetvalley.magiaclover.world.TowerBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix4f;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * Libros vivos de la Torre del Mago (solo cliente): algunos flotan siempre por la sala y, de vez en cuando,
 * un libro sale de un estante y vuela a otro (arriba, abajo o al lado) como si la biblioteca se ordenara sola.
 */
public final class TowerBooks {
    private static final int AMBIENT = 38;
    private static final double RANGE = 44.0;
    private static final Vector3f[] PALETTE = {
            new Vector3f(1.0f, 0.78f, 0.25f), new Vector3f(0.35f, 0.9f, 1.0f), new Vector3f(0.45f, 1.0f, 0.5f),
            new Vector3f(1.0f, 0.55f, 0.85f), new Vector3f(1.0f, 0.55f, 0.2f), new Vector3f(0.95f, 0.95f, 1.0f),
            new Vector3f(0.7f, 0.5f, 1.0f)};

    private static boolean built;
    private static Vec3 center = Vec3.ZERO;
    private static int floorY;
    private static final ItemStack BOOK = new ItemStack(ModItems.GRIMOIRE.get());

    private static final double[] RAD = new double[AMBIENT];
    private static final double[] HGT = new double[AMBIENT];
    private static final double[] OMG = new double[AMBIENT];
    private static final double[] PHS = new double[AMBIENT];
    private static final double[] BOB = new double[AMBIENT];
    private static final double[] SCL = new double[AMBIENT];

    private static final class Flight {
        double a1, h1, a2, h2;
        int age;
        int dur;
        int color;
    }

    private static final List<Flight> FLIGHTS = new ArrayList<>();
    private static final Random RND = new Random();

    static {
        Random r = new Random(4242);
        for (int i = 0; i < AMBIENT; i++) {
            RAD[i] = 2.5 + r.nextDouble() * 8.2;
            HGT[i] = 3 + r.nextDouble() * (TowerBuilder.WALL_H - 8);
            OMG[i] = (r.nextBoolean() ? 1 : -1) * (0.004 + r.nextDouble() * 0.010);
            PHS[i] = r.nextDouble() * Math.PI * 2;
            BOB[i] = 0.3 + r.nextDouble() * 0.7;
            SCL[i] = 0.9 + r.nextDouble() * 0.7;
        }
    }

    public static void sync(TowerSyncPacket p) {
        built = p.built;
        center = new Vec3(p.center.getX() + 0.5, p.center.getY(), p.center.getZ() + 0.5);
        floorY = p.floorY;
    }

    public static void clear() {
        built = false;
        FLIGHTS.clear();
    }

    private static boolean near(Minecraft mc) {
        if (!built || mc.player == null || mc.level == null) {
            return false;
        }
        double dx = mc.player.getX() - center.x;
        double dz = mc.player.getZ() - center.z;
        double dy = mc.player.getY() - center.y;
        return dx * dx + dz * dz < RANGE * RANGE && dy > -20 && dy < 90;
    }

    private static Vec3 ambientPos(int i, double time) {
        double ang = PHS[i] + OMG[i] * time;
        double r = RAD[i] + 0.6 * Math.sin(time * 0.01 + i);
        double y = center.y + HGT[i] + BOB[i] * Math.sin(time * 0.05 + PHS[i]);
        return new Vec3(center.x + Math.cos(ang) * r, y, center.z + Math.sin(ang) * r);
    }

    private static Vec3 wallPos(double ang, double h, double r) {
        return new Vec3(center.x + Math.cos(ang) * r, center.y + h, center.z + Math.sin(ang) * r);
    }

    private static Vec3 flightPos(Flight f, double t) {
        double u = Math.min(1.0, t / f.dur);
        Vec3 a = wallPos(f.a1, f.h1, TowerBuilder.R_IN - 0.2);
        Vec3 b = wallPos(f.a2, f.h2, TowerBuilder.R_IN - 0.2);
        if (u < 0.12) {
            double e = smooth(u / 0.12);
            return wallPos(f.a1, f.h1, TowerBuilder.R_IN + 0.5 - 0.7 * e);
        }
        if (u > 0.88) {
            double e = smooth((u - 0.88) / 0.12);
            return wallPos(f.a2, f.h2, TowerBuilder.R_IN - 0.2 + 0.7 * e);
        }
        double w = smooth((u - 0.12) / 0.76);
        Vec3 pos = a.lerp(b, w);
        double inward = Math.sin(w * Math.PI) * 1.8;
        Vec3 toC = new Vec3(center.x - pos.x, 0, center.z - pos.z);
        toC = toC.lengthSqr() < 1.0E-4 ? Vec3.ZERO : toC.normalize();
        return pos.add(toC.scale(inward)).add(0, Math.sin(w * Math.PI * 2) * 0.35, 0);
    }

    private static double smooth(double x) {
        x = Math.max(0, Math.min(1, x));
        return x * x * (3 - 2 * x);
    }

    private static void dust(Minecraft mc, Vec3 pos, int color, float size) {
        Vector3f c = PALETTE[color % PALETTE.length];
        mc.level.addParticle(new DustParticleOptions(c, size), pos.x, pos.y, pos.z, 0, 0, 0);
    }

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (!near(mc) || mc.isPaused()) {
            return;
        }
        double time = mc.level.getGameTime();
        // chispas de colores alrededor de algunos libros flotantes
        for (int i = 0; i < AMBIENT; i++) {
            if ((mc.level.getGameTime() + i) % 2 == 0) {
                dust(mc, ambientPos(i, time).add(RND.nextGaussian() * 0.15, RND.nextGaussian() * 0.15, RND.nextGaussian() * 0.15), i, 1.2f);
            }
        }
        // vuelos de estante a estante
        if (FLIGHTS.size() < 4 && RND.nextInt(22) == 0) {
            Flight f = new Flight();
            f.a1 = RND.nextDouble() * Math.PI * 2;
            f.h1 = 4 + RND.nextDouble() * (TowerBuilder.WALL_H - 10);
            double da = (RND.nextDouble() - 0.5) * 2.6;
            f.a2 = f.a1 + da;
            double dh = (RND.nextDouble() - 0.5) * 30;
            f.h2 = Math.max(3, Math.min(TowerBuilder.WALL_H - 5, f.h1 + dh));
            f.dur = 60 + RND.nextInt(50);
            f.color = RND.nextInt(PALETTE.length);
            FLIGHTS.add(f);
        }
        for (Iterator<Flight> it = FLIGHTS.iterator(); it.hasNext(); ) {
            Flight f = it.next();
            f.age++;
            Vec3 pos = flightPos(f, f.age);
            dust(mc, pos, f.color, 1.1f);
            dust(mc, flightPos(f, Math.max(0, f.age - 3)), f.color, 0.7f);
            if (f.age >= f.dur) {
                it.remove();
            }
        }
    }

    public static void render(PoseStack ps, MultiBufferSource.BufferSource buffers, Vec3 cam, float partial) {
        Minecraft mc = Minecraft.getInstance();
        if (!near(mc)) {
            return;
        }
        double time = mc.level.getGameTime() + partial;
        for (int i = 0; i < AMBIENT; i++) {
            Vec3 p = ambientPos(i, time);
            draw(ps, buffers, mc, cam, p, SCL[i], time * 3.0 + i * 40.0, 14.0 * Math.sin(time * 0.04 + i), i);
        }
        for (Flight f : FLIGHTS) {
            double t = f.age + partial;
            Vec3 p = flightPos(f, t);
            Vec3 q = flightPos(f, t + 1);
            double yaw = Math.toDegrees(Math.atan2(q.x - p.x, q.z - p.z));
            draw(ps, buffers, mc, cam, p, 1.1, yaw + t * 6.0, 12.0, 100 + f.color);
        }
        buffers.endBatch();
        // halos de colores detrás de cada libro (como en la biblioteca del anime)
        var rt = FxRenderTypes.additive(SpellFx.fxTexture("sf_glow"));
        VertexConsumer vc = FxRenderTypes.SOURCE.getBuffer(rt);
        for (int i = 0; i < AMBIENT; i++) {
            glow(ps, vc, cam, mc, ambientPos(i, time), PALETTE[i % PALETTE.length], (float) (SCL[i] * 2.6), 0.28f + 0.2f * (float) Math.sin(time * 0.1 + i));
        }
        for (Flight f : FLIGHTS) {
            glow(ps, vc, cam, mc, flightPos(f, f.age + partial), PALETTE[f.color % PALETTE.length], 2.8f, 0.4f);
        }
        FxRenderTypes.SOURCE.endBatch(rt);
    }

    private static void glow(PoseStack ps, VertexConsumer vc, Vec3 cam, Minecraft mc, Vec3 p, Vector3f c, float size, float a) {
        Vector3f rel = new Vector3f((float) (p.x - cam.x), (float) (p.y - cam.y), (float) (p.z - cam.z));
        SunflowerFx.billboard(vc, ps.last().pose(), rel, new Vector3f(), size * 0.5f, 0,
                (int) (c.x * 255), (int) (c.y * 255), (int) (c.z * 255), (int) (a * 255));
    }

    private static void draw(PoseStack ps, MultiBufferSource buffers, Minecraft mc, Vec3 cam, Vec3 p,
                             double scale, double yaw, double roll, int seed) {
        ps.pushPose();
        ps.translate(p.x - cam.x, p.y - cam.y, p.z - cam.z);
        ps.mulPose(Axis.YP.rotationDegrees((float) yaw));
        ps.mulPose(Axis.ZP.rotationDegrees((float) roll));
        ps.scale((float) scale, (float) scale, (float) scale);
        mc.getItemRenderer().renderStatic(BOOK, ItemDisplayContext.FIXED,
                LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, ps, buffers, mc.level, seed);
        ps.popPose();
    }

    private TowerBooks() {
    }
}
