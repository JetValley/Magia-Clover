package com.jetvalley.magiaclover.client.render;

import com.jetvalley.magiaclover.MagiaClover;
import com.jetvalley.magiaclover.network.GambitFxPacket;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLivingEvent;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** Efectos visuales de la Baraja del Bufón: dados, cartas, tragamonedas, tablero de apuestas, fichas, carpa y la forma Comodín. */
public final class GambitFx {
    private static final ResourceLocation DICE = tex("gb_dice");
    private static final ResourceLocation CARDS = tex("gb_cards");
    private static final ResourceLocation CHIP = tex("gb_chip");
    private static final ResourceLocation CHIP_SIDE = tex("gb_chip_side");
    private static final ResourceLocation BOARD = tex("gb_board");
    private static final ResourceLocation WHEEL = tex("gb_wheel");
    private static final ResourceLocation SLOT = tex("gb_slot");
    private static final ResourceLocation TENT = tex("gb_tent");
    private static final ResourceLocation GLOVE = tex("gb_glove");
    private static final ResourceLocation GLOW = tex("king_glow");
    private static final ResourceLocation SOLID = tex("king_solid");
    private static final Random RNG = new Random();

    private static ResourceLocation tex(String n) {
        return new ResourceLocation(MagiaClover.MODID, "textures/fx/" + n + ".png");
    }

    private static final class Fx {
        int kind;
        Vec3 pos;
        Vec3 dir;
        float a;
        float b;
        int life;
        int age;
        int extra;
        // dados lanzados
        Vec3 vel = Vec3.ZERO;
        Vec3 prev;
        int bounces;
        float spinX;
        float spinY;
        float rotX;
        float rotY;
        // piso: altura de la cara superior de cada columna de bloques (NaN = sin piso)
        float[] grid;
        int gx0;
        int gz0;
        int gw;
    }

    private static final List<Fx> LIST = new ArrayList<>();
    /** Jugadores con la forma Comodín: id de entidad a ticks restantes. */
    private static final Map<Integer, Integer> FORM = new HashMap<>();

    public static void clear() {
        LIST.clear();
        FORM.clear();
    }

    private static ClientLevel level() {
        return Minecraft.getInstance().level;
    }

    // ------------------------------------------------------------------ alta
    public static void spawn(GambitFxPacket p) {
        ClientLevel lv = level();
        if (lv == null) {
            return;
        }
        Fx f = new Fx();
        f.kind = p.kind;
        f.pos = new Vec3(p.x, p.y, p.z);
        f.dir = new Vec3(p.dx, p.dy, p.dz);
        f.a = p.a;
        f.b = p.b;
        f.life = Math.max(1, p.life);
        f.extra = p.extra;
        switch (f.kind) {
            case GambitFxPacket.DIE -> {
                for (int i = LIST.size() - 1; i >= 0; i--) {
                    if (LIST.get(i).kind == GambitFxPacket.DIE && LIST.get(i).extra == f.extra) {
                        LIST.remove(i);
                    }
                }
            }
            case GambitFxPacket.DICE -> {
                f.vel = f.dir;
                f.spinX = (RNG.nextFloat() - 0.5f) * 40f;
                f.spinY = (RNG.nextFloat() - 0.5f) * 40f;
            }
            case GambitFxPacket.POOF -> {
                confetti(lv, f.pos, f.a, f.extra == 1 ? 60 : 36);
                return;
            }
            case GambitFxPacket.FORM -> {
                FORM.put(f.extra, f.life);
                return;
            }
            case GambitFxPacket.BOARD, GambitFxPacket.ULT -> sampleGrid(lv, f);
            default -> {
            }
        }
        LIST.add(f);
    }

    /**
     * Mide la cara superior de cada columna de bloques dentro del radio. La alfombra se dibuja como un cuadro por columna,
     * pegado al bloque real: se adapta a hielo, escalones y colinas sin estirarse ni cruzar el terreno.
     */
    private static void sampleGrid(ClientLevel lv, Fx f) {
        int R = (int) Math.ceil(f.a) + 1;
        f.gw = 2 * R + 3;
        f.gx0 = Mth.floor(f.pos.x) - R - 1;
        f.gz0 = Mth.floor(f.pos.z) - R - 1;
        f.grid = new float[f.gw * f.gw];
        int min = lv.getMinBuildHeight();
        for (int i = 0; i < f.gw; i++) {
            for (int j = 0; j < f.gw; j++) {
                int bx = f.gx0 + i;
                int bz = f.gz0 + j;
                double dx = bx + 0.5 - f.pos.x;
                double dz = bz + 0.5 - f.pos.z;
                float h = Float.NaN;
                if (dx * dx + dz * dz <= (f.a + 0.8) * (f.a + 0.8)) {
                    int y0 = Mth.floor(f.pos.y) + 6;
                    int y1 = Math.max(min + 1, Mth.floor(f.pos.y) - 30);
                    BlockPos.MutableBlockPos mp = new BlockPos.MutableBlockPos(bx, y0, bz);
                    for (int y = y0; y >= y1; y--) {
                        mp.setY(y);
                        BlockState st = lv.getBlockState(mp);
                        if (st.isAir() || st.getBlock() instanceof net.minecraft.world.level.block.LeavesBlock
                                || st.getBlock() instanceof net.minecraft.world.level.block.BushBlock) {
                            continue;
                        }
                        if (!st.getFluidState().isEmpty()) {
                            h = y + st.getFluidState().getHeight(lv, mp) - 0.06f;
                            break;
                        }
                        var coll = st.getCollisionShape(lv, mp);
                        var out = st.getShape(lv, mp);
                        double top = coll.isEmpty() ? 0 : coll.max(net.minecraft.core.Direction.Axis.Y);
                        if (!out.isEmpty()) {
                            double o = out.max(net.minecraft.core.Direction.Axis.Y);
                            if (coll.isEmpty() ? o <= 0.26 : true) {
                                top = Math.max(top, o);
                            }
                        }
                        if (top <= 0) {
                            continue;
                        }
                        h = y + (float) Math.min(1.0, top);
                        break;
                    }
                    if (!Float.isNaN(h) && (h - f.pos.y > 18 || h - f.pos.y < -40)) {
                        h = Float.NaN;
                    }
                }
                f.grid[i * f.gw + j] = h;
            }
        }
    }

    private static float gridY(Fx f, double x, double z) {
        int i = Mth.floor(x) - f.gx0;
        int j = Mth.floor(z) - f.gz0;
        if (f.grid == null || i < 0 || j < 0 || i >= f.gw || j >= f.gw) {
            return (float) f.pos.y;
        }
        float h = f.grid[i * f.gw + j];
        return Float.isNaN(h) ? (float) f.pos.y : h;
    }

    private static void confetti(ClientLevel lv, Vec3 c, float size, int n) {
        float[][] cols = {{1f, 0.2f, 0.3f}, {1f, 0.85f, 0.2f}, {0.3f, 0.7f, 1f}, {1f, 1f, 1f}, {0.4f, 1f, 0.5f}};
        for (int i = 0; i < n; i++) {
            float[] col = cols[RNG.nextInt(cols.length)];
            double sp = 0.12 + RNG.nextDouble() * 0.22;
            Vec3 d = new Vec3(RNG.nextGaussian(), RNG.nextDouble() * 1.2, RNG.nextGaussian()).normalize().scale(sp * Math.max(0.6, size));
            lv.addParticle(new DustParticleOptions(new Vector3f(col[0], col[1], col[2]), 0.55f + RNG.nextFloat() * 0.4f),
                    c.x, c.y, c.z, d.x, d.y, d.z);
        }
    }

    // ------------------------------------------------------------------ tick
    public static void tick() {
        ClientLevel lv = level();
        if (lv == null) {
            LIST.clear();
            FORM.clear();
            return;
        }
        for (var it = FORM.entrySet().iterator(); it.hasNext(); ) {
            var e = it.next();
            e.setValue(e.getValue() - 1);
            if (e.getValue() <= 0) {
                it.remove();
            }
        }
        for (int i = LIST.size() - 1; i >= 0; i--) {
            Fx f = LIST.get(i);
            f.age++;
            switch (f.kind) {
                case GambitFxPacket.DICE -> tickDice(lv, f);
                case GambitFxPacket.JACKPOT -> {
                    Entity e = lv.getEntity(f.extra);
                    if (e != null && f.age % 2 == 0) {
                        for (int k = 0; k < 3; k++) {
                            double a = RNG.nextDouble() * Math.PI * 2;
                            lv.addParticle(new DustParticleOptions(new Vector3f(1f, 0.82f, 0.2f), 0.75f),
                                    e.getX() + Math.cos(a) * 0.9, e.getY() + 0.2 + RNG.nextDouble() * 1.8, e.getZ() + Math.sin(a) * 0.9,
                                    0, 0.15, 0);
                        }
                    }
                }
                case GambitFxPacket.SLOT -> {
                    if (f.age == 14 || f.age == 20 || f.age == 26) {
                        lv.playLocalSound(f.pos.x, f.pos.y, f.pos.z, net.minecraft.sounds.SoundEvents.NOTE_BLOCK_BIT.get(),
                                net.minecraft.sounds.SoundSource.PLAYERS, 1.0f, 1.0f + (f.age - 14) / 12f, false);
                    }
                }
                case GambitFxPacket.COINS -> {
                    for (int k = 0; k < 6; k++) {
                        double a = RNG.nextDouble() * Math.PI * 2;
                        double r = Math.sqrt(RNG.nextDouble()) * f.a;
                        lv.addParticle(new DustParticleOptions(new Vector3f(1f, 0.8f, 0.15f), 1.5f),
                                f.pos.x + Math.cos(a) * r, f.pos.y + 14 + RNG.nextDouble() * 6, f.pos.z + Math.sin(a) * r,
                                0, -0.55, 0);
                    }
                }
                case GambitFxPacket.DROP_DIE -> {
                    if (f.age == 20) {
                        confetti(lv, f.pos.add(0, 0.5, 0), 1.8f, 40);
                        lv.playLocalSound(f.pos.x, f.pos.y, f.pos.z, net.minecraft.sounds.SoundEvents.ANVIL_LAND,
                                net.minecraft.sounds.SoundSource.PLAYERS, 3.0f, 0.6f, false);
                    }
                }
                case GambitFxPacket.ULT -> {
                    if (f.age % 6 == 0) {
                        for (int k = 0; k < 14; k++) {
                            double a = RNG.nextDouble() * Math.PI * 2;
                            double r = Math.sqrt(RNG.nextDouble()) * f.a * 0.95;
                            lv.addParticle(new DustParticleOptions(new Vector3f(RNG.nextBoolean() ? 1f : 0.95f, RNG.nextFloat(), 0.3f + RNG.nextFloat() * 0.5f), 1.4f),
                                    f.pos.x + Math.cos(a) * r, f.pos.y + 20 + RNG.nextDouble() * 25, f.pos.z + Math.sin(a) * r, 0, -0.18, 0);
                        }
                    }
                }
                case GambitFxPacket.BOARD -> {
                    for (int r = 0; r < 3; r++) {
                        float u = (f.age - (START + r * PERIOD)) / (float) SPIN;
                        if (u > 0 && u < 0.8f && f.age % 2 == 0) {
                            lv.playLocalSound(f.pos.x, f.pos.y, f.pos.z, net.minecraft.sounds.SoundEvents.NOTE_BLOCK_HAT.get(),
                                    net.minecraft.sounds.SoundSource.PLAYERS, 0.35f, 1.5f + 0.7f * u, false);
                        }
                    }
                }
                case GambitFxPacket.BEAM -> {
                    if (f.age <= 2) {
                        confetti(lv, f.pos, 0.8f, 10);
                    }
                }
                default -> {
                }
            }
            if (f.age >= f.life) {
                LIST.remove(i);
            }
        }
    }

    private static void tickDice(ClientLevel lv, Fx f) {
        f.prev = f.pos;
        f.rotX += f.spinX;
        f.rotY += f.spinY;
        float half = Math.max(0.12f, f.a * 0.5f);
        Vec3[] st = com.jetvalley.magiaclover.magic.gambit.Gambit.stepDie(lv, f.pos, f.vel, half);
        f.pos = st[0];
        f.vel = st[1];
        if (st[2].x > 0) {
            f.bounces++;
            f.spinX = (RNG.nextFloat() - 0.5f) * 50f;
            f.spinY = (RNG.nextFloat() - 0.5f) * 50f;
            if (f.bounces < 5) {
                lv.addParticle(ParticleTypes.CRIT, f.pos.x, f.pos.y - half, f.pos.z, 0, 0.1, 0);
                lv.playLocalSound(f.pos.x, f.pos.y, f.pos.z, net.minecraft.sounds.SoundEvents.NOTE_BLOCK_HAT.get(),
                        net.minecraft.sounds.SoundSource.PLAYERS, 0.6f, 1.2f + f.bounces * 0.12f, false);
            }
        }
        if (f.age % 2 == 0) {
            lv.addParticle(new DustParticleOptions(new Vector3f(1f, 0.85f, 0.3f), 0.8f), f.pos.x, f.pos.y, f.pos.z, 0, 0, 0);
        }
        if (f.age == f.life - 1) {
            confetti(lv, f.pos, f.a > 0.6f ? 1.5f : 0.7f, f.a > 0.6f ? 30 : 12);
        }
    }

    // ------------------------------------------------------------------ render
    public static void render(PoseStack ps, MultiBufferSource.BufferSource buffers, Vec3 cam, float partial) {
        if (LIST.isEmpty()) {
            return;
        }
        ps.pushPose();
        Matrix4f m = ps.last().pose();
        ClientLevel lv = level();
        for (Fx f : new ArrayList<>(LIST)) {
            float t = f.age + partial;
            switch (f.kind) {
                case GambitFxPacket.DIE -> dieOnHand(buffers, m, cam, f, t, partial, lv);
                case GambitFxPacket.JACKPOT -> jackpot(buffers, m, cam, f, t, lv, partial);
                case GambitFxPacket.DICE -> {
                    Vec3 p = f.prev == null ? f.pos : f.prev.lerp(f.pos, partial);
                    float sz = Math.max(0.2f, f.a);
                    int face = (f.extra & 0xFF);
                    boolean gold = (f.extra & 0x100) != 0;
                    Quaternionf q = new Quaternionf().rotationYXZ((float) Math.toRadians(f.rotY + f.spinY * partial), (float) Math.toRadians(f.rotX + f.spinX * partial), 0f);
                    float fade = Mth.clamp((f.life - t) / 4f, 0f, 1f);
                    cube(buffers, m, cam, p, sz, q, face, gold ? 255 : 255, gold ? 215 : 255, gold ? 90 : 255, (int) (255 * fade));
                    billboard(buffers.getBuffer(FxRenderTypes.additive(GLOW)), m, cam, p, sz * 2.3f, 255, 215, 90, (int) (75 * fade));
                }
                case GambitFxPacket.SLOT -> slot(buffers, m, cam, f, t);
                case GambitFxPacket.BEAM -> beam(buffers, m, cam, f, t);
                case GambitFxPacket.BOARD -> wheel(buffers, m, cam, f, t);
                case GambitFxPacket.ULT -> floor(buffers, m, cam, f, t);
                case GambitFxPacket.CHIPS -> chips(buffers, m, cam, f, t, lv, partial);
                case GambitFxPacket.HOUSE_DIE -> houseDie(buffers, m, cam, f, t);
                case GambitFxPacket.DROP_DIE -> dropDie(buffers, m, cam, f, t);
                case GambitFxPacket.GLOVES -> gloves(buffers, m, cam, f, t);
                case GambitFxPacket.CARD -> flyingCard(buffers, m, cam, f, t);
                default -> {
                }
            }
        }
        ps.popPose();
    }

    private static void v(VertexConsumer vc, Matrix4f m, Vec3 p, Vec3 cam, float u, float w, int r, int g, int b, int a) {
        vc.vertex(m, (float) (p.x - cam.x), (float) (p.y - cam.y), (float) (p.z - cam.z)).color(r, g, b, a).uv(u, w).endVertex();
    }

    private static void quad(VertexConsumer vc, Matrix4f m, Vec3 cam, Vec3 p0, Vec3 p1, Vec3 p2, Vec3 p3,
                             float u0, float v0, float u1, float v1, int r, int g, int b, int a) {
        v(vc, m, p0, cam, u0, v1, r, g, b, a);
        v(vc, m, p1, cam, u1, v1, r, g, b, a);
        v(vc, m, p2, cam, u1, v0, r, g, b, a);
        v(vc, m, p3, cam, u0, v0, r, g, b, a);
    }

    private static Vec3 tv(Quaternionf q, double x, double y, double z) {
        Vector3f w = q.transform(new Vector3f((float) x, (float) y, (float) z));
        return new Vec3(w.x, w.y, w.z);
    }

    private static final float[][] CUBE_N = {{0, 1, 0}, {0, -1, 0}, {0, 0, -1}, {0, 0, 1}, {1, 0, 0}, {-1, 0, 0}};
    private static final float[] SHADE = {1.0f, 0.62f, 0.82f, 0.9f, 0.76f, 0.7f};

    /** Dado con la cara indicada hacia arriba (las demás caras llevan el resto de números). */
    private static void cube(MultiBufferSource.BufferSource buffers, Matrix4f m, Vec3 cam, Vec3 c, float size, Quaternionf q,
                             int topValue, int cr, int cg, int cb, int alpha) {
        if (alpha <= 2) {
            return;
        }
        VertexConsumer vc = buffers.getBuffer(FxRenderTypes.solid(DICE));
        int[] vals = new int[6];
        vals[0] = topValue;
        int n = 1;
        for (int k = 1; k <= 6 && n < 6; k++) {
            if (k != topValue) {
                vals[n++] = k;
            }
        }
        float h = size * 0.5f;
        for (int fIdx = 0; fIdx < 6; fIdx++) {
            float[] nrm = CUBE_N[fIdx];
            // base ortogonal de la cara
            Vec3 nn = new Vec3(nrm[0], nrm[1], nrm[2]);
            Vec3 up = Math.abs(nn.y) > 0.5 ? new Vec3(0, 0, 1) : new Vec3(0, 1, 0);
            Vec3 right = nn.cross(up).normalize();
            Vec3 upv = right.cross(nn).normalize();
            Vec3 c0 = c.add(tv(q, nn.x * h, nn.y * h, nn.z * h));
            Vec3 r = tv(q, right.x * h, right.y * h, right.z * h);
            Vec3 u = tv(q, upv.x * h, upv.y * h, upv.z * h);
            int val = vals[fIdx];
            float u0 = ((val - 1) % 3) / 3f + 0.004f;
            float u1 = u0 + 1f / 3f - 0.008f;
            float v0 = ((val - 1) / 3) / 2f + 0.004f;
            float v1 = v0 + 0.5f - 0.008f;
            float s = SHADE[fIdx];
            quad(vc, m, cam, c0.subtract(r).subtract(u), c0.add(r).subtract(u), c0.add(r).add(u), c0.subtract(r).add(u),
                    u0, v0, u1, v1, (int) (cr * s), (int) (cg * s), (int) (cb * s), alpha);
        }
    }

    // ---- dado sobre la mano del lanzador
    private static void dieOnHand(MultiBufferSource.BufferSource buffers, Matrix4f m, Vec3 cam, Fx f, float t, float partial, ClientLevel lv) {
        Entity e = lv == null ? null : lv.getEntity(f.extra);
        if (!(e instanceof LivingEntity le)) {
            return;
        }
        Vec3 pos = le.getPosition(partial);
        float yaw = le.getViewYRot(partial);
        Vec3 fw = Vec3.directionFromRotation(0, yaw);
        Vec3 right = new Vec3(-fw.z, 0, fw.x);
        float bob = Mth.sin(t * 0.3f) * 0.03f;
        Vec3 c = pos.add(0, le.getBbHeight() * 0.62, 0).add(right.scale(0.55)).add(fw.scale(0.35)).add(0, 0.28 + bob + 0.12 * Math.min(1f, t / 8f), 0);
        boolean firstPerson = le == Minecraft.getInstance().player && Minecraft.getInstance().options.getCameraType().isFirstPerson();
        if (firstPerson) {
            Vec3 look = le.getViewVector(partial);
            Vec3 rt = new Vec3(-look.z, 0, look.x).normalize();
            c = le.getEyePosition(partial).add(look.scale(1.35)).add(rt.scale(0.62)).add(0, -0.16 + bob + 0.06 * Math.min(1f, t / 8f), 0);
        }
        float spin = Mth.clamp(1f - t / 16f, 0f, 1f);
        float shrink = Mth.clamp((f.life - t) / 6f, 0f, 1f);
        Quaternionf q = new Quaternionf().rotationYXZ(t * 0.5f * spin + 0.4f, t * 0.38f * spin + 0.5f * (1 - spin), t * 0.2f * spin);
        float size = (firstPerson ? 0.2f : 0.36f) * (0.5f + 0.5f * Math.min(1f, t / 5f)) * shrink;
        boolean jp = f.a >= 6;
        cube(buffers, m, cam, c, size, q, (int) f.a, 255, jp ? 220 : 255, jp ? 90 : 255, 255);
        if (jp) {
            VertexConsumer vc = buffers.getBuffer(FxRenderTypes.additive(GLOW));
            billboard(vc, m, cam, c, (firstPerson ? 0.5f : 0.9f) * shrink * (1 + 0.15f * Mth.sin(t)), 255, 200, 60, 150);
        }
    }

    private static void billboard(VertexConsumer vc, Matrix4f m, Vec3 cam, Vec3 c, float size, int r, int g, int b, int a) {
        Vec3 look = c.subtract(cam).normalize();
        Vec3 right = look.cross(new Vec3(0, 1, 0));
        if (right.lengthSqr() < 1.0E-4) {
            right = new Vec3(1, 0, 0);
        }
        right = right.normalize().scale(size);
        Vec3 up = right.cross(look).normalize().scale(size);
        quad(vc, m, cam, c.subtract(right).subtract(up), c.add(right).subtract(up), c.add(right).add(up), c.subtract(right).add(up), 0f, 0f, 1f, 1f, r, g, b, a);
    }

    // ---- Jackpot: tres dados dorados orbitando
    private static void jackpot(MultiBufferSource.BufferSource buffers, Matrix4f m, Vec3 cam, Fx f, float t, ClientLevel lv, float partial) {
        Entity e = lv == null ? null : lv.getEntity(f.extra);
        if (e == null) {
            return;
        }
        Vec3 pos = e.getPosition(partial);
        float fade = Mth.clamp((f.life - t) / 10f, 0f, 1f);
        float rise = Math.min(1f, t / 10f);
        for (int k = 0; k < 3; k++) {
            double a = t * 0.18 + k * Math.PI * 2 / 3;
            double rr = e == Minecraft.getInstance().player && Minecraft.getInstance().options.getCameraType().isFirstPerson() ? 2.3 : 1.35;
            Vec3 c = pos.add(Math.cos(a) * rr, 1.0 + 0.9 * rise + Math.sin(t * 0.2 + k) * 0.12, Math.sin(a) * rr);
            Quaternionf q = new Quaternionf().rotationYXZ(t * 0.3f + k, t * 0.22f, t * 0.17f);
            cube(buffers, m, cam, c, 0.42f, q, 6, 255, 215, 80, (int) (255 * fade));
        }
        VertexConsumer vc = buffers.getBuffer(FxRenderTypes.additive(GLOW));
        for (int k = 0; k < 2; k++) {
            float rr = 1.2f + t * 0.25f + k * 1.2f;
            int al = (int) (110 * fade * (1f - Math.min(1f, t / 30f)));
            if (al > 2) {
                ring(vc, m, cam, pos.add(0, 0.08 + k * 0.05, 0), rr, 0.5f, 255, 210, 70, al);
            }
        }
    }

    private static void ring(VertexConsumer vc, Matrix4f m, Vec3 cam, Vec3 c, float r, float w, int cr, int cg, int cb, int a) {
        int n = Mth.clamp((int) (r * 1.6f), 36, 128);
        for (int i = 0; i < n; i++) {
            double a0 = Math.PI * 2 * i / n;
            double a1 = Math.PI * 2 * (i + 1) / n;
            quad(vc, m, cam, c.add(Math.cos(a0) * r, 0, Math.sin(a0) * r), c.add(Math.cos(a1) * r, 0, Math.sin(a1) * r),
                    c.add(Math.cos(a1) * (r + w), 0, Math.sin(a1) * (r + w)), c.add(Math.cos(a0) * (r + w), 0, Math.sin(a0) * (r + w)),
                    0.5f, 0.5f, 0.5f, 0.5f, cr, cg, cb, a);
        }
    }

    // ---- carta lanzada (Truco de Carta)
    private static void flyingCard(MultiBufferSource.BufferSource buffers, Matrix4f m, Vec3 cam, Fx f, float t) {
        Vec3 p = f.pos.add(f.dir.scale(t));
        float spin = t * 0.9f;
        VertexConsumer vc = buffers.getBuffer(FxRenderTypes.solid(CARDS));
        Vec3 d = f.dir.normalize();
        Vec3 side = d.cross(new Vec3(0, 1, 0)).normalize();
        Vec3 up = side.cross(d).normalize();
        Vec3 w = side.scale(Math.cos(spin) * 0.32).add(up.scale(Math.sin(spin) * 0.32));
        Vec3 hh = d.scale(0.45);
        int suit = f.extra & 3;
        float u0 = suit / 5f, u1 = u0 + 0.2f;
        quad(vc, m, cam, p.subtract(w).subtract(hh), p.add(w).subtract(hh), p.add(w).add(hh), p.subtract(w).add(hh), u0, 0f, u1, 0.5f, 255, 255, 255, 255);
        VertexConsumer tr = buffers.getBuffer(FxRenderTypes.additive(GLOW));
        for (int k = 1; k < 7; k++) {
            billboard(tr, m, cam, p.subtract(f.dir.scale(k * 0.55)), 0.35f * (1f - k / 8f), 255, 120 + k * 12, 160, 120 - k * 14);
        }
    }

    // ---- tragamonedas
    private static void slot(MultiBufferSource.BufferSource buffers, Matrix4f m, Vec3 cam, Fx f, float t) {
        Vec3 fw = new Vec3(f.dir.x, 0, f.dir.z).normalize();
        Vec3 right = new Vec3(-fw.z, 0, fw.x);
        float pop = Mth.clamp(t / 6f, 0f, 1f);
        float fade = Mth.clamp((f.life - t) / 6f, 0f, 1f);
        Vec3 c = f.pos;
        VertexConsumer solid = buffers.getBuffer(FxRenderTypes.solid(SOLID));
        float W = 2.0f * pop, H = 1.35f * pop;
        int al = (int) (255 * fade);
        // cuerpo rojo y marco dorado
        Vec3 r = right.scale(W / 2);
        Vec3 u = new Vec3(0, H / 2, 0);
        Vec3 back = fw.scale(0.06);
        quad(solid, m, cam, c.subtract(r).subtract(u).add(back), c.add(r).subtract(u).add(back), c.add(r).add(u).add(back), c.subtract(r).add(u).add(back), 0.2f, 0.2f, 0.8f, 0.8f, 200, 28, 52, al);
        Vec3 r2 = right.scale(W / 2 + 0.12f);
        Vec3 u2 = new Vec3(0, H / 2 + 0.12f, 0);
        quad(solid, m, cam, c.subtract(r2).subtract(u2).add(back.scale(2)), c.add(r2).subtract(u2).add(back.scale(2)), c.add(r2).add(u2).add(back.scale(2)), c.subtract(r2).add(u2).add(back.scale(2)), 0.2f, 0.2f, 0.8f, 0.8f, 255, 214, 80, al);
        quad(solid, m, cam, c.subtract(r).subtract(u).add(back), c.add(r).subtract(u).add(back), c.add(r).add(u).add(back), c.subtract(r).add(u).add(back), 0.2f, 0.2f, 0.8f, 0.8f, 200, 28, 52, al);
        // tres rodillos
        VertexConsumer rv = buffers.getBuffer(FxRenderTypes.solid(SLOT));
        int[] sym = {f.extra & 7, (f.extra >> 3) & 7, (f.extra >> 6) & 7};
        int[] stop = {14, 20, 26};
        for (int k = 0; k < 3; k++) {
            Vec3 rc = c.add(right.scale((k - 1) * 0.64f * pop)).add(0, 0.14f * pop, 0).subtract(fw.scale(0.03));
            Vec3 rr = right.scale(0.28f * pop);
            Vec3 ru = new Vec3(0, 0.34f * pop, 0);
            float vOff;
            if (t < stop[k]) {
                vOff = ((t * 0.9f + k * 2f) % 6f) / 6f;
            } else {
                vOff = (sym[k] + 0.5f) / 6f;
            }
            float v0 = vOff - 1f / 12f;
            quad(rv, m, cam, rc.subtract(rr).subtract(ru), rc.add(rr).subtract(ru), rc.add(rr).add(ru), rc.subtract(rr).add(ru), 0f, v0 + 1f / 6f, 1f, v0, 255, 255, 255, al);
        }
        // marquesina de bombillas
        VertexConsumer bulbs = buffers.getBuffer(FxRenderTypes.additive(GLOW));
        for (int i = 0; i < 9; i++) {
            boolean on = ((int) (t * 0.6f) + i) % 2 == 0;
            float x = (i - 4) * (W / 9f) * 1.0f;
            int a = (int) ((on ? 230 : 70) * fade);
            billboard(bulbs, m, cam, c.add(right.scale(x)).add(0, H / 2 + 0.17f, 0).subtract(fw.scale(0.1)), 0.12f * pop, 255, 230, 120, a);
            billboard(bulbs, m, cam, c.add(right.scale(x)).add(0, -H / 2 - 0.17f, 0).subtract(fw.scale(0.1)), 0.12f * pop, 255, 90, 110, (int) ((on ? 70 : 230) * fade));
        }
        // palanca
        Vec3 lever = c.add(right.scale(W / 2 + 0.25f)).add(0, 0.1f, 0);
        quad(solid, m, cam, lever.add(0, -0.4 * pop, -0.03), lever.add(0, -0.4 * pop, 0.03), lever.add(0, 0.35 * pop, 0.03), lever.add(0, 0.35 * pop, -0.03), 0.3f, 0.3f, 0.7f, 0.7f, 190, 190, 200, al);
        VertexConsumer g = buffers.getBuffer(FxRenderTypes.additive(GLOW));
        billboard(g, m, cam, lever.add(0, 0.42 * pop, 0), 0.22f * pop, 255, 60, 80, (int) (200 * fade));
        if (t > 26) {
            boolean all = sym[0] == sym[1] && sym[1] == sym[2];
            boolean two = sym[0] == sym[1] || sym[1] == sym[2] || sym[0] == sym[2];
            if (all || two) {
                float pulse = 0.6f + 0.4f * Mth.sin(t * 1.4f);
                billboard(g, m, cam, c, (all ? 2.6f : 1.8f) * pulse, 255, 215, 90, (int) (110 * fade));
            }
        }
    }

    // ---- haz / tubo
    private static void beam(MultiBufferSource.BufferSource buffers, Matrix4f m, Vec3 cam, Fx f, float t) {
        Vec3 a = f.pos;
        Vec3 b = f.pos.add(f.dir);
        float grow = Mth.clamp(t / 3f, 0f, 1f);
        float fade = Mth.clamp((f.life - t) / 5f, 0f, 1f);
        float r = f.a * grow * (0.9f + 0.1f * Mth.sin(t * 2.4f));
        int tier = (int) f.b;
        int[][] cols = tier >= 3 ? new int[][]{{255, 190, 40, 60}, {255, 230, 110, 90}, {255, 255, 235, 150}}
                : tier == 2 ? new int[][]{{230, 50, 70, 60}, {255, 140, 120, 90}, {255, 240, 230, 140}}
                : new int[][]{{200, 40, 70, 50}, {255, 130, 150, 80}, {255, 235, 235, 120}};
        VertexConsumer vc = buffers.getBuffer(FxRenderTypes.additive(GLOW));
        float[] mul = {1.0f, 0.62f, 0.3f};
        for (int L = 0; L < 3; L++) {
            tube(vc, m, cam, a, b, r * mul[L], cols[L][0], cols[L][1], cols[L][2], (int) (cols[L][3] * fade));
        }
        billboard(vc, m, cam, a, r * 2.4f, 255, 230, 160, (int) (160 * fade));
        billboard(vc, m, cam, b, r * 2.0f, 255, 230, 160, (int) (110 * fade));
        // chispas de ficha y estrellas que recorren el haz (cantidad fija: no cuesta lag)
        int seed = (int) (t * 1.5f);
        double len = b.subtract(a).length();
        for (int i = 0; i < 14; i++) {
            double u = hash(i, seed);
            double ang = hash(i + 40, seed) * Math.PI * 2;
            double off = r * (0.4 + 0.9 * hash(i + 80, seed));
            Vec3 d = b.subtract(a).normalize();
            Vec3 ref = Math.abs(d.y) < 0.95 ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0);
            Vec3 s1 = d.cross(ref).normalize();
            Vec3 u1 = s1.cross(d).normalize();
            Vec3 pos = a.add(d.scale(len * u)).add(s1.scale(Math.cos(ang) * off)).add(u1.scale(Math.sin(ang) * off));
            billboard(vc, m, cam, pos, 0.16f + 0.3f * (float) hash(i + 120, seed) * Math.min(1f, r), tier >= 3 ? 255 : 255, tier >= 3 ? 220 : 150, tier >= 3 ? 90 : 170, (int) (200 * fade));
        }
    }

    private static double hash(int i, int seed) {
        double v = Math.sin(i * 12.9898 + seed * 78.233) * 43758.5453;
        return v - Math.floor(v);
    }

    private static void tube(VertexConsumer vc, Matrix4f m, Vec3 cam, Vec3 a, Vec3 b, float r, int cr, int cg, int cb, int al) {
        Vec3 d = b.subtract(a);
        double len = d.length();
        if (len < 0.01 || al <= 1) {
            return;
        }
        d = d.scale(1.0 / len);
        Vec3 ref = Math.abs(d.y) < 0.95 ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0);
        Vec3 s = d.cross(ref).normalize();
        Vec3 u = s.cross(d).normalize();
        int seg = 12;
        int stepsLen = Math.max(1, (int) (len / 6));
        for (int k = 0; k < stepsLen; k++) {
            Vec3 p0 = a.add(d.scale(len * k / stepsLen));
            Vec3 p1 = a.add(d.scale(len * (k + 1) / stepsLen));
            for (int i = 0; i < seg; i++) {
                double a0 = Math.PI * 2 * i / seg, a1 = Math.PI * 2 * (i + 1) / seg;
                Vec3 o0 = s.scale(Math.cos(a0) * r).add(u.scale(Math.sin(a0) * r));
                Vec3 o1 = s.scale(Math.cos(a1) * r).add(u.scale(Math.sin(a1) * r));
                quad(vc, m, cam, p0.add(o0), p0.add(o1), p1.add(o1), p1.add(o0), 0.5f, 0.5f, 0.5f, 0.5f, cr, cg, cb, al);
            }
        }
    }

    // ---- alfombra pegada al terreno (rueda de ruleta y piso de la ultimate)
    private static void decal(MultiBufferSource.BufferSource buffers, Matrix4f m, Vec3 cam, Fx f, ResourceLocation tex, float rot, int al, boolean rim) {
        if (f.grid == null || al <= 2) {
            return;
        }
        VertexConsumer vc = buffers.getBuffer(FxRenderTypes.translucent(tex));
        VertexConsumer gold = rim ? buffers.getBuffer(FxRenderTypes.additive(GLOW)) : null;
        float cs = Mth.cos(rot);
        float sn = Mth.sin(rot);
        float inv = 1f / (2f * f.a);
        double max2 = 105.0 * 105.0;
        float rimR = f.a - 1.8f;
        for (int i = 0; i < f.gw; i++) {
            for (int j = 0; j < f.gw; j++) {
                float h = f.grid[i * f.gw + j];
                if (Float.isNaN(h)) {
                    continue;
                }
                int bx = f.gx0 + i;
                int bz = f.gz0 + j;
                double cx = bx + 0.5 - cam.x;
                double cz = bz + 0.5 - cam.z;
                if (cx * cx + cz * cz > max2) {
                    continue;
                }
                // la separación crece con la distancia para que no haya parpadeo (z-fighting) a lo lejos
                double dist = Math.sqrt(cx * cx + cz * cz + (h - cam.y) * (h - cam.y));
                float y = (float) (h + 0.04 + dist * 0.0028 - cam.y);
                float x0 = (float) (bx - cam.x), x1 = x0 + 1f, z0 = (float) (bz - cam.z), z1 = z0 + 1f;
                for (int k = 0; k < 4; k++) {
                    int ox = (k == 1 || k == 2) ? 1 : 0;
                    int oz = (k >= 2) ? 1 : 0;
                    float dx = (float) (bx + ox - f.pos.x);
                    float dz = (float) (bz + oz - f.pos.z);
                    float u = 0.5f + (dx * cs + dz * sn) * inv;
                    float w = 0.5f + (-dx * sn + dz * cs) * inv;
                    vc.vertex(m, ox == 0 ? x0 : x1, y, oz == 0 ? z0 : z1).color(255, 255, 255, al).uv(u, w).endVertex();
                }
                if (gold != null) {
                    double dxc = bx + 0.5 - f.pos.x, dzc = bz + 0.5 - f.pos.z;
                    if (dxc * dxc + dzc * dzc >= rimR * rimR) {
                        float y2 = y + 0.02f;
                        int ga = (int) (al * 0.55f);
                        gold.vertex(m, x0, y2, z0).color(255, 205, 80, ga).uv(0.5f, 0.5f).endVertex();
                        gold.vertex(m, x1, y2, z0).color(255, 205, 80, ga).uv(0.5f, 0.5f).endVertex();
                        gold.vertex(m, x1, y2, z1).color(255, 205, 80, ga).uv(0.5f, 0.5f).endVertex();
                        gold.vertex(m, x0, y2, z1).color(255, 205, 80, ga).uv(0.5f, 0.5f).endVertex();
                    }
                }
            }
        }
    }

    private static final float WHEEL_SPEED = 0.045f;
    private static final int SPIN = 40;
    private static final int PERIOD = 46;
    private static final int START = 8;

    private static float wheelAngle(float t) {
        return WHEEL_SPEED * t;
    }

    /** Ruleta de casino: rueda giratoria sobre el terreno, canica que da vueltas, cae y rebota, y la casilla ganadora se enciende. */
    private static void wheel(MultiBufferSource.BufferSource buffers, Matrix4f m, Vec3 cam, Fx f, float t) {
        float in = Mth.clamp(t / 10f, 0f, 1f);
        float out = Mth.clamp((f.life - t) / 12f, 0f, 1f);
        float a = in * out;
        decal(buffers, m, cam, f, WHEEL, wheelAngle(t), (int) (250 * a), false);
        VertexConsumer glow = buffers.getBuffer(FxRenderTypes.additive(GLOW));
        VertexConsumer solid = buffers.getBuffer(FxRenderTypes.solid(SOLID));
        float th = wheelAngle(t);
        // torreta central dorada que gira con la rueda
        float cy = gridY(f, f.pos.x, f.pos.z);
        float br = f.a * 0.11f;
        float hh = f.a * 0.12f;
        int seg = 12;
        for (int i = 0; i < seg; i++) {
            double a0 = th + Math.PI * 2 * i / seg, a1 = th + Math.PI * 2 * (i + 1) / seg;
            float sh = 0.75f + 0.25f * (float) Math.cos(a0 - 0.8);
            int cr = (int) (255 * sh), cg = (int) (205 * sh), cb = (int) (85 * sh);
            Vec3 p0 = new Vec3(f.pos.x + Math.cos(a0) * br, cy + 0.06, f.pos.z + Math.sin(a0) * br);
            Vec3 p1 = new Vec3(f.pos.x + Math.cos(a1) * br, cy + 0.06, f.pos.z + Math.sin(a1) * br);
            Vec3 ap = new Vec3(f.pos.x, cy + 0.06 + hh, f.pos.z);
            quad(solid, m, cam, p0, p1, ap, ap, 0.2f, 0.2f, 0.8f, 0.8f, cr, cg, cb, (int) (255 * a));
        }
        billboard(glow, m, cam, new Vec3(f.pos.x, cy + hh + 0.1, f.pos.z), f.a * 0.05f, 255, 235, 150, (int) (85 * a));
        // canica de cada ronda
        for (int r = 0; r < 3; r++) {
            float t0 = START + r * PERIOD;
            if (t < t0) {
                break;
            }
            int pocket = (f.extra >> (6 * r)) & 63;
            if (pocket > 36) {
                continue;
            }
            float u = Math.min(1f, (t - t0) / SPIN);
            boolean last = r == 2 || t < START + (r + 1) * PERIOD;
            if (!last) {
                continue;
            }
            float pocketAng = (float) Math.toRadians(-90f + pocket * 360f / 37f);
            float tDrop = t0 + 0.8f * SPIN;
            float phiDrop = wheelAngle(tDrop) + pocketAng;
            float ang, rad, hop = 0f;
            if (u < 0.8f) {
                float q = (0.8f - u) / 0.8f;
                ang = phiDrop + (float) (Math.PI * 2 * 5 * q * q);
                rad = f.a * 0.86f;
            } else {
                float q = (u - 0.8f) / 0.2f;
                ang = wheelAngle(t) + pocketAng;
                rad = f.a * (0.86f - 0.17f * q * q * (3 - 2 * q));
                hop = 0.45f * Math.abs(Mth.sin(q * 9.4f)) * (1f - q);
            }
            Vec3 bp = new Vec3(f.pos.x + Math.cos(ang) * rad, 0, f.pos.z + Math.sin(ang) * rad);
            float by = gridY(f, bp.x, bp.z) + 0.16f + hop;
            bp = new Vec3(bp.x, by, bp.z);
            float fadeIn = Mth.clamp((t - t0) / 3f, 0f, 1f);
            // canica: punto plateado brillante con halo
            billboard(glow, m, cam, bp, 0.34f, 255, 255, 255, (int) (255 * fadeIn * a));
            billboard(glow, m, cam, bp, 0.7f, 190, 215, 255, (int) (95 * fadeIn * a));
            // estela de la canica (puntos fijos detrás en el tiempo)
            if (u < 0.8f) {
                for (int k = 1; k <= 5; k++) {
                    float uu = Math.max(0f, u - k * 0.012f);
                    float qq = (0.8f - uu) / 0.8f;
                    float an2 = phiDrop + (float) (Math.PI * 2 * 5 * qq * qq);
                    Vec3 tp = new Vec3(f.pos.x + Math.cos(an2) * rad, 0, f.pos.z + Math.sin(an2) * rad);
                    tp = new Vec3(tp.x, gridY(f, tp.x, tp.z) + 0.18f, tp.z);
                    billboard(glow, m, cam, tp, 0.3f * (1f - k / 6f), 255, 255, 255, (int) (120 * (1f - k / 6f) * a));
                }
            }
            // al caer: columna de luz del color de la casilla y onda que recorre la rueda
            float since = t - (t0 + SPIN);
            if (since >= 0 && since < 18) {
                int col = com.jetvalley.magiaclover.magic.gambit.Gambit.colorOf(com.jetvalley.magiaclover.magic.gambit.Gambit.WHEEL[pocket]);
                int cr = col == 0 ? 255 : col == 1 ? 205 : 60, cg = col == 0 ? 50 : col == 1 ? 205 : 255, cb = col == 0 ? 60 : col == 1 ? 255 : 110;
                float kk = since / 18f;
                float fade = 1f - kk;
                // columna de luz fina que se desvanece hacia arriba (3 tramos)
                for (int sg = 0; sg < 3; sg++) {
                    tube(glow, m, cam, bp.add(0, sg * 2.6, 0), bp.add(0, sg * 2.6 + 2.6, 0), 0.10f + 0.07f * kk,
                            cr, cg, cb, (int) ((90 - sg * 28) * fade * a));
                }
                billboard(glow, m, cam, bp.add(0, 0.2, 0), 1.7f * (1f - kk * 0.4f), cr, cg, cb, (int) (150 * fade * a));
                ring(glow, m, cam, new Vec3(f.pos.x, cy + 0.2, f.pos.z), f.a * (0.2f + 1.0f * kk), 1.2f, cr, cg, cb, (int) (170 * fade * a));
            }
        }
    }

    /** Piso de la ultimate: tablero gigante pegado al terreno, carpa y poste dorado. */
    private static void floor(MultiBufferSource.BufferSource buffers, Matrix4f m, Vec3 cam, Fx f, float t) {
        float in = Mth.clamp(t / 12f, 0f, 1f);
        float out = Mth.clamp((f.life - t) / 14f, 0f, 1f);
        float a = in * out;
        decal(buffers, m, cam, f, BOARD, 0f, (int) (235 * a), true);
        curtain(buffers, m, cam, f, t, a);
    }

    /** Cortina de carpa de circo alrededor de la zona de la ultimate. */
    private static void curtain(MultiBufferSource.BufferSource buffers, Matrix4f m, Vec3 cam, Fx f, float t, float a) {
        VertexConsumer vc = buffers.getBuffer(FxRenderTypes.translucent(TENT));
        int seg = 96;
        float H = 46f * Math.min(1f, t / 30f);
        float R = f.a;
        // techo cónico de la carpa (translúcido para no tapar el cielo) y bandera dorada en la punta
        float apexY = (float) f.pos.y + H + 34f * Math.min(1f, t / 40f);
        for (int i = 0; i < seg; i++) {
            double a0 = Math.PI * 2 * i / seg, a1 = Math.PI * 2 * (i + 1) / seg;
            float u0 = (i % 12) / 12f, u1 = u0 + 1f / 12f;
            Vec3 t0 = new Vec3(f.pos.x + Math.cos(a0) * (R - 6), f.pos.y + H, f.pos.z + Math.sin(a0) * (R - 6));
            Vec3 t1 = new Vec3(f.pos.x + Math.cos(a1) * (R - 6), f.pos.y + H, f.pos.z + Math.sin(a1) * (R - 6));
            Vec3 ap = new Vec3(f.pos.x, apexY, f.pos.z);
            int al = (int) (70 * a);
            v(vc, m, t0, cam, u0, 1f, 255, 255, 255, al);
            v(vc, m, t1, cam, u1, 1f, 255, 255, 255, al);
            v(vc, m, ap, cam, u1, 0f, 255, 255, 255, al / 3);
            v(vc, m, ap, cam, u0, 0f, 255, 255, 255, al / 3);
        }
        VertexConsumer glow = buffers.getBuffer(FxRenderTypes.additive(GLOW));
        tube(glow, m, cam, f.pos.add(0, 0.5, 0), new Vec3(f.pos.x, apexY, f.pos.z), 0.7f + 0.15f * Mth.sin(t * 0.2f), 255, 210, 90, (int) (55 * a));
        billboard(glow, m, cam, new Vec3(f.pos.x, apexY, f.pos.z), 9f, 255, 220, 120, (int) (140 * a));
        for (int i = 0; i < seg; i++) {
            double a0 = Math.PI * 2 * i / seg, a1 = Math.PI * 2 * (i + 1) / seg;
            float u0 = i / (float) seg * 8f, u1 = (i + 1) / (float) seg * 8f;
            double sway0 = Math.sin(t * 0.05 + i * 0.4) * 0.8, sway1 = Math.sin(t * 0.05 + (i + 1) * 0.4) * 0.8;
            double y0 = f.pos.y - 1, y1 = f.pos.y + H;
            int al0 = (int) (150 * a), al1 = (int) (20 * a);
            Vec3 b0 = new Vec3(f.pos.x + Math.cos(a0) * R, y0, f.pos.z + Math.sin(a0) * R);
            Vec3 b1 = new Vec3(f.pos.x + Math.cos(a1) * R, y0, f.pos.z + Math.sin(a1) * R);
            Vec3 t1 = new Vec3(f.pos.x + Math.cos(a1) * (R - 6 + sway1), y1, f.pos.z + Math.sin(a1) * (R - 6 + sway1));
            Vec3 t0 = new Vec3(f.pos.x + Math.cos(a0) * (R - 6 + sway0), y1, f.pos.z + Math.sin(a0) * (R - 6 + sway0));
            v(vc, m, b0, cam, u0 % 1f, 1f, 255, 255, 255, al0);
            v(vc, m, b1, cam, u1 % 1f == 0f ? 1f : u1 % 1f, 1f, 255, 255, 255, al0);
            v(vc, m, t1, cam, u1 % 1f == 0f ? 1f : u1 % 1f, 0f, 255, 255, 255, al1);
            v(vc, m, t0, cam, u0 % 1f, 0f, 255, 255, 255, al1);
        }
    }

    // ---- fichas orbitando (Doble o Nada)
    private static void chips(MultiBufferSource.BufferSource buffers, Matrix4f m, Vec3 cam, Fx f, float t, ClientLevel lv, float partial) {
        Entity e = lv == null ? null : lv.getEntity(f.extra);
        if (e == null) {
            return;
        }
        Vec3 pos = e.getPosition(partial);
        float fade = Mth.clamp(Math.min(t / 8f, (f.life - t) / 10f), 0f, 1f);
        VertexConsumer top = buffers.getBuffer(FxRenderTypes.solid(CHIP));
        VertexConsumer side = buffers.getBuffer(FxRenderTypes.solid(CHIP_SIDE));
        int n = 7;
        float R = f.a <= 0 ? 1.1f : f.a;
        for (int k = 0; k < n; k++) {
            double ang = t * 0.12 + k * Math.PI * 2 / n;
            Vec3 c = pos.add(Math.cos(ang) * R, 0.5 + (k % 3) * 0.45 + Math.sin(t * 0.15 + k) * 0.08, Math.sin(ang) * R);
            chip(top, side, m, cam, c, 0.3f, 0.07f, (float) (t * 0.2 + k), (int) (255 * fade));
        }
        VertexConsumer g = buffers.getBuffer(FxRenderTypes.additive(GLOW));
        billboard(g, m, cam, pos.add(0, e.getBbHeight() * 0.5, 0), 1.1f * fade, 255, 210, 80, (int) (26 * fade));
    }

    private static void chip(VertexConsumer top, VertexConsumer side, Matrix4f m, Vec3 cam, Vec3 c, float r, float h, float tilt, int al) {
        Quaternionf q = new Quaternionf().rotationYXZ(tilt * 0.5f, 0.5f * Mth.sin(tilt), 0.3f);
        Vec3 up = tv(q, 0, h, 0);
        int seg = 10;
        for (int i = 0; i < seg; i++) {
            double a0 = Math.PI * 2 * i / seg, a1 = Math.PI * 2 * (i + 1) / seg;
            Vec3 o0 = tv(q, Math.cos(a0) * r, 0, Math.sin(a0) * r), o1 = tv(q, Math.cos(a1) * r, 0, Math.sin(a1) * r);
            // tapa superior (triángulo en abanico: 4 vértices con el centro duplicado)
            v(top, m, c.add(up), cam, 0.5f, 0.5f, 255, 255, 255, al);
            v(top, m, c.add(up), cam, 0.5f, 0.5f, 255, 255, 255, al);
            v(top, m, c.add(up).add(o1), cam, 0.5f + (float) Math.cos(a1) * 0.5f, 0.5f + (float) Math.sin(a1) * 0.5f, 255, 255, 255, al);
            v(top, m, c.add(up).add(o0), cam, 0.5f + (float) Math.cos(a0) * 0.5f, 0.5f + (float) Math.sin(a0) * 0.5f, 255, 255, 255, al);
            v(top, m, c.subtract(up), cam, 0.5f, 0.5f, 180, 180, 180, al);
            v(top, m, c.subtract(up), cam, 0.5f, 0.5f, 180, 180, 180, al);
            v(top, m, c.subtract(up).add(o0), cam, 0.5f + (float) Math.cos(a0) * 0.5f, 0.5f + (float) Math.sin(a0) * 0.5f, 180, 180, 180, al);
            v(top, m, c.subtract(up).add(o1), cam, 0.5f + (float) Math.cos(a1) * 0.5f, 0.5f + (float) Math.sin(a1) * 0.5f, 180, 180, 180, al);
            // canto con rayas
            float u0 = (i % 2) * 0.5f, u1 = u0 + 0.5f;
            quad(side, m, cam, c.subtract(up).add(o0), c.subtract(up).add(o1), c.add(up).add(o1), c.add(up).add(o0), u0, 0f, u1, 1f, 230, 230, 230, al);
        }
    }

    // ---- dado de la Casa y dado gigante que cae
    private static void houseDie(MultiBufferSource.BufferSource buffers, Matrix4f m, Vec3 cam, Fx f, float t) {
        float settle = Mth.clamp((t - 26f) / 6f, 0f, 1f);
        float fade = Mth.clamp((f.life - t) / 8f, 0f, 1f);
        float spin = 1f - settle;
        Quaternionf q = new Quaternionf().rotationYXZ(t * 0.35f * spin + 0.6f * settle, t * 0.27f * spin, t * 0.19f * spin);
        float bob = Mth.sin(t * 0.12f) * 0.6f;
        float size = f.a * (0.4f + 0.6f * Math.min(1f, t / 8f));
        cube(buffers, m, cam, f.pos.add(0, bob, 0), size, q, f.extra, 255, 235, 120, (int) (255 * fade));
        VertexConsumer vc = buffers.getBuffer(FxRenderTypes.additive(GLOW));
        billboard(vc, m, cam, f.pos.add(0, bob, 0), size * 1.8f, 255, 200, 70, (int) (90 * fade));
    }

    private static void dropDie(MultiBufferSource.BufferSource buffers, Matrix4f m, Vec3 cam, Fx f, float t) {
        float fall = Mth.clamp(t / 20f, 0f, 1f);
        float y = (float) (f.pos.y + f.a * 0.5f + 46f * (1f - fall * fall));
        float spin = 1f - fall;
        Quaternionf q = new Quaternionf().rotationYXZ(t * 0.3f * spin, t * 0.22f * spin, t * 0.14f * spin);
        float fade = Mth.clamp((f.life - t) / 10f, 0f, 1f);
        cube(buffers, m, cam, new Vec3(f.pos.x, y, f.pos.z), f.a, q, f.extra, 255, 255, 255, (int) (255 * fade));
        if (t > 20) {
            VertexConsumer vc = buffers.getBuffer(FxRenderTypes.additive(GLOW));
            float kk = (t - 20) / 8f;
            ring(vc, m, cam, f.pos.add(0, 0.2, 0), f.a * (0.8f + kk * 1.6f), f.a * 0.5f, 255, 220, 120, (int) (140 * Mth.clamp(1f - kk / 2f, 0f, 1f) * fade));
        }
    }

    // ---- guantes blancos gigantes
    private static void gloves(MultiBufferSource.BufferSource buffers, Matrix4f m, Vec3 cam, Fx f, float t) {
        float k = Mth.clamp(t / (f.life * 0.55f), 0f, 1f);
        float out = Mth.clamp((f.life - t) / 8f, 0f, 1f);
        float ease = 1f - (1f - k) * (1f - k);
        Vec3 fw = f.dir.lengthSqr() > 0.01 ? new Vec3(f.dir.x, 0, f.dir.z).normalize() : new Vec3(0, 0, 1);
        Vec3 right = new Vec3(-fw.z, 0, fw.x);
        float s = f.a;
        for (int side = -1; side <= 1; side += 2) {
            float dx = (float) (side * (s * 3.4f * (1.6f - ease * 0.6f)));
            Vec3 c = f.pos.add(right.scale(dx)).add(0, s * 2.2f + (1f - ease) * s * 6f, 0);
            glove(buffers, m, cam, c, right.scale(-side), fw, s, (int) (255 * out));
        }
    }

    private static void glove(MultiBufferSource.BufferSource buffers, Matrix4f m, Vec3 cam, Vec3 c, Vec3 palmDir, Vec3 fw, float s, int al) {
        VertexConsumer vc = buffers.getBuffer(FxRenderTypes.solid(GLOVE));
        Vec3 up = new Vec3(0, 1, 0);
        // palma
        box(vc, m, cam, c, palmDir, up, fw, 1.2f * s, 1.4f * s, 1.5f * s, al);
        // cuatro dedos hacia la dirección de la palma
        for (int i = 0; i < 4; i++) {
            Vec3 fc = c.add(palmDir.scale(1.65f * s)).add(fw.scale((i - 1.5f) * 0.38f * s)).add(0, (i == 1 || i == 2 ? 0.12f : 0f) * s, 0);
            box(vc, m, cam, fc, palmDir, up, fw, 0.75f * s, 0.34f * s, 0.34f * s, al);
        }
        // pulgar
        box(vc, m, cam, c.add(palmDir.scale(0.4f * s)).add(0, 0.95f * s, 0).add(fw.scale(0.5f * s)), up, palmDir, fw, 0.6f * s, 0.34f * s, 0.34f * s, al);
        // puño del guante (botón dorado)
        VertexConsumer g = buffers.getBuffer(FxRenderTypes.additive(GLOW));
        billboard(g, m, cam, c.subtract(palmDir.scale(0.2f * s)), s * 1.6f, 255, 255, 235, (int) (al * 0.2f));
    }

    private static void box(VertexConsumer vc, Matrix4f m, Vec3 cam, Vec3 c, Vec3 ax, Vec3 ay, Vec3 az, float lx, float ly, float lz, int al) {
        Vec3 x = ax.normalize().scale(lx * 0.5f), y = ay.normalize().scale(ly * 0.5f), z = az.normalize().scale(lz * 0.5f);
        Vec3[][] faces = {
                {x, y, z}, {x.scale(-1), y, z}, {y, x, z}, {y.scale(-1), x, z}, {z, x, y}, {z.scale(-1), x, y}};
        float[] shade = {0.92f, 0.78f, 1.0f, 0.65f, 0.86f, 0.72f};
        for (int i = 0; i < 6; i++) {
            Vec3 n = faces[i][0], a = faces[i][1], b = faces[i][2];
            int sh = (int) (255 * shade[i]);
            quad(vc, m, cam, c.add(n).subtract(a).subtract(b), c.add(n).add(a).subtract(b), c.add(n).add(a).add(b), c.add(n).subtract(a).add(b), 0f, 0f, 1f, 1f, sh, sh, sh, al);
        }
    }

    // ------------------------------------------------------------------ forma Comodín en jugadores
    private static final ResourceLocation HAT = tex("gb_cards");

    public static void post(RenderLivingEvent.Post<?, ?> event) {
        LivingEntity le = event.getEntity();
        Integer rem = FORM.get(le.getId());
        if (rem == null) {
            return;
        }
        PoseStack ps = event.getPoseStack();
        MultiBufferSource buf = event.getMultiBufferSource();
        float pt = event.getPartialTick();
        float body = Mth.rotLerp(pt, le.yBodyRotO, le.yBodyRot);
        float head = Mth.rotLerp(pt, le.yHeadRotO, le.yHeadRot);
        int light = event.getPackedLight();
        float fade = Mth.clamp(rem / 10f, 0f, 1f);
        // guantes blancos enormes a los lados que se balancean al caminar
        ps.pushPose();
        ps.mulPose(com.mojang.math.Axis.YP.rotationDegrees(180f - body));
        for (int side = -1; side <= 1; side += 2) {
            ps.pushPose();
            float sw = Mth.sin(le.walkAnimation.position(pt) * 0.6662f + (side > 0 ? 0 : Mth.PI)) * Math.min(1f, le.walkAnimation.speed(pt) * 2f);
            ps.translate(side * 0.62, 0.98, 0);
            ps.mulPose(com.mojang.math.Axis.XP.rotationDegrees(sw * 38f));
            ps.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(side * 12f));
            ps.scale(fade, fade, fade);
            gloveEntity(ps, buf, light, side);
            ps.popPose();
        }
        ps.popPose();
        // gorro de bufón con cascabeles
        ps.pushPose();
        ps.translate(0, le.getBbHeight() * 0.98, 0);
        ps.mulPose(com.mojang.math.Axis.YP.rotationDegrees(180f - head));
        ps.scale(fade, fade, fade);
        hat(ps, buf, light, le.tickCount + pt);
        ps.popPose();
    }

    private static void gloveEntity(PoseStack ps, MultiBufferSource buf, int light, int side) {
        VertexConsumer vc = buf.getBuffer(RenderType.entityCutoutNoCull(GLOVE));
        // manga roja y puño dorado
        cuboid(ps, vc, light, -0.13f, 0.03f, -0.13f, 0.13f, 0.2f, 0.13f, 225, 40, 60);
        cuboid(ps, vc, light, -0.15f, -0.02f, -0.15f, 0.15f, 0.05f, 0.15f, 255, 205, 60);
        // guante enorme: palma, cuatro dedos y pulgar
        cuboid(ps, vc, light, -0.2f, -0.3f, -0.17f, 0.2f, -0.02f, 0.17f, 255, 255, 255);
        for (int i = 0; i < 4; i++) {
            float x0 = -0.2f + i * 0.1f;
            float len = (i == 1 || i == 2) ? 0.34f : 0.28f;
            cuboid(ps, vc, light, x0 + 0.004f, -0.3f - len, -0.15f, x0 + 0.096f, -0.3f, 0.15f, 250, 250, 255);
        }
        cuboid(ps, vc, light, side * 0.19f, -0.26f, -0.07f, side * 0.34f, -0.1f, 0.09f, 255, 255, 255);
        // botón dorado del guante
        cuboid(ps, vc, light, -0.04f, -0.2f, -0.19f, 0.04f, -0.12f, -0.17f, 255, 205, 60);
    }

    private static void hat(PoseStack ps, MultiBufferSource buf, int light, float time) {
        VertexConsumer vc = buf.getBuffer(RenderType.entityCutoutNoCull(GLOVE));
        // banda de rombos
        cuboid(ps, vc, light, -0.3f, -0.07f, -0.3f, 0.3f, 0.07f, 0.3f, 245, 238, 220);
        cuboid(ps, vc, light, -0.31f, -0.02f, -0.31f, 0.31f, 0.03f, 0.31f, 225, 40, 60);
        // tres cuernos que se curvan hacia afuera y rematan en cascabeles
        horn(ps, vc, light, 0f, new int[]{225, 40, 60}, time);
        horn(ps, vc, light, 180f, new int[]{70, 150, 240}, time + 2f);
        horn(ps, vc, light, 90f, new int[]{255, 205, 60}, time + 4f);
    }

    private static void horn(PoseStack ps, VertexConsumer vc, int light, float yawDeg, int[] col, float time) {
        ps.pushPose();
        ps.translate(0, 0.05, 0);
        ps.mulPose(com.mojang.math.Axis.YP.rotationDegrees(yawDeg));
        ps.translate(0.1f, 0, 0);
        ps.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(-32f));
        float w = 0.17f;
        for (int i = 0; i < 5; i++) {
            float len = 0.15f;
            boolean alt = i % 2 == 0;
            cuboid(ps, vc, light, -w / 2, 0, -w / 2, w / 2, len, w / 2, alt ? col[0] : 245, alt ? col[1] : 238, alt ? col[2] : 220);
            ps.translate(0, len * 0.96f, 0);
            ps.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(-15f + Mth.sin(time * 0.15f + i) * 2.2f));
            w *= 0.84f;
        }
        // cascabel
        cuboid(ps, vc, light, -0.06f, 0.0f, -0.06f, 0.06f, 0.12f, 0.06f, 255, 215, 70);
        cuboid(ps, vc, light, -0.025f, 0.05f, -0.065f, 0.025f, 0.07f, 0.065f, 90, 60, 20);
        ps.popPose();
    }

    private static void cuboid(PoseStack ps, VertexConsumer vc, int light, float x0, float y0, float z0, float x1, float y1, float z1, int r, int g, int b) {
        Matrix4f m = ps.last().pose();
        var n = ps.last().normal();
        float[][][] f = {
                {{x0, y1, z0}, {x1, y1, z0}, {x1, y1, z1}, {x0, y1, z1}},
                {{x0, y0, z1}, {x1, y0, z1}, {x1, y0, z0}, {x0, y0, z0}},
                {{x1, y0, z0}, {x1, y1, z0}, {x0, y1, z0}, {x0, y0, z0}},
                {{x0, y0, z1}, {x0, y1, z1}, {x1, y1, z1}, {x1, y0, z1}},
                {{x1, y0, z1}, {x1, y1, z1}, {x1, y1, z0}, {x1, y0, z0}},
                {{x0, y0, z0}, {x0, y1, z0}, {x0, y1, z1}, {x0, y0, z1}}};
        float[] sh = {1f, 0.6f, 0.85f, 0.85f, 0.75f, 0.75f};
        float[][] uv = {{0, 0}, {1, 0}, {1, 1}, {0, 1}};
        for (int i = 0; i < 6; i++) {
            int rr = (int) (r * sh[i]), gg = (int) (g * sh[i]), bb = (int) (b * sh[i]);
            for (int k = 0; k < 4; k++) {
                vc.vertex(m, f[i][k][0], f[i][k][1], f[i][k][2]).color(rr, gg, bb, 255).uv(uv[k][0], uv[k][1])
                        .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, 0, 1, 0).endVertex();
            }
        }
    }

    private GambitFx() {
    }
}
