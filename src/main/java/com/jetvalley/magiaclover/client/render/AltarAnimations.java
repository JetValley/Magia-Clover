package com.jetvalley.magiaclover.client.render;

import com.jetvalley.magiaclover.item.GrimoireItem;
import com.jetvalley.magiaclover.magic.BookType;
import com.jetvalley.magiaclover.network.AltarAnimPacket;
import com.jetvalley.magiaclover.registry.ModItems;
import com.jetvalley.magiaclover.registry.ModSounds;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * Animación del altar, toda en el cliente: salen libros de los estantes, vuelan por la sala, se detienen,
 * se desvanecen todos menos el elegido, que baja hacia el jugador mostrando primero su rareza y al final su tipo.
 */
public final class AltarAnimations {
    private static final int BOOKS = 12;
    private static final int T_CONVERGE = 80;
    private static final int T_HOVER = 110;
    private static final int T_DESCEND = 120;
    private static final int T_RARITY = 135;
    private static final int T_TYPE = 150;
    private static final int T_END = 172;

    private static final class Book {
        double delay;
        double radius;
        double height;
        double speed;
        double phase;
        double wobble;
        Vec3 src;
    }

    private static final class Anim {
        final AltarAnimPacket packet;
        final Vec3 center;
        final Book[] books = new Book[BOOKS];
        final ItemStack mystery;
        final ItemStack rarity;
        final ItemStack finalBook;
        int age;

        Anim(AltarAnimPacket p) {
            this.packet = p;
            this.center = new Vec3(p.altar.getX() + 0.5, p.altar.getY() + 1.1, p.altar.getZ() + 0.5);
            Random r = new Random(p.seed);
            for (int i = 0; i < BOOKS; i++) {
                Book b = new Book();
                b.delay = i * 2.2;
                b.radius = 2.4 + r.nextDouble() * 3.0;
                b.height = 0.9 + r.nextDouble() * 3.2;
                b.speed = (0.07 + r.nextDouble() * 0.07) * (r.nextBoolean() ? 1 : -1);
                b.phase = r.nextDouble() * Math.PI * 2;
                b.wobble = r.nextDouble() * 6.0;
                if (p.shelves.isEmpty()) {
                    double a = i * Math.PI * 2 / BOOKS;
                    b.src = center.add(Math.cos(a) * 2.6, -0.6, Math.sin(a) * 2.6);
                } else {
                    BlockPos s = p.shelves.get(i % p.shelves.size());
                    b.src = Vec3.atCenterOf(s);
                }
                books[i] = b;
            }
            this.mystery = new ItemStack(ModItems.GRIMOIRE.get());
            this.rarity = new ItemStack(ModItems.GRIMOIRE.get());
            CompoundTag tag = this.rarity.getOrCreateTag();
            tag.putInt("leaves", p.leaves);
            BookType type = BookType.byId(p.book);
            this.finalBook = type == null ? mystery : GrimoireItem.make(type, p.leaves);
        }
    }

    private static final List<Anim> ANIMS = new ArrayList<>();
    private static final DustParticleOptions GOLD = new DustParticleOptions(new Vector3f(1.0f, 0.85f, 0.2f), 1.4f);
    private static final DustParticleOptions MINT = new DustParticleOptions(new Vector3f(0.4f, 0.95f, 0.5f), 1.3f);

    public static void start(AltarAnimPacket packet) {
        ANIMS.add(new Anim(packet));
    }

    public static void clear() {
        ANIMS.clear();
    }

    private static double smooth(double x) {
        x = Mth.clamp(x, 0.0, 1.0);
        return x * x * (3.0 - 2.0 * x);
    }

    /** Ángulo acumulado: acelera mientras vuelan y se frena al converger. */
    private static double angle(Book b, double t) {
        double g = 0;
        for (double k = 0; k < t; k += 1.0) {
            double step = Math.min(1.0, t - k);
            double speed = (1.0 + k / 60.0) * (1.0 - smooth((k - T_CONVERGE) / 30.0));
            g += speed * step;
        }
        return b.phase + b.speed * g;
    }

    private static Vec3 flight(Anim a, int i, double t) {
        Book b = a.books[i];
        double s = smooth((t - T_CONVERGE) / 30.0);
        double r = Mth.lerp(s, b.radius, 1.9);
        double h = Mth.lerp(s, b.height, 2.1 + 0.3 * Math.sin(i));
        double bob = 0.35 * Math.sin(t * 0.11 + b.wobble) * (1.0 - s) + (t > T_HOVER ? 0.07 * Math.sin(t * 0.2 + i) : 0.0);
        double ang = angle(b, t);
        return a.center.add(Math.cos(ang) * r, h + bob, Math.sin(ang) * r);
    }

    private static Vec3 playerTarget(Anim a, float partial) {
        Minecraft mc = Minecraft.getInstance();
        Player p = mc.level == null ? null : mc.level.getPlayerByUUID(a.packet.player);
        if (p == null) {
            return a.center.add(0, 0.5, 0);
        }
        Vec3 eye = p.getEyePosition(partial);
        Vec3 look = p.getViewVector(partial);
        return eye.add(look.scale(0.9)).add(0, -0.45, 0);
    }

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            ANIMS.clear();
            return;
        }
        Iterator<Anim> it = ANIMS.iterator();
        while (it.hasNext()) {
            Anim a = it.next();
            tickOne(mc, a);
            a.age++;
            if (a.age >= T_END) {
                it.remove();
            }
        }
    }

    private static void sound(Minecraft mc, Vec3 pos, net.minecraft.sounds.SoundEvent ev, float vol, float pitch) {
        mc.level.playLocalSound(pos.x, pos.y, pos.z, ev, SoundSource.BLOCKS, vol, pitch, false);
    }

    private static void tickOne(Minecraft mc, Anim a) {
        Random r = new Random();
        int t = a.age;
        if (t == 0) {
            sound(mc, a.center, SoundEvents.ENCHANTMENT_TABLE_USE, 1.5f, 0.7f);
        }
        for (int i = 0; i < BOOKS; i++) {
            Book b = a.books[i];
            if (t == (int) b.delay) {
                mc.level.playLocalSound(b.src.x, b.src.y, b.src.z, SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS,
                        1.0f, 0.8f + r.nextFloat() * 0.5f, false);
                for (int k = 0; k < 8; k++) {
                    mc.level.addParticle(ParticleTypes.ENCHANT, b.src.x, b.src.y, b.src.z,
                            (r.nextDouble() - 0.5) * 0.6, r.nextDouble() * 0.5, (r.nextDouble() - 0.5) * 0.6);
                }
            }
            boolean visible = t >= b.delay && (i == 0 || t < 135);
            if (visible && r.nextFloat() < 0.35f && t < T_DESCEND + 20) {
                Vec3 p = position(a, i, t, 0.0f);
                if (p != null) {
                    mc.level.addParticle(i % 3 == 0 ? ParticleTypes.END_ROD : ParticleTypes.ENCHANT, p.x, p.y, p.z,
                            (r.nextDouble() - 0.5) * 0.05, -0.02, (r.nextDouble() - 0.5) * 0.05);
                }
            }
        }
        if (t == 125) {
            for (int i = 1; i < BOOKS; i++) {
                Vec3 p = position(a, i, t, 0.0f);
                if (p == null) {
                    continue;
                }
                for (int k = 0; k < 10; k++) {
                    mc.level.addParticle(ParticleTypes.ENCHANT, p.x, p.y, p.z,
                            (r.nextDouble() - 0.5) * 0.8, r.nextDouble() * 0.6, (r.nextDouble() - 0.5) * 0.8);
                }
            }
            sound(mc, a.center.add(0, 2, 0), SoundEvents.AMETHYST_BLOCK_RESONATE, 1.5f, 0.8f);
        }
        Vec3 chosen = position(a, 0, t, 0.0f);
        if (chosen != null && t >= T_RARITY) {
            boolean four = a.packet.leaves >= 4;
            int n = four ? 4 : 2;
            for (int k = 0; k < n; k++) {
                mc.level.addParticle(four ? GOLD : MINT, chosen.x + (r.nextDouble() - 0.5) * 0.6,
                        chosen.y + (r.nextDouble() - 0.5) * 0.6, chosen.z + (r.nextDouble() - 0.5) * 0.6, 0, 0.03, 0);
            }
        }
        if (t == T_RARITY && chosen != null) {
            if (a.packet.leaves >= 4) {
                sound(mc, chosen, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.4f, 1.0f);
                for (int k = 0; k < 40; k++) {
                    mc.level.addParticle(ParticleTypes.END_ROD, chosen.x, chosen.y, chosen.z,
                            (r.nextDouble() - 0.5) * 0.4, (r.nextDouble() - 0.3) * 0.4, (r.nextDouble() - 0.5) * 0.4);
                }
            } else {
                sound(mc, chosen, SoundEvents.AMETHYST_BLOCK_CHIME, 1.6f, 1.2f);
            }
            Player me = mc.player;
            if (me != null && me.getUUID().equals(a.packet.player)) {
                mc.gui.setOverlayMessage(Component.literal(a.packet.leaves >= 4
                        ? "¡Un trébol de CUATRO hojas!" : "Un trébol de tres hojas"), false);
            }
        }
        if (t == T_TYPE && chosen != null) {
            BookType type = BookType.byId(a.packet.book);
            if (type == BookType.CUERVOS) {
                sound(mc, chosen, ModSounds.CROW_CAW.get(), 1.6f, 0.9f);
                for (int k = 0; k < 25; k++) {
                    mc.level.addParticle(ParticleTypes.SMOKE, chosen.x, chosen.y, chosen.z,
                            (r.nextDouble() - 0.5) * 0.3, r.nextDouble() * 0.2, (r.nextDouble() - 0.5) * 0.3);
                }
            } else if (type == BookType.REY_MALDITO) {
                sound(mc, chosen, SoundEvents.WITHER_AMBIENT, 1.2f, 0.7f);
                for (int k = 0; k < 25; k++) {
                    mc.level.addParticle(ParticleTypes.SOUL_FIRE_FLAME, chosen.x, chosen.y, chosen.z,
                            (r.nextDouble() - 0.5) * 0.3, r.nextDouble() * 0.3, (r.nextDouble() - 0.5) * 0.3);
                }
            } else if (type == BookType.AGUA) {
                sound(mc, chosen, SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT, 1.4f, 1.0f);
                for (int k = 0; k < 25; k++) {
                    mc.level.addParticle(ParticleTypes.SPLASH, chosen.x, chosen.y, chosen.z,
                            (r.nextDouble() - 0.5) * 0.3, r.nextDouble() * 0.3, (r.nextDouble() - 0.5) * 0.3);
                }
            } else if (type == BookType.BARAJA) {
                sound(mc, chosen, SoundEvents.AMETHYST_BLOCK_CHIME, 1.4f, 1.3f);
                for (int k = 0; k < 25; k++) {
                    mc.level.addParticle(ParticleTypes.FIREWORK, chosen.x, chosen.y, chosen.z,
                            (r.nextDouble() - 0.5) * 0.3, r.nextDouble() * 0.3, (r.nextDouble() - 0.5) * 0.3);
                }
            } else if (type == BookType.GODSPEED) {
                sound(mc, chosen, ModSounds.GS_ZAP.get(), 1.4f, 1.0f);
                for (int k = 0; k < 25; k++) {
                    mc.level.addParticle(ParticleTypes.ELECTRIC_SPARK, chosen.x, chosen.y, chosen.z,
                            (r.nextDouble() - 0.5) * 0.6, r.nextDouble() * 0.4, (r.nextDouble() - 0.5) * 0.6);
                }
            } else {
                sound(mc, chosen, SoundEvents.BIG_DRIPLEAF_PLACE, 1.6f, 0.8f);
                for (int k = 0; k < 25; k++) {
                    mc.level.addParticle(ParticleTypes.HAPPY_VILLAGER, chosen.x + (r.nextDouble() - 0.5),
                            chosen.y + (r.nextDouble() - 0.5), chosen.z + (r.nextDouble() - 0.5), 0, 0.02, 0);
                }
            }
        }
    }

    /** Posición del libro i en el instante t, o null si no se ve. */
    private static Vec3 position(Anim a, int i, double t, float partial) {
        Book b = a.books[i];
        double te = t - b.delay;
        if (te < 0) {
            return null;
        }
        if (i != 0 && t >= 135) {
            return null;
        }
        if (i == 0 && t >= T_END - 2) {
            return null;
        }
        Vec3 flightPos = flight(a, i, Math.min(t, T_DESCEND));
        Vec3 pos;
        if (te < 30) {
            Vec3 out = new Vec3(a.center.x - b.src.x, 0, a.center.z - b.src.z);
            out = out.lengthSqr() < 1.0E-4 ? new Vec3(0, 0, 1) : out.normalize();
            Vec3 slid = b.src.add(out.scale(0.75 * smooth(te / 14.0))).add(0, 0.2 * smooth(te / 14.0), 0);
            Vec3 slidEnd = b.src.add(out.scale(0.75)).add(0, 0.2, 0);
            pos = te < 14 ? slid : slidEnd.lerp(flightPos, smooth((te - 14) / 16.0));
        } else {
            pos = flightPos;
        }
        if (i == 0 && t >= T_DESCEND) {
            double e = smooth((t - T_DESCEND) / (T_END - 2 - T_DESCEND));
            Vec3 target = playerTarget(a, partial);
            pos = pos.lerp(target, e).add(0, Math.sin(e * Math.PI) * 0.6, 0);
        }
        return pos;
    }

    private static ItemStack stackFor(Anim a, int i, double t) {
        if (i != 0 || t < T_RARITY) {
            return a.mystery;
        }
        return t < T_TYPE ? a.rarity : a.finalBook;
    }

    public static void render(PoseStack ps, MultiBufferSource.BufferSource buffers, Vec3 cam, float partial) {
        if (ANIMS.isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        for (Anim a : ANIMS) {
            double t = a.age + partial;
            for (int i = 0; i < BOOKS; i++) {
                Vec3 p = position(a, i, t, partial);
                if (p == null) {
                    continue;
                }
                Book b = a.books[i];
                double te = t - b.delay;
                double scale = 0.5 + 0.2 * smooth(te / 14.0);
                double spin = t * 9.0 + i * 31.0;
                double faceCenter = Math.toDegrees(Math.atan2(a.center.x - p.x, a.center.z - p.z)) + 180.0;
                double settle = smooth((t - T_CONVERGE) / 30.0);
                double yaw = Mth.lerp(settle, spin, faceCenter);
                double roll = 18.0 * Math.sin(t * 0.25 + i) * (1.0 - settle);
                if (i != 0 && t >= T_DESCEND) {
                    double vanish = smooth((t - T_DESCEND) / 15.0);
                    scale *= 1.0 - vanish;
                    yaw += vanish * 360.0;
                }
                if (i == 0 && t >= T_DESCEND) {
                    double e = smooth((t - T_DESCEND) / (T_END - 2 - T_DESCEND));
                    Player pl = mc.level.getPlayerByUUID(a.packet.player);
                    double face = pl == null ? yaw : 180.0 - pl.getYRot() + 180.0;
                    yaw = Mth.lerp(e, spin + 360.0, face);
                    roll = 0;
                    scale = 0.7 - 0.15 * e;
                }
                if (scale <= 0.01) {
                    continue;
                }
                ps.pushPose();
                ps.translate(p.x - cam.x, p.y - cam.y, p.z - cam.z);
                ps.mulPose(Axis.YP.rotationDegrees((float) yaw));
                ps.mulPose(Axis.ZP.rotationDegrees((float) roll));
                ps.scale((float) scale, (float) scale, (float) scale);
                mc.getItemRenderer().renderStatic(stackFor(a, i, t), ItemDisplayContext.FIXED,
                        LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, ps, buffers, mc.level, i);
                ps.popPose();
            }
        }
        buffers.endBatch();
    }

    private AltarAnimations() {
    }
}
