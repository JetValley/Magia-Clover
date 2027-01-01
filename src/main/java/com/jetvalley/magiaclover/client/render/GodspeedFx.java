package com.jetvalley.magiaclover.client.render;

import com.jetvalley.magiaclover.MagiaClover;
import com.jetvalley.magiaclover.network.SpellFxPacket;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLivingEvent;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Efectos del libro Godspeed: rayos azure, imágenes residuales (azul/morado), grietas del downslam, el torbellino
 * translúcido de la ultimate, el efecto de cámara lenta y la carga con saltos laterales.
 */
public final class GodspeedFx {
    // ---- constantes del torbellino (iguales a GodspeedUltimate) ----
    private static final int WIND = 24;
    private static final int RELEASE = 340 - 26;
    private static final float TORNADO_MAX = 58f;

    private static final float[] AZ = {0.0f, 0.55f, 1.0f};
    private static final float[] CY = {0.45f, 0.88f, 1.0f};
    private static final float[] VI = {0.55f, 0.38f, 1.0f};

    private static final class Inst {
        String id;
        Vec3 a;
        Vec3 b;
        int age;
        int life;
        int follow;
        long seed;
        Vec3[][] cracks;
        float[][] debris;
        BlockState ground = Blocks.STONE.defaultBlockState();
    }

    private static final class Ghost {
        Vec3 pos;
        float yaw;
        int pose;
        int age;
        int life;
        int delay;
        float tint;
        ResourceLocation skin;
        boolean slim;
        long seed;
    }

    private static final class Aura {
        int mode;
        int end;
        Vec3 last = Vec3.ZERO;
        int cool;
        Vec3 center = Vec3.ZERO;
    }

    private static final class Hold {
        String id;
        int last;
        int phase;
        int t0;
    }

    /** Sonido de carga ligado al jugador mientras mantiene R (rayo cinético / estampida). */
    private static final class HoldSound extends net.minecraft.client.resources.sounds.AbstractTickableSoundInstance {
        private final Entity owner;
        private final Hold hold;

        HoldSound(net.minecraft.sounds.SoundEvent ev, Entity owner, Hold hold, boolean loop) {
            super(ev, net.minecraft.sounds.SoundSource.PLAYERS, net.minecraft.client.resources.sounds.SoundInstance.createUnseededRandom());
            this.owner = owner;
            this.hold = hold;
            this.looping = loop;
            this.volume = 1.0f;
            this.x = owner.getX();
            this.y = owner.getY();
            this.z = owner.getZ();
        }

        @Override
        public void tick() {
            if (owner.isRemoved() || HOLDS.get(owner.getId()) != hold) {
                stop();
                return;
            }
            this.x = owner.getX();
            this.y = owner.getY();
            this.z = owner.getZ();
        }
    }

    private static final List<Inst> LIST = new ArrayList<>();
    private static final List<Ghost> GHOSTS = new ArrayList<>();
    private static final Map<Integer, Aura> AURAS = new HashMap<>();
    private static final Map<Integer, Hold> HOLDS = new HashMap<>();
    private static final Map<String, ResourceLocation> TEX = new HashMap<>();
    private static int clock;
    private static int slowEnd = -1;
    private static int slowStart;
    private static PlayerModel<AbstractClientPlayer> modelWide;
    private static PlayerModel<AbstractClientPlayer> modelSlim;
    private static final Random R = new Random();

    private static ResourceLocation tex(String n) {
        return TEX.computeIfAbsent(n, k -> new ResourceLocation(MagiaClover.MODID, "textures/fx/" + k + ".png"));
    }

    private static float ss(float x) {
        x = Mth.clamp(x, 0, 1);
        return x * x * (3 - 2 * x);
    }

    // ================================================================== entrada de efectos

    public static void spawn(SpellFxPacket p) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel lv = mc.level;
        if (lv == null) {
            return;
        }
        Vec3 a = new Vec3(p.ax, p.ay, p.az);
        Vec3 b = new Vec3(p.bx, p.by, p.bz);
        switch (p.id) {
            case "gs_aura" -> {
                Aura au = new Aura();
                au.mode = (int) p.bx;
                au.end = clock + p.life;
                au.center = a;
                AURAS.put(p.followId, au);
                return;
            }
            case "gs_slowmo" -> {
                if (mc.player != null && mc.player.getId() == p.followId) {
                    slowStart = clock;
                    slowEnd = clock + p.life;
                }
                return;
            }
            case "gs_grab" -> {
                ghost(p.followId, a.subtract(0, 0.9, 0), yawOf(a, b), 0, 16, 0f, 0);
                bolt(a, b, 8, p.followId);
                return;
            }
            case "gs_ghost_upper" -> {
                ghost(p.followId, a, (float) b.x, 2, 24, 0.2f, 0);
                return;
            }
            case "gs_dash" -> {
                double len = a.distanceTo(b);
                int n = (int) Mth.clamp(len / 2.0, 2, 16);
                float yaw = yawOf(a, b);
                for (int i = 0; i < n; i++) {
                    Vec3 q = a.add(b.subtract(a).scale(i / (double) n)).subtract(0, 0.9, 0);
                    ghost(p.followId, q, yaw, 0, 10 + (n - i), i / (float) n, 0);
                }
            }
            default -> {
            }
        }
        Inst in = new Inst();
        in.id = p.id;
        in.a = a;
        in.b = b;
        in.life = p.life;
        in.follow = p.followId;
        in.seed = R.nextLong();
        if (p.id.equals("gs_crack")) {
            makeCracks(lv, in);
            for (int i = 0; i < 18; i++) {
                double ang = R.nextDouble() * Math.PI * 2;
                lv.addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, a.x + Math.cos(ang) * 1.2, a.y + 0.3, a.z + Math.sin(ang) * 1.2,
                        Math.cos(ang) * 0.12, 0.05, Math.sin(ang) * 0.12);
            }
        } else if (p.id.equals("gs_tornado")) {
            MagicCircles.groundCircle(3, a.add(0, 0.12, 0), 52f, 300);
            MagicCircles.groundCircle(3, a.add(0, 0.14, 0), 22f, 300, 20);
            MagicCircles.groundCircle(3, a.add(0, 68, 0), 40f, 280, 30);
        } else if (p.id.equals("gs_release")) {
            for (int i = 0; i < 60; i++) {
                double ang = R.nextDouble() * Math.PI * 2;
                double sp = 0.5 + R.nextDouble() * 1.5;
                lv.addParticle(ParticleTypes.ELECTRIC_SPARK, a.x, a.y + 1, a.z, Math.cos(ang) * sp, R.nextDouble() * 0.8, Math.sin(ang) * sp);
            }
        } else if (p.id.equals("gs_burst")) {
            for (int i = 0; i < 24; i++) {
                lv.addParticle(ParticleTypes.ELECTRIC_SPARK, a.x, a.y, a.z, (R.nextDouble() - 0.5) * 0.9, R.nextDouble() * 0.9, (R.nextDouble() - 0.5) * 0.9);
            }
        }
        LIST.add(in);
    }

    private static float yawOf(Vec3 from, Vec3 to) {
        return (float) Math.toDegrees(Math.atan2(-(to.x - from.x), to.z - from.z));
    }

    private static void bolt(Vec3 a, Vec3 b, int life, int follow) {
        Inst in = new Inst();
        in.id = "gs_bolt";
        in.a = a;
        in.b = b;
        in.life = life;
        in.follow = follow;
        in.seed = R.nextLong();
        LIST.add(in);
    }

    /** Imagen residual de un jugador (usa su piel). pose: 0 correr, 1 de pie, 2 uppercut, 3 remate, 4 golpe, 5/6 saltos laterales. */
    private static void ghost(int entityId, Vec3 feet, float yaw, int pose, int life, float tint, int delay) {
        Ghost g = new Ghost();
        g.pos = feet;
        g.yaw = yaw;
        g.pose = pose;
        g.life = life;
        g.tint = tint;
        g.delay = delay;
        g.seed = R.nextLong();
        Minecraft mc = Minecraft.getInstance();
        Entity e = mc.level != null ? mc.level.getEntity(entityId) : null;
        if (e instanceof AbstractClientPlayer pl) {
            g.skin = pl.getSkinTextureLocation();
            g.slim = "slim".equals(pl.getModelName());
        } else if (mc.player != null) {
            g.skin = mc.player.getSkinTextureLocation();
            g.slim = "slim".equals(mc.player.getModelName());
        }
        if (GHOSTS.size() > 150) {
            GHOSTS.remove(0);
        }
        GHOSTS.add(g);
    }

    public static void hold(int entityId, String spellId) {
        if (spellId == null) {
            HOLDS.remove(entityId);
            return;
        }
        Hold h = HOLDS.computeIfAbsent(entityId, k -> new Hold());
        h.id = spellId;
        h.last = clock;
    }

    public static void clear() {
        LIST.clear();
        GHOSTS.clear();
        AURAS.clear();
        HOLDS.clear();
        slowEnd = -1;
    }

    // ================================================================== grietas del downslam

    private static void makeCracks(ClientLevel lv, Inst in) {
        Random r = new Random(in.seed);
        BlockPos below = BlockPos.containing(in.a.x, in.a.y - 0.4, in.a.z);
        BlockState st = lv.getBlockState(below);
        if (!st.isAir() && st.getRenderShape() == net.minecraft.world.level.block.RenderShape.MODEL) {
            in.ground = st;
        }
        int n = 11;
        in.cracks = new Vec3[n][];
        for (int i = 0; i < n; i++) {
            double ang = i * Math.PI * 2 / n + r.nextDouble() * 0.4;
            double len = 3.5 + r.nextDouble() * 6.5;
            int seg = 9;
            Vec3[] pts = new Vec3[seg + 1];
            double x = in.a.x;
            double z = in.a.z;
            double dir = ang;
            pts[0] = new Vec3(x, in.a.y + 0.04, z);
            for (int k = 1; k <= seg; k++) {
                dir += (r.nextDouble() - 0.5) * 0.7;
                x += Math.cos(dir) * len / seg;
                z += Math.sin(dir) * len / seg;
                double y = in.a.y + 0.04;
                int gy = lv.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(x), Mth.floor(z));
                if (Math.abs(gy - in.a.y) < 1.6) {
                    y = gy + 0.04;
                }
                pts[k] = new Vec3(x, y, z);
            }
            in.cracks[i] = pts;
        }
        int m = 20;
        in.debris = new float[m][];
        for (int i = 0; i < m; i++) {
            float ang = r.nextFloat() * 6.283f;
            float rad = 0.9f + r.nextFloat() * 4.6f;
            in.debris[i] = new float[]{ang, rad, 0.22f + r.nextFloat() * 0.38f, 0.5f + r.nextFloat() * 1.8f,
                    r.nextFloat() * 360f, r.nextFloat() * 40f - 20f, r.nextFloat() * 40f - 20f, r.nextFloat() * 0.25f};
        }
    }

    // ================================================================== tick

    public static void tick() {
        clock++;
        Minecraft mc = Minecraft.getInstance();
        ClientLevel lv = mc.level;
        if (lv == null) {
            clear();
            return;
        }
        for (int k = LIST.size() - 1; k >= 0; k--) {
            Inst in = LIST.get(k);
            in.age++;
            if (in.age > in.life) {
                LIST.remove(k);
                continue;
            }
            if (in.id.equals("gs_flurry") && in.age % 2 == 0 && in.age < in.life - 6) {
                for (int i = 0; i < 2; i++) {
                    double ang = R.nextDouble() * Math.PI * 2;
                    double rad = 1.6 + R.nextDouble() * 1.2;
                    Vec3 q = in.a.add(Math.cos(ang) * rad, -in.a.y + Math.floor(in.a.y) - 0.0, Math.sin(ang) * rad);
                    Vec3 feet = new Vec3(q.x, in.a.y - 1.0, q.z);
                    ghost(in.follow, feet, yawOf(feet, in.a), 4, 5 + R.nextInt(4), R.nextFloat(), 0);
                }
            }
            if (in.id.equals("gs_crack") && in.age < 12) {
                double ang = R.nextDouble() * Math.PI * 2;
                lv.addParticle(ParticleTypes.ELECTRIC_SPARK, in.a.x, in.a.y + 0.2, in.a.z, Math.cos(ang) * 0.5, 0.25, Math.sin(ang) * 0.5);
            }
        }
        for (int k = GHOSTS.size() - 1; k >= 0; k--) {
            Ghost g = GHOSTS.get(k);
            if (g.delay > 0) {
                g.delay--;
            } else if (++g.age > g.life) {
                GHOSTS.remove(k);
            }
        }
        // cargas con saltos laterales
        HOLDS.values().removeIf(h -> clock - h.last > 24);
        for (Map.Entry<Integer, Hold> he : HOLDS.entrySet()) {
            Hold hh = he.getValue();
            Entity he2 = lv.getEntity(he.getKey());
            if (he2 == null) {
                continue;
            }
            if (hh.phase == 0) {
                mc.getSoundManager().play(new HoldSound(com.jetvalley.magiaclover.registry.ModSounds.GS_CHARGE.get(), he2, hh, false));
                hh.phase = 1;
                hh.t0 = clock;
            } else if (hh.phase == 1 && clock - hh.t0 >= 32) {
                mc.getSoundManager().play(new HoldSound(com.jetvalley.magiaclover.registry.ModSounds.GS_CHARGE_LOOP.get(), he2, hh, true));
                hh.phase = 2;
            }
        }
        for (Map.Entry<Integer, Hold> e : HOLDS.entrySet()) {
            Entity ent = lv.getEntity(e.getKey());
            if (ent == null) {
                continue;
            }
            if (e.getValue().id.equals("rayo_cinetico")) {
                float yawRad = (float) Math.toRadians(ent.getYRot());
                Vec3 right = new Vec3(-Math.cos(yawRad), 0, -Math.sin(yawRad));
                double side = (clock % 2 == 0 ? 1 : -1) * 0.7;
                ghost(e.getKey(), ent.position().add(right.scale(side)), ent.getYRot(), side > 0 ? 5 : 6, 6, (clock % 5) / 5f, 0);
            } else if (e.getValue().id.equals("estampida_relampago")) {
                // imágenes residuales en la misma pose de salida, alineadas hacia atrás, y tierra que sale despedida
                Vec3 fwd = Vec3.directionFromRotation(0, ent.getYRot());
                BlockPos below = BlockPos.containing(ent.getX(), ent.getY() - 0.2, ent.getZ());
                net.minecraft.world.level.block.state.BlockState ground = lv.getBlockState(below);
                if (ground.isAir()) {
                    ground = Blocks.DIRT.defaultBlockState();
                }
                for (int k = 1; k <= 3; k++) {
                    double dist = 0.95 * k + 0.1 * Math.sin(clock * 0.7 + k);
                    Vec3 gp = ent.position().subtract(fwd.scale(dist));
                    if (clock % 4 == k % 4) {
                        ghost(e.getKey(), gp, ent.getYRot(), 7, 8, ((clock / 3) % 4) / 4f, 0);
                    }
                    for (int n = 0; n < 3; n++) {
                        double sx = (R.nextDouble() - 0.5) * 0.7;
                        Vec3 side = new Vec3(-fwd.z, 0, fwd.x).scale(sx);
                        Vec3 back = fwd.scale(-(0.12 + R.nextDouble() * 0.22));
                        lv.addParticle(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, ground),
                                gp.x + side.x, ent.getY() + 0.1, gp.z + side.z,
                                back.x + (R.nextDouble() - 0.5) * 0.06, 0.2 + R.nextDouble() * 0.28, back.z + (R.nextDouble() - 0.5) * 0.06);
                    }
                    if (clock % 3 == 0) {
                        lv.addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, gp.x, ent.getY() + 0.15, gp.z, -fwd.x * 0.03, 0.02, -fwd.z * 0.03);
                    }
                }
            }
            if (clock % 2 == 0) {
                lv.addParticle(ParticleTypes.ELECTRIC_SPARK, ent.getX() + (R.nextDouble() - 0.5), ent.getY() + R.nextDouble() * 1.8,
                        ent.getZ() + (R.nextDouble() - 0.5), 0, 0.02, 0);
            }
        }
        // auras: chispas y rastro de imágenes residuales
        AURAS.entrySet().removeIf(en -> clock > en.getValue().end);
        for (Map.Entry<Integer, Aura> e : AURAS.entrySet()) {
            Entity ent = lv.getEntity(e.getKey());
            Aura au = e.getValue();
            if (ent == null) {
                continue;
            }
            for (int i = 0; i < 2; i++) {
                lv.addParticle(ParticleTypes.ELECTRIC_SPARK, ent.getX() + (R.nextDouble() - 0.5) * 1.1, ent.getY() + R.nextDouble() * 2.0,
                        ent.getZ() + (R.nextDouble() - 0.5) * 1.1, (R.nextDouble() - 0.5) * 0.2, (R.nextDouble() - 0.5) * 0.2, (R.nextDouble() - 0.5) * 0.2);
            }
            Vec3 pos = ent.position();
            if (au.mode == 2 && au.center.lengthSqr() > 1 && ent.position().distanceToSqr(au.center) > 36) {
                // torbellino: imágenes residuales por todo el círculo, delante del corredor y alrededor
                double dx = pos.x - au.center.x, dz = pos.z - au.center.z;
                double rad = Math.hypot(dx, dz), ang0 = Math.atan2(dz, dx);
                for (int k = 0; k < 5; k++) {
                    double aa = k < 2 ? ang0 + (k + 1) * 0.16 + R.nextDouble() * 0.1 : ang0 + R.nextDouble() * Math.PI * 2;
                    double rr = k < 2 ? rad : rad * (0.45 + R.nextDouble() * 0.6);
                    double gx = au.center.x + Math.cos(aa) * rr, gz = au.center.z + Math.sin(aa) * rr;
                    Vec3 tan = new Vec3(-Math.sin(aa), 0, Math.cos(aa));
                    ghost(e.getKey(), new Vec3(gx, pos.y, gz), yawOf(Vec3.ZERO, tan), 0, 6 + R.nextInt(6), R.nextFloat(), 0);
                }
            }
            double moved = pos.distanceTo(au.last);
            if (au.last.equals(Vec3.ZERO) || moved > 30) {
                au.last = pos;
            } else if (moved > (au.mode == 2 ? 0.9 : 1.3)) {
                ghost(e.getKey(), pos.subtract(ent.getDeltaMovement().multiply(0, 0, 0)), yawOf(au.last, pos), 0, au.mode == 2 ? 20 : 14, R.nextFloat(), 0);
                au.last = pos;
            } else if (au.mode == 1 && ++au.cool % 8 == 0) {
                ghost(e.getKey(), pos, ent.getYRot(), 1, 10, R.nextFloat(), 0);
            }
        }
        // estela: correr sobre el agua (el servidor hace lo mismo)
        Aura mine = mc.player == null ? null : AURAS.get(mc.player.getId());
        if (mine != null && mine.mode == 0 && !mc.player.isShiftKeyDown()) {
            double top = com.jetvalley.magiaclover.magic.spells.GodspeedSpells.waterSurface(lv, mc.player);
            if (top > Double.NEGATIVE_INFINITY) {
                Vec3 v = mc.player.getDeltaMovement();
                mc.player.setPos(mc.player.getX(), top, mc.player.getZ());
                mc.player.setDeltaMovement(v.x, 0, v.z);
                mc.player.setOnGround(true);
                mc.player.fallDistance = 0;
            }
        }
        // cámara lenta del lanzador: motas suspendidas
        if (slowEnd > clock && mc.player != null && clock % 2 == 0) {
            for (int i = 0; i < 2; i++) {
                lv.addParticle(ParticleTypes.END_ROD, mc.player.getX() + (R.nextDouble() - 0.5) * 18, mc.player.getY() + R.nextDouble() * 6 - 1,
                        mc.player.getZ() + (R.nextDouble() - 0.5) * 18, 0, 0, 0);
            }
        }
    }

    public static float shake(Vec3 cam) {
        float s = 0;
        for (Inst in : LIST) {
            if (in.id.equals("gs_crack") && in.age < 12) {
                double d = in.a.distanceTo(cam);
                if (d < 28) {
                    s += (float) (1.6 * (1 - d / 28) * (1 - in.age / 12f));
                }
            } else if (in.id.equals("gs_tornado")) {
                double d = Math.sqrt((in.a.x - cam.x) * (in.a.x - cam.x) + (in.a.z - cam.z) * (in.a.z - cam.z));
                if (d < 110 && in.age > WIND && in.age < RELEASE) {
                    s += 0.35f * (1 - (float) d / 110f) * grow(in.age);
                }
            } else if (in.id.equals("gs_release") && in.age < 14) {
                s += 1.8f * (1 - in.age / 14f);
            } else if (in.id.equals("gs_burst") && in.age < 5) {
                double d = in.a.distanceTo(cam);
                if (d < 14) {
                    s += 0.5f * (1 - (float) d / 14f);
                }
            }
        }
        return Math.min(s, 3.0f);
    }

    private static float grow(float tick) {
        return ss((tick - WIND) / (RELEASE - WIND - 40.0f));
    }

    // ================================================================== cámara lenta (overlay)

    public static void overlay(GuiGraphics g, float partial, int w, int h) {
        if (slowEnd < 0 || clock > slowEnd) {
            return;
        }
        float t = clock - slowStart + partial;
        float dur = slowEnd - slowStart;
        float env = ss(t / 6f) * (1 - ss((t - (dur - 14)) / 14f));
        if (env <= 0.01f) {
            return;
        }
        int a1 = (int) (70 * env);
        g.fill(0, 0, w, h, (a1 << 24) | 0x0A3A8C);
        int e = (int) (150 * env);
        int edge = h / 4;
        g.fillGradient(0, 0, w, edge, (e << 24) | 0x020A30, 0x00020A30);
        g.fillGradient(0, h - edge, w, h, 0x00020A30, (e << 24) | 0x020A30);
        int ew = w / 5;
        g.fillGradient(0, 0, ew, h, 0x00000000, 0x00000000);
        // viñeta lateral
        for (int i = 0; i < 24; i++) {
            int aa = (int) (e * (1 - i / 24f) * 0.5f);
            g.fill(i * ew / 24, 0, i * ew / 24 + ew / 24 + 1, h, (aa << 24) | 0x020A30);
            g.fill(w - i * ew / 24 - ew / 24 - 1, 0, w - i * ew / 24, h, (aa << 24) | 0x020A30);
        }
    }

    // ================================================================== pose de carga (saltos laterales)

    private static boolean pushed;

    public static void pre(RenderLivingEvent.Pre<?, ?> event) {
        pushed = false;
        Hold h = HOLDS.get(event.getEntity().getId());
        if (h == null || !(event.getEntity() instanceof AbstractClientPlayer pl)) {
            return;
        }
        PoseStack ps = event.getPoseStack();
        ps.pushPose();
        pushed = true;
        float partial = event.getPartialTick();
        float yaw = (float) Math.toRadians(Mth.rotLerp(partial, pl.yBodyRotO, pl.yBodyRot));
        if (h.id.equals("rayo_cinetico")) {
            float tt = (clock + partial) * 1.0f;
            float tri = (float) (Math.asin(Math.sin(tt * Math.PI)) * 2 / Math.PI);
            float off = tri * 0.7f;
            ps.translate(-Math.cos(yaw) * off, 0, -Math.sin(yaw) * off);
            ps.translate(0, 0.9, 0);
            ps.mulPose(Axis.ZP.rotationDegrees(-tri * 14f));
            ps.translate(0, -0.9, 0);
        } else if (h.id.equals("estampida_relampago")) {
            crouch(ps, (float) Math.toDegrees(yaw));
            ps.translate(Math.sin(clock * 2.3) * 0.012, 0, Math.cos(clock * 2.9) * 0.012);
        } else {
            ps.translate(0, 0.9, 0);
            ps.mulPose(Axis.YP.rotationDegrees(-(float) Math.toDegrees(yaw)));
            ps.mulPose(Axis.XP.rotationDegrees(28));
            ps.mulPose(Axis.YP.rotationDegrees((float) Math.toDegrees(yaw)));
            ps.translate(0, -0.9, 0);
            ps.translate(Math.sin(clock * 2.3) * 0.03, 0, Math.cos(clock * 2.9) * 0.03);
        }
        if (event.getRenderer().getModel() instanceof PlayerModel<?> model) {
            model.rightArmPose = net.minecraft.client.model.HumanoidModel.ArmPose.SPYGLASS;
        }
    }

    /** Pose de salida de carrera: baja el cuerpo y lo inclina hacia delante sobre la cadera (yaw en grados del cuerpo). */
    private static void crouch(PoseStack ps, float yawDeg) {
        ps.translate(0, -0.2, 0);
        ps.translate(0, 0.75, 0);
        ps.mulPose(Axis.YP.rotationDegrees(-yawDeg));
        ps.mulPose(Axis.XP.rotationDegrees(65));
        ps.mulPose(Axis.YP.rotationDegrees(yawDeg));
        ps.translate(0, -0.75, 0);
    }

    public static void post(RenderLivingEvent.Post<?, ?> event) {
        if (pushed) {
            event.getPoseStack().popPose();
            pushed = false;
        }
    }

    // ================================================================== dibujo

    private static void vtx(VertexConsumer vc, Matrix4f m, double x, double y, double z, float u, float v, float[] c, float a) {
        vc.vertex(m, (float) x, (float) y, (float) z).color(c[0], c[1], c[2], Mth.clamp(a, 0, 1)).uv(u, v).endVertex();
    }

    /** Cinta que mira a la cámara a lo largo de una polilínea (coordenadas locales). */
    private static void ribbon(VertexConsumer vc, Matrix4f m, Vec3[] pts, Vec3 camL, float width, float[] col, float alpha, float uRep) {
        for (int i = 0; i < pts.length - 1; i++) {
            Vec3 p0 = pts[i];
            Vec3 p1 = pts[i + 1];
            Vec3 d = p1.subtract(p0);
            if (d.lengthSqr() < 1.0E-8) {
                continue;
            }
            Vec3 mid = p0.add(p1).scale(0.5);
            Vec3 side = d.cross(camL.subtract(mid));
            if (side.lengthSqr() < 1.0E-8) {
                continue;
            }
            side = side.normalize().scale(width * 0.5);
            float u0 = i / (float) (pts.length - 1) * uRep;
            float u1 = (i + 1) / (float) (pts.length - 1) * uRep;
            vtx(vc, m, p0.x - side.x, p0.y - side.y, p0.z - side.z, u0, 0, col, alpha);
            vtx(vc, m, p0.x + side.x, p0.y + side.y, p0.z + side.z, u0, 1, col, alpha);
            vtx(vc, m, p1.x + side.x, p1.y + side.y, p1.z + side.z, u1, 1, col, alpha);
            vtx(vc, m, p1.x - side.x, p1.y - side.y, p1.z - side.z, u1, 0, col, alpha);
        }
    }

    /** Polilínea en zigzag entre dos puntos (relativos), distinta cada pocos ticks. */
    private static Vec3[] jag(Vec3 a, Vec3 b, int seg, double amp, long seed) {
        Random r = new Random(seed);
        Vec3 d = b.subtract(a);
        Vec3 n1 = d.cross(Math.abs(d.y) > 0.9 * d.length() ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0));
        n1 = n1.lengthSqr() < 1.0E-8 ? new Vec3(1, 0, 0) : n1.normalize();
        Vec3 n2 = d.cross(n1);
        n2 = n2.lengthSqr() < 1.0E-8 ? new Vec3(0, 1, 0) : n2.normalize();
        Vec3[] out = new Vec3[seg + 1];
        out[0] = a;
        out[seg] = b;
        for (int i = 1; i < seg; i++) {
            double t = i / (double) seg;
            double k = amp * Math.sin(Math.PI * t) ;
            out[i] = a.add(d.scale(t)).add(n1.scale((r.nextDouble() - 0.5) * 2 * k)).add(n2.scale((r.nextDouble() - 0.5) * 2 * k));
        }
        return out;
    }

    private static void arc(VertexConsumer vc, Matrix4f m, Vec3 camL, Vec3 a, Vec3 b, int seg, double amp, long seed, float w, float alpha) {
        Vec3[] p = jag(a, b, seg, amp, seed);
        ribbon(vc, m, p, camL, w * 2.6f, AZ, alpha * 0.55f, 1);
        ribbon(vc, m, p, camL, w, CY, alpha, 1);
    }

    public static void render(PoseStack ps, MultiBufferSource.BufferSource buffers, Vec3 cam, float partial) {
        if (LIST.isEmpty() && GHOSTS.isEmpty() && AURAS.isEmpty()) {
            return;
        }
        VertexConsumer bolt = buffers.getBuffer(FxRenderTypes.additive(tex("gs_bolt")));
        VertexConsumer glow = buffers.getBuffer(FxRenderTypes.additive(tex("sf_glow")));
        VertexConsumer swirl = buffers.getBuffer(FxRenderTypes.additive(tex("gs_swirl")));
        VertexConsumer dark = buffers.getBuffer(FxRenderTypes.translucent(tex("gs_white")));
        boolean debris = false;
        for (Inst in : LIST) {
            if (in.a.distanceToSqr(cam) > 220 * 220) {
                continue;
            }
            float t = in.age + partial;
            ps.pushPose();
            ps.translate(in.a.x - cam.x, in.a.y - cam.y, in.a.z - cam.z);
            Matrix4f m = ps.last().pose();
            Vec3 camL = cam.subtract(in.a);
            Vec3 rel = in.b.subtract(in.a);
            switch (in.id) {
                case "gs_dash" -> dash(bolt, glow, m, camL, rel, in, t);
                case "gs_bolt" -> {
                    float f = 1 - t / in.life;
                    arc(bolt, m, camL, Vec3.ZERO, rel, 8, 0.5, in.seed + (int) (t / 2), 0.28f, f);
                }
                case "gs_beam" -> beam(bolt, glow, m, camL, rel, in, t);
                case "gs_flurry" -> flurry(bolt, glow, m, camL, in, t);
                case "gs_burst" -> burst(bolt, glow, m, camL, in, t);
                case "gs_crack" -> {
                    crack(bolt, dark, glow, m, camL, in, t);
                    debris = true;
                }
                case "gs_tornado" -> tornado(swirl, bolt, glow, m, camL, in, t, cam);
                case "gs_release" -> release(bolt, swirl, m, camL, in, t);
                default -> {
                }
            }
            ps.popPose();
        }
        // auras: arcos cortos alrededor del cuerpo
        ClientLevel lv = Minecraft.getInstance().level;
        if (lv != null) {
            for (Map.Entry<Integer, Aura> e : AURAS.entrySet()) {
                Entity ent = lv.getEntity(e.getKey());
                if (ent == null || ent == Minecraft.getInstance().player && Minecraft.getInstance().options.getCameraType().isFirstPerson()) {
                    continue;
                }
                Vec3 o = ent.getPosition(partial);
                ps.pushPose();
                ps.translate(o.x - cam.x, o.y - cam.y, o.z - cam.z);
                Matrix4f m = ps.last().pose();
                Vec3 camL = cam.subtract(o);
                long seed = e.getKey() * 31L + (clock / 2);
                int n = e.getValue().mode == 2 ? 6 : 4;
                Random r = new Random(seed);
                for (int i = 0; i < n; i++) {
                    Vec3 a = new Vec3((r.nextDouble() - 0.5) * 0.7, r.nextDouble() * 1.8, (r.nextDouble() - 0.5) * 0.7);
                    Vec3 b = a.add((r.nextDouble() - 0.5) * 1.8, (r.nextDouble() - 0.5) * 1.2, (r.nextDouble() - 0.5) * 1.8);
                    arc(bolt, m, camL, a, b, 5, 0.18, seed + i, 0.09f, 0.9f);
                }
                ps.popPose();
            }
        }
        // imágenes residuales
        ghosts(ps, buffers, cam, partial, bolt);
        if (debris) {
            debris(ps, cam, partial);
        }
    }

    // ---- dash: rayos azure a lo largo del recorrido ----
    private static void dash(VertexConsumer bolt, VertexConsumer glow, Matrix4f m, Vec3 camL, Vec3 rel, Inst in, float t) {
        float env = 1 - t / in.life;
        long s = in.seed + (int) (t * 0.7f);
        arc(bolt, m, camL, Vec3.ZERO, rel, 12, 0.35, s, 0.34f, env);
        for (int i = 0; i < 4; i++) {
            Vec3 off = new Vec3(Math.sin(i * 1.7 + 1) * 0.45, Math.cos(i * 2.3) * 0.5, Math.sin(i * 0.9 + 3) * 0.45);
            arc(bolt, m, camL, off, rel.add(off.scale(-0.6)), 10, 0.6, s + i * 13L, 0.16f, env * 0.85f);
        }
        // estampido: anillo y destello en el destino
        float k = ss(t / 5f);
        float rr = 0.5f + 2.6f * k;
        quadGlow(glow, m, rel, camL, rr * 1.5f, CY, env * 0.8f);
        quadGlow(glow, m, Vec3.ZERO, camL, 1.3f + k, AZ, env * 0.7f);
    }

    private static void quadGlow(VertexConsumer vc, Matrix4f m, Vec3 c, Vec3 camL, float size, float[] col, float a) {
        Vec3 f = camL.subtract(c).normalize();
        Vec3 right = f.cross(new Vec3(0, 1, 0));
        right = right.lengthSqr() < 1.0E-6 ? new Vec3(1, 0, 0) : right.normalize();
        Vec3 up = right.cross(f).normalize();
        Vec3 r = right.scale(size * 0.5);
        Vec3 u = up.scale(size * 0.5);
        vtx(vc, m, c.x - r.x - u.x, c.y - r.y - u.y, c.z - r.z - u.z, 0, 1, col, a);
        vtx(vc, m, c.x + r.x - u.x, c.y + r.y - u.y, c.z + r.z - u.z, 1, 1, col, a);
        vtx(vc, m, c.x + r.x + u.x, c.y + r.y + u.y, c.z + r.z + u.z, 1, 0, col, a);
        vtx(vc, m, c.x - r.x + u.x, c.y - r.y + u.y, c.z - r.z + u.z, 0, 0, col, a);
    }

    // ---- rayo cinético ----
    private static void beam(VertexConsumer bolt, VertexConsumer glow, Matrix4f m, Vec3 camL, Vec3 rel, Inst in, float t) {
        float radius = in.follow / 100f;
        float env = 1 - ss((t - 2) / (in.life - 2f));
        float grow = ss(t / 2f);
        float w = Math.max(0.12f, radius * 2.2f) * env * grow;
        Vec3[] axis = {Vec3.ZERO, rel.scale(0.25), rel.scale(0.5), rel.scale(0.75), rel};
        ribbon(bolt, m, axis, camL, w * 1.6f, AZ, 0.5f * env, 1);
        ribbon(bolt, m, axis, camL, w, CY, 0.6f * env, 1);
        ribbon(bolt, m, axis, camL, w * 0.4f, new float[]{0.8f, 0.95f, 1f}, 0.55f * env, 1);
        long s = in.seed + (int) t;
        int n = radius > 0.5f ? 5 : 2;
        Vec3 d = rel.normalize();
        Vec3 n1 = d.cross(new Vec3(0, 1, 0));
        n1 = n1.lengthSqr() < 1.0E-6 ? new Vec3(1, 0, 0) : n1.normalize();
        Vec3 n2 = d.cross(n1).normalize();
        for (int i = 0; i < n; i++) {
            double ang = i * Math.PI * 2 / n + t * 1.3;
            double rr = radius * 0.9 + 0.15;
            Vec3 off = n1.scale(Math.cos(ang) * rr).add(n2.scale(Math.sin(ang) * rr));
            arc(bolt, m, camL, off, rel.add(off), 18, 0.35 + radius * 0.3, s + i * 7L, 0.09f + radius * 0.06f, 0.9f * env);
        }
        quadGlow(glow, m, Vec3.ZERO, camL, (0.8f + radius * 3.2f) * env, CY, 0.9f * env);
        quadGlow(glow, m, rel, camL, (0.6f + radius * 4f) * env, AZ, 0.8f * env);
    }

    // ---- mil golpes: tajos de rayo alrededor del objetivo ----
    private static void flurry(VertexConsumer bolt, VertexConsumer glow, Matrix4f m, Vec3 camL, Inst in, float t) {
        float env = Math.min(ss(t / 2f), 1 - ss((t - (in.life - 8)) / 8f));
        Random r = new Random(in.seed + (int) (t * 1.5f));
        for (int i = 0; i < 9; i++) {
            Vec3 d = new Vec3(r.nextDouble() - 0.5, r.nextDouble() - 0.5, r.nextDouble() - 0.5).normalize().scale(1.4 + r.nextDouble());
            arc(bolt, m, camL, d, d.scale(-1), 7, 0.35, in.seed + i * 5L + (int) (t * 1.5f), 0.12f, env);
        }
        quadGlow(glow, m, Vec3.ZERO, camL, (1.6f + (float) Math.sin(t * 2.5f) * 0.4f) * env * 2f, CY, 0.7f * env);
    }

    // ---- destello del uppercut ----
    private static void burst(VertexConsumer bolt, VertexConsumer glow, Matrix4f m, Vec3 camL, Inst in, float t) {
        float env = 1 - t / in.life;
        quadGlow(glow, m, Vec3.ZERO, camL, 6f * ss(t / 3f) * env + 1f, new float[]{1, 1, 1}, env);
        quadGlow(glow, m, Vec3.ZERO, camL, 9f * ss(t / 6f) * env, AZ, env * 0.8f);
        Random r = new Random(in.seed);
        for (int i = 0; i < 8; i++) {
            Vec3 d = new Vec3(r.nextDouble() - 0.5, r.nextDouble() * 0.9, r.nextDouble() - 0.5).normalize().scale(2.5 + r.nextDouble() * 3.0);
            arc(bolt, m, camL, Vec3.ZERO, d.scale(ss(t / 4f)), 6, 0.4, in.seed + i, 0.14f, env);
        }
    }

    // ---- grietas del suelo ----
    private static void crack(VertexConsumer bolt, VertexConsumer dark, VertexConsumer glow, Matrix4f m, Vec3 camL, Inst in, float t) {
        if (in.cracks == null) {
            return;
        }
        float spread = ss(t / 5f);
        float fade = 1 - ss((t - (in.life - 25)) / 25f);
        float hot = 1 - ss(t / 36f);
        for (Vec3[] c : in.cracks) {
            int n = Math.max(2, Math.round(c.length * spread));
            Vec3[] pts = new Vec3[n];
            for (int i = 0; i < n; i++) {
                pts[i] = c[i].subtract(in.a);
            }
            flatRibbon(dark, m, pts, 0.34f, new float[]{0.03f, 0.03f, 0.05f}, 0.9f * fade);
            flatRibbon(dark, m, pts, 0.15f, new float[]{0.0f, 0.0f, 0.0f}, 0.95f * fade);
            if (hot > 0.02f) {
                Vec3[] up = new Vec3[n];
                for (int i = 0; i < n; i++) {
                    up[i] = pts[i].add(0, 0.03, 0);
                }
                ribbon(bolt, m, up, camL, 0.2f, CY, hot * fade, 1);
            }
        }
        // onda expansiva: anillo en el suelo y destello
        float k = ss(t / 10f);
        if (t < 14) {
            float env = 1 - t / 14f;
            ring(glow, m, 0.15, 0.6f + 7f * k, 0.5f * env + 0.2f, new float[]{CY[0], CY[1], CY[2]}, env);
            quadGlow(glow, m, new Vec3(0, 0.6, 0), camL, 5.5f * env, CY, env);
        }
    }

    /** Cinta tendida sobre el suelo (no mira a la cámara). */
    private static void flatRibbon(VertexConsumer vc, Matrix4f m, Vec3[] pts, float width, float[] col, float a) {
        for (int i = 0; i < pts.length - 1; i++) {
            Vec3 d = pts[i + 1].subtract(pts[i]);
            Vec3 side = new Vec3(-d.z, 0, d.x);
            if (side.lengthSqr() < 1.0E-8) {
                continue;
            }
            side = side.normalize().scale(width * (1 - i / (float) pts.length * 0.7f) * 0.5);
            Vec3 p0 = pts[i];
            Vec3 p1 = pts[i + 1];
            vtx(vc, m, p0.x - side.x, p0.y, p0.z - side.z, 0, 0, col, a);
            vtx(vc, m, p0.x + side.x, p0.y, p0.z + side.z, 1, 0, col, a);
            vtx(vc, m, p1.x + side.x, p1.y, p1.z + side.z, 1, 1, col, a);
            vtx(vc, m, p1.x - side.x, p1.y, p1.z - side.z, 0, 1, col, a);
        }
    }

    private static void ring(VertexConsumer vc, Matrix4f m, double y, float radius, float width, float[] col, float a) {
        int n = 56;
        for (int i = 0; i < n; i++) {
            double a0 = i * Math.PI * 2 / n;
            double a1 = (i + 1) * Math.PI * 2 / n;
            double r0 = radius - width * 0.5;
            double r1 = radius + width * 0.5;
            vtx(vc, m, Math.cos(a0) * r0, y, Math.sin(a0) * r0, 0, 0, col, a);
            vtx(vc, m, Math.cos(a0) * r1, y, Math.sin(a0) * r1, 0, 1, col, a);
            vtx(vc, m, Math.cos(a1) * r1, y, Math.sin(a1) * r1, 1, 1, col, a);
            vtx(vc, m, Math.cos(a1) * r0, y, Math.sin(a1) * r0, 1, 0, col, a);
        }
    }

    /** Restos de bloques levantados por la fisura (solo visual). */
    private static void debris(PoseStack ps, Vec3 cam, float partial) {
        MultiBufferSource.BufferSource main = Minecraft.getInstance().renderBuffers().bufferSource();
        for (Inst in : LIST) {
            if (!in.id.equals("gs_crack") || in.debris == null || in.a.distanceToSqr(cam) > 90 * 90) {
                continue;
            }
            float t = in.age + partial;
            float sink = 1 - ss((t - (in.life - 20)) / 20f);
            for (float[] d : in.debris) {
                float ang = d[0];
                float rad = d[1] * ss(t / 4f);
                float size = d[2];
                float peak = d[3];
                // sube con un arco y se asienta inclinado
                float flight = Mth.clamp(t / 14f, 0, 1);
                float y = (float) (Math.sin(flight * Math.PI) * peak) + d[7] * ss((t - 10) / 6f);
                ps.pushPose();
                ps.translate(in.a.x - cam.x + Math.cos(ang) * rad, in.a.y - cam.y + y - (1 - sink) * size * 1.2f,
                        in.a.z - cam.z + Math.sin(ang) * rad);
                ps.mulPose(Axis.YP.rotationDegrees(d[4]));
                ps.mulPose(Axis.XP.rotationDegrees(d[5] * (0.4f + flight * 0.6f)));
                ps.mulPose(Axis.ZP.rotationDegrees(d[6] * (0.4f + flight * 0.6f)));
                ps.scale(size, size * 0.8f, size);
                ps.translate(-0.5, 0, -0.5);
                Minecraft.getInstance().getBlockRenderer().renderSingleBlock(in.ground, ps, main,
                        LightTexture.pack(12, 12), OverlayTexture.NO_OVERLAY);
                ps.popPose();
            }
        }
        main.endBatch(RenderType.solid());
        main.endBatch(RenderType.cutout());
        main.endBatch(RenderType.cutoutMipped());
        main.endBatch(RenderType.translucent());
    }

    // ---- torbellino ----
    private static void tornado(VertexConsumer swirl, VertexConsumer bolt, VertexConsumer glow, Matrix4f m, Vec3 camL, Inst in, float t, Vec3 cam) {
        float g = grow(t);
        float rv = 3f + (TORNADO_MAX - 3f) * g;
        float collapse = t > RELEASE ? 1 - ss((t - RELEASE) / 16f) : 1;
        float intro = ss((t - 4) / 12f);
        float env = collapse * intro;
        if (env < 0.01f) {
            return;
        }
        float height = (float) in.b.y;
        float[] radMul = {1.0f, 0.8f, 0.6f, 0.38f};
        float[] spin = {0.20f, -0.28f, 0.40f, -0.55f};
        float[] alpha = {0.24f, 0.2f, 0.24f, 0.36f};
        float[][] cols = {AZ, CY, AZ, {0.85f, 0.96f, 1.0f}};
        int NT = 44;
        int NH = 18;
        float energy = ss((g - 0.45f) / 0.4f);
        for (int layer = 0; layer < 4; layer++) {
            float rm = radMul[layer];
            for (int j = 0; j < NH; j++) {
                float h0 = j / (float) NH;
                float h1 = (j + 1) / (float) NH;
                for (int i = 0; i < NT; i++) {
                    float th0 = i / (float) NT * 6.2832f;
                    float th1 = (i + 1) / (float) NT * 6.2832f;
                    float[] c = cols[layer];
                    float[] cc = {Mth.lerp(energy * 0.25f, c[0], 0.5f), Mth.lerp(energy * 0.2f, c[1], 0.9f), 1f};
                    emitCell(swirl, m, rv * rm, height, h0, h1, th0, th1, t, spin[layer], layer, i, NT, cc, alpha[layer] * env, in.seed);
                }
            }
        }
        // base: nube de polvo y destello
        quadGlow(glow, m, new Vec3(0, 1.5, 0), camL, rv * 2.2f * env, AZ, 0.25f * env);
        // rayos: más y más a partir de la mitad
        int n = (int) (3 + 22 * energy);
        long s = in.seed + (int) (t / 2);
        Random r = new Random(s);
        for (int i = 0; i < n; i++) {
            double th = r.nextDouble() * Math.PI * 2 + t * 0.05;
            float h = r.nextFloat();
            double rad = wallRadius(rv, h) * (0.6 + r.nextDouble() * 0.5);
            Vec3 a = new Vec3(Math.cos(th) * rad, h * height, Math.sin(th) * rad);
            Vec3 b;
            if (r.nextFloat() < 0.4f * energy) {
                double rr = rv + 6 + r.nextDouble() * 34;
                double th2 = th + (r.nextDouble() - 0.5) * 0.6;
                b = new Vec3(Math.cos(th2) * rr, 0.2, Math.sin(th2) * rr);
            } else {
                double th2 = th + (r.nextDouble() - 0.5) * 1.1;
                float h2 = Mth.clamp(h + (r.nextFloat() - 0.5f) * 0.5f, 0, 1);
                double rad2 = wallRadius(rv, h2) * (0.6 + r.nextDouble() * 0.5);
                b = new Vec3(Math.cos(th2) * rad2, h2 * height, Math.sin(th2) * rad2);
            }
            arc(bolt, m, camL, a, b, 9, a.distanceTo(b) * 0.12, s + i * 17L, 0.55f + rv * 0.012f, env * (0.55f + 0.45f * energy));
        }
        // columna central de energía
        Vec3[] core = new Vec3[8];
        Random rc = new Random(s + 99);
        for (int i = 0; i < 8; i++) {
            core[i] = new Vec3((rc.nextDouble() - 0.5) * rv * 0.12, i / 7f * height, (rc.nextDouble() - 0.5) * rv * 0.12);
        }
        ribbon(bolt, m, core, camL, 1.2f + rv * 0.03f, CY, 0.6f * env, 1);
    }

    private static double wallRadius(float rv, float h) {
        return rv * (0.14 + 0.86 * Math.pow(h, 1.1));
    }

    private static void emitCell(VertexConsumer vc, Matrix4f m, float rv, float height, float h0, float h1, float th0, float th1,
                                 float t, float spin, int layer, int i, int NT, float[] col, float a, long seed) {
        float tw0 = h0 * 3.4f + t * spin;
        float tw1 = h1 * 3.4f + t * spin;
        double r0 = wallRadius(rv, h0);
        double r1 = wallRadius(rv, h1);
        float f0 = (float) Math.sin(Math.PI * Math.pow(Mth.clamp(h0, 0.001f, 0.999f), 0.8));
        float f1 = (float) Math.sin(Math.PI * Math.pow(Mth.clamp(h1, 0.001f, 0.999f), 0.8));
        float wob0 = (float) (Math.sin(h0 * 5 + t * 0.07f) * rv * 0.05 * h0);
        float wob1 = (float) (Math.sin(h1 * 5 + t * 0.07f) * rv * 0.05 * h1);
        float u0 = i / (float) NT * 3f;
        float u1 = (i + 1) / (float) NT * 3f;
        float vs = t * 0.03f * (layer % 2 == 0 ? 1 : -1);
        float v0 = h0 * 2f - vs + layer * 0.31f;
        float v1 = h1 * 2f - vs + layer * 0.31f;
        float aa0 = a * (0.25f + 0.75f * (float) Math.sqrt(f0)) * (0.5f + 0.5f * h0);
        float aa1 = a * (0.25f + 0.75f * (float) Math.sqrt(f1)) * (0.5f + 0.5f * h1);
        if (h0 < 0.04f) {
            aa0 *= 0.6f;
        }
        vtx(vc, m, Math.cos(th0 + tw0) * r0 + wob0, h0 * height, Math.sin(th0 + tw0) * r0, u0, v0, col, aa0);
        vtx(vc, m, Math.cos(th1 + tw0) * r0 + wob0, h0 * height, Math.sin(th1 + tw0) * r0, u1, v0, col, aa0);
        vtx(vc, m, Math.cos(th1 + tw1) * r1 + wob1, h1 * height, Math.sin(th1 + tw1) * r1, u1, v1, col, aa1);
        vtx(vc, m, Math.cos(th0 + tw1) * r1 + wob1, h1 * height, Math.sin(th0 + tw1) * r1, u0, v1, col, aa1);
    }

    private static void release(VertexConsumer bolt, VertexConsumer swirl, Matrix4f m, Vec3 camL, Inst in, float t) {
        float env = 1 - t / in.life;
        float rr = (float) in.b.x * 1.7f * ss(t / 30f);
        ring(bolt, m, 0.3, rr, 2.5f + 3f * env, CY, env);
        ring(bolt, m, 0.6, rr * 0.85f, 1.2f, new float[]{1, 1, 1}, env);
        Random r = new Random(in.seed);
        for (int i = 0; i < 14; i++) {
            double ang = r.nextDouble() * Math.PI * 2;
            Vec3 e = new Vec3(Math.cos(ang) * rr, 0.5, Math.sin(ang) * rr);
            arc(bolt, m, camL, e.scale(0.6), e, 8, 3.0, in.seed + i + (int) (t / 2), 0.7f, env);
        }
    }

    // ================================================================== imágenes residuales

    private static void ensureModels() {
        if (modelWide == null) {
            var set = Minecraft.getInstance().getEntityModels();
            modelWide = new PlayerModel<>(set.bakeLayer(ModelLayers.PLAYER), false);
            modelSlim = new PlayerModel<>(set.bakeLayer(ModelLayers.PLAYER_SLIM), true);
        }
    }

    private static void applyPose(PlayerModel<AbstractClientPlayer> mo, Ghost g, float t) {
        float rad = (float) (Math.PI / 180);
        mo.young = false;
        mo.crouching = false;
        mo.riding = false;
        mo.attackTime = 0;
        mo.swimAmount = 0;
        mo.head.xRot = 0;
        mo.head.yRot = 0;
        mo.head.zRot = 0;
        mo.body.xRot = 0;
        mo.body.yRot = 0;
        mo.body.zRot = 0;
        mo.rightArm.setPos(-5, 2, 0);
        mo.leftArm.setPos(5, 2, 0);
        mo.rightArm.xRot = mo.leftArm.xRot = mo.rightArm.yRot = mo.leftArm.yRot = mo.rightArm.zRot = mo.leftArm.zRot = 0;
        mo.rightLeg.xRot = mo.leftLeg.xRot = mo.rightLeg.yRot = mo.leftLeg.yRot = 0;
        mo.rightLeg.zRot = mo.leftLeg.zRot = 0;
        Random r = new Random(g.seed);
        switch (g.pose) {
            case 0 -> {
                mo.head.xRot = -14 * rad;
                mo.body.xRot = 20 * rad;
                mo.rightArm.xRot = 55 * rad;
                mo.leftArm.xRot = -45 * rad;
                mo.rightLeg.xRot = -45 * rad;
                mo.leftLeg.xRot = 35 * rad;
            }
            case 2 -> {
                // uppercut lento: se agacha y sube el puño
                float p = Mth.clamp(t / 10f, 0, 1);
                float punch = ss((t - 9) / 3f);
                mo.body.xRot = (30 - 50 * punch) * rad;
                mo.head.xRot = -20 * rad;
                mo.rightArm.xRot = Mth.lerp(punch, 50 * p, -170) * rad;
                mo.rightArm.zRot = 0.1f;
                mo.leftArm.xRot = -40 * rad;
                mo.rightLeg.xRot = -35 * rad;
                mo.leftLeg.xRot = 28 * rad;
            }
            case 3 -> {
                mo.rightArm.xRot = mo.leftArm.xRot = -170 * rad;
            }
            case 7 -> {
                // salida de carrera (relativa al cuerpo inclinado en ghosts())
                mo.head.xRot = -52 * rad;
                mo.rightArm.xRot = 60 * rad;
                mo.leftArm.xRot = 60 * rad;
                mo.rightArm.zRot = -0.16f;
                mo.leftArm.zRot = 0.16f;
                mo.rightLeg.xRot = -108 * rad;
                mo.leftLeg.xRot = -18 * rad;
            }
            case 4 -> {
                mo.body.xRot = 22 * rad;
                mo.body.yRot = (r.nextFloat() - 0.5f) * 1.2f;
                mo.rightArm.xRot = (-70 - r.nextFloat() * 40) * rad;
                mo.rightArm.yRot = (r.nextFloat() - 0.5f) * 0.8f;
                mo.leftArm.xRot = (-30 - r.nextFloat() * 70) * rad;
                mo.rightLeg.xRot = -(20 + r.nextFloat() * 30) * rad;
                mo.leftLeg.xRot = (20 + r.nextFloat() * 30) * rad;
            }
            default -> {
                // salto lateral
                float s = g.pose == 5 ? 1 : -1;
                mo.body.zRot = s * 0.22f;
                mo.rightArm.zRot = 0.9f;
                mo.leftArm.zRot = -0.9f;
                mo.rightArm.xRot = -50 * rad;
                mo.leftLeg.zRot = -0.3f;
                mo.rightLeg.zRot = 0.3f;
                mo.rightLeg.xRot = -20 * rad;
            }
        }
        mo.hat.copyFrom(mo.head);
        mo.jacket.copyFrom(mo.body);
        mo.leftSleeve.copyFrom(mo.leftArm);
        mo.rightSleeve.copyFrom(mo.rightArm);
        mo.leftPants.copyFrom(mo.leftLeg);
        mo.rightPants.copyFrom(mo.rightLeg);
    }

    private static void ghosts(PoseStack ps, MultiBufferSource.BufferSource fx, Vec3 cam, float partial, VertexConsumer bolt) {
        if (GHOSTS.isEmpty()) {
            return;
        }
        ensureModels();
        MultiBufferSource.BufferSource main = Minecraft.getInstance().renderBuffers().bufferSource();
        ResourceLocation white = tex("gs_white");
        VertexConsumer streak = fx.getBuffer(FxRenderTypes.translucent(tex("gs_streak")));
        for (Ghost g : GHOSTS) {
            if (g.delay > 0 || g.skin == null || g.pos.distanceToSqr(cam) > 130 * 130) {
                continue;
            }
            float t = g.age + partial;
            float life = Math.max(1, g.life);
            float f = Mth.clamp(1 - t / life, 0, 1);
            float a = (float) Math.pow(f, 1.1) * 0.62f;
            if (a < 0.02f) {
                continue;
            }
            PlayerModel<AbstractClientPlayer> mo = g.slim ? modelSlim : modelWide;
            applyPose(mo, g, t);
            // tinte azul -> morado
            float[] c = {Mth.lerp(g.tint, 0.35f, 0.62f), Mth.lerp(g.tint, 0.62f, 0.36f), 1.0f};
            for (int pass = 0; pass < 2; pass++) {
                ps.pushPose();
                ps.translate(g.pos.x - cam.x, g.pos.y - cam.y, g.pos.z - cam.z);
                if (g.pose == 7) {
                    crouch(ps, g.yaw);
                }
                ps.mulPose(Axis.YP.rotationDegrees(180f - g.yaw));
                float sc = (pass == 0 ? 1f : 1.012f) * 0.9375f;
                ps.scale(-sc, -sc, sc);
                ps.translate(0, -1.501f, 0);
                VertexConsumer vc = pass == 0 ? main.getBuffer(RenderType.entityTranslucent(g.skin))
                        : main.getBuffer(RenderType.entityTranslucentEmissive(white));
                float aa = pass == 0 ? a : a * 0.45f;
                mo.renderToBuffer(ps, vc, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, c[0] * (pass == 0 ? 0.9f : 1f), c[1], c[2], aa);
                ps.popPose();
            }
            // estelas oscuras alrededor (como en la referencia)
            Random r = new Random(g.seed);
            Vec3 o = g.pos.subtract(cam);
            Vec3 camL = cam.subtract(g.pos);
            Matrix4f m = ps.last().pose();
            for (int i = 0; i < 6; i++) {
                double ox = (r.nextDouble() - 0.5) * 1.3;
                double oz = (r.nextDouble() - 0.5) * 0.9;
                float hgt = 1.2f + r.nextFloat() * 1.6f;
                Vec3 base = new Vec3(o.x + ox, o.y + r.nextFloat() * 0.3, o.z + oz);
                Vec3 side = new Vec3(camL.z, 0, -camL.x);
                side = side.lengthSqr() < 1.0E-6 ? new Vec3(1, 0, 0) : side.normalize().scale(0.08 + r.nextDouble() * 0.12);
                float[] dk = {0.05f, 0.08f, 0.2f};
                vtx(streak, m, base.x - side.x, base.y, base.z - side.z, 0, 0, dk, a * 1.2f);
                vtx(streak, m, base.x + side.x, base.y, base.z + side.z, 1, 0, dk, a * 1.2f);
                vtx(streak, m, base.x + side.x, base.y + hgt, base.z + side.z, 1, 1, dk, 0f);
                vtx(streak, m, base.x - side.x, base.y + hgt, base.z - side.z, 0, 1, dk, 0f);
            }
        }
        main.endBatch();
    }

    private GodspeedFx() {
    }
}
