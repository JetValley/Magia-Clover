package com.jetvalley.magiaclover.magic;

import com.jetvalley.magiaclover.entity.IlharaEntity;
import com.jetvalley.magiaclover.item.GrimoireItem;
import com.jetvalley.magiaclover.network.CameraPacket;
import com.jetvalley.magiaclover.network.ModNetwork;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/** El rito final: Ilhara toma el libro de Agua, lo baña en la Primera Marea y lo devuelve convertido en el libro de Marea. */
public final class TideRite {
    public static final int LENGTH = 270;
    private static final Map<UUID, Rite> RITES = new HashMap<>();

    private static final class Rite {
        UUID id;
        IlharaEntity il;
        ItemEntity book;
        ArmorStand cam;
        Vec3 start;
        float yaw;
        double a0;
        int t;
    }

    private TideRite() {
    }

    public static boolean active(ServerPlayer p) {
        return RITES.containsKey(p.getUUID());
    }

    public static void start(ServerPlayer sp, IlharaEntity il) {
        if (active(sp) || TideQuest.stage(sp) != 3 || !TideAscension.canTransform(MagicCapability.of(sp))) {
            return;
        }
        ServerLevel sl = sp.serverLevel();
        Rite r = new Rite();
        r.id = sp.getUUID();
        r.il = il;
        r.start = sp.position();
        Vec3 c = il.position();
        r.yaw = (float) (Mth.atan2(-(c.x - sp.getX()), c.z - sp.getZ()) * 180 / Math.PI);
        r.a0 = Math.atan2(sp.getZ() - c.z, sp.getX() - c.x);
        // el libro viaja del jugador a las manos de Ilhara
        TideQuest.setFlag(sp, "riteBook", true);
        MagicManager.removeAll(sp, com.jetvalley.magiaclover.registry.ModItems.GRIMOIRE.get());
        ItemStack agua = GrimoireItem.make(BookType.AGUA, 4);
        agua.getOrCreateTag().putBoolean("evolved", true);
        r.book = new ItemEntity(sl, sp.getX(), sp.getY() + 1.4, sp.getZ(), agua);
        r.book.setNoGravity(true);
        r.book.setPickUpDelay(32767);
        r.book.setUnlimitedLifetime();
        r.book.setDeltaMovement(Vec3.ZERO);
        sl.addFreshEntity(r.book);
        r.cam = EntityType.ARMOR_STAND.create(sl);
        r.cam.setInvisible(true);
        r.cam.setNoGravity(true);
        r.cam.setInvulnerable(true);
        r.cam.moveTo(sp.getX(), sp.getY() + 3, sp.getZ(), r.yaw, 0);
        sl.addFreshEntity(r.cam);
        sp.connection.teleport(sp.getX(), sp.getY(), sp.getZ(), r.yaw, 0);
        sp.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, LENGTH + 40, 4, false, false));
        sp.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, LENGTH + 40, 6, false, false));
        sp.addEffect(new MobEffectInstance(MobEffects.JUMP, LENGTH + 40, 128, false, false));
        RITES.put(r.id, r);
        sl.playSound(null, sp.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 3.0f, 0.6f);
    }

    public static void tick(MinecraftServer server) {
        if (RITES.isEmpty()) {
            return;
        }
        Iterator<Rite> it = RITES.values().iterator();
        while (it.hasNext()) {
            Rite r = it.next();
            ServerPlayer sp = server.getPlayerList().getPlayer(r.id);
            if (sp == null || !sp.isAlive() || r.il == null || r.il.isRemoved() || sp.level() != r.il.level()) {
                abort(r, sp);
                it.remove();
                continue;
            }
            if (step(r, sp)) {
                it.remove();
            }
        }
    }

    private static void abort(Rite r, ServerPlayer sp) {
        if (r.book != null) {
            r.book.discard();
        }
        if (r.cam != null) {
            r.cam.discard();
        }
        if (sp != null) {
            ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp), new CameraPacket(-1));
            restoreBook(sp);
        }
    }

    /** Devuelve el libro de Agua si el rito se interrumpió antes de terminar. */
    public static void restoreBook(ServerPlayer sp) {
        if (!TideQuest.flag(sp, "riteBook") || active(sp)) {
            return;
        }
        TideQuest.setFlag(sp, "riteBook", false);
        if (MagicCapability.of(sp).book != BookType.MAREA.id) {
            ItemStack agua = GrimoireItem.make(BookType.AGUA, 4);
            agua.getOrCreateTag().putBoolean("evolved", true);
            MagicManager.giveItem(sp, agua);
        }
    }

    private static void say(ServerPlayer sp, String key) {
        sp.displayClientMessage(Component.translatable(key), true);
        sp.sendSystemMessage(Component.translatable(key));
    }

    private static boolean step(Rite r, ServerPlayer sp) {
        ServerLevel sl = sp.serverLevel();
        int t = r.t++;
        Vec3 c = r.il.position();
        Vec3 hands = new Vec3(c.x, c.y + 3.4, c.z);
        // quieto y mirando a Ilhara
        if (sp.position().distanceToSqr(r.start) > 0.09) {
            sp.connection.teleport(r.start.x, r.start.y, r.start.z, r.yaw, 0);
        }
        // cámara
        double ang;
        double rad;
        double camY;
        Vec3 look;
        if (t < 150) {
            ang = r.a0 + Math.toRadians(35 + t * 0.55);
            rad = 11 - Math.min(t, 100) * 0.03;
            camY = c.y + 2.6 + t * 0.012;
            look = new Vec3(c.x, c.y + 3.0 + Math.min(t, 120) * 0.012, c.z);
        } else {
            double k = Math.min(1.0, (t - 150) / 60.0);
            double pa = r.a0;
            ang = r.a0 + Math.toRadians(35 + 150 * 0.55) + Math.toRadians(70) * k;
            rad = 10.5;
            camY = c.y + 3.8;
            Vec3 bp = r.book.position();
            look = bp;
        }
        Vec3 cp = new Vec3(c.x + Math.cos(ang) * rad, camY, c.z + Math.sin(ang) * rad);
        double dx = look.x - cp.x, dz = look.z - cp.z, dy = look.y - cp.y;
        float cyaw = (float) (Mth.atan2(-dx, dz) * 180 / Math.PI);
        float cpitch = (float) (-Math.atan2(dy, Math.hypot(dx, dz)) * 180 / Math.PI);
        r.cam.moveTo(cp.x, cp.y - 1.7, cp.z, cyaw, cpitch);
        r.cam.setYHeadRot(cyaw);
        if (t == 6) {
            ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp), new CameraPacket(r.cam.getId()));
        }
        // el libro
        Vec3 bp;
        if (t < 60) {
            double k = Mth.clamp(t / 60.0, 0, 1);
            k = k * k * (3 - 2 * k);
            Vec3 from = new Vec3(r.start.x, r.start.y + 1.4, r.start.z);
            bp = from.lerp(hands, k).add(0, Math.sin(k * Math.PI) * 1.2, 0);
        } else if (t < 150) {
            bp = hands.add(0, (t - 60) * 0.018 + Math.sin(t * 0.15) * 0.15, 0);
        } else if (t < 160) {
            bp = hands.add(0, 1.62, 0);
        } else {
            double k = Mth.clamp((t - 160) / 70.0, 0, 1);
            k = k * k * (3 - 2 * k);
            Vec3 from = hands.add(0, 1.62, 0);
            Vec3 to = new Vec3(r.start.x, r.start.y + 1.6, r.start.z);
            bp = from.lerp(to, k);
        }
        Vec3 old = r.book.position();
        r.book.setPos(bp.x, bp.y, bp.z);
        r.book.setDeltaMovement(bp.subtract(old));
        r.book.hasImpulse = true;
        // efectos
        if (t >= 40 && t < 150) {
            double g = (t - 40) / 110.0;
            for (int i = 0; i < 6; i++) {
                double a = t * 0.3 + i * Math.PI / 3;
                double h = ((t * 0.05) + i * 0.7) % 5.0;
                double rr = 1.2 + g * 1.4 - h * 0.08;
                sl.sendParticles(ParticleTypes.SPLASH, c.x + Math.cos(a) * rr, c.y + 0.3 + h, c.z + Math.sin(a) * rr, 2, 0.05, 0.05, 0.05, 0.02);
                sl.sendParticles(ParticleTypes.BUBBLE_POP, c.x + Math.cos(a + 1) * rr, c.y + 0.3 + h, c.z + Math.sin(a + 1) * rr, 1, 0.05, 0.05, 0.05, 0.01);
            }
            sl.sendParticles(ParticleTypes.END_ROD, hands.x, hands.y + (t - 60) * 0.018, hands.z, 3, 0.35, 0.35, 0.35, 0.02);
            if (t % 20 == 0) {
                sl.playSound(null, c.x, c.y, c.z, SoundEvents.CONDUIT_AMBIENT_SHORT, SoundSource.AMBIENT, 4.0f, 0.6f + (t - 40) * 0.004f);
                sl.playSound(null, c.x, c.y, c.z, SoundEvents.BEACON_AMBIENT, SoundSource.AMBIENT, 3.0f, 1.0f);
            }
            if (t % 5 == 0) {
                for (int i = 0; i < 20; i++) {
                    double a = i * Math.PI / 10 + t * 0.2;
                    sl.sendParticles(ParticleTypes.GLOW, c.x + Math.cos(a) * 3.2, c.y + 0.2, c.z + Math.sin(a) * 3.2, 1, 0.05, 0.1, 0.05, 0.01);
                }
            }
        }
        if (t == 2) {
            say(sp, "rite.0");
        }
        if (t == 62) {
            say(sp, "rite.1");
        }
        if (t == 105) {
            say(sp, "rite.2");
        }
        if (t == 150) {
            // el libro cambia
            ItemStack marea = GrimoireItem.make(BookType.MAREA, 4);
            marea.getOrCreateTag().putBoolean("evolved", true);
            r.book.setItem(marea);
            sl.playSound(null, c.x, c.y, c.z, SoundEvents.ENDER_DRAGON_GROWL, SoundSource.AMBIENT, 3.0f, 1.4f);
            sl.playSound(null, c.x, c.y, c.z, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.AMBIENT, 4.0f, 0.8f);
            sl.playSound(null, c.x, c.y, c.z, SoundEvents.GENERIC_SPLASH, SoundSource.AMBIENT, 6.0f, 0.5f);
            sl.sendParticles(ParticleTypes.FLASH, hands.x, hands.y + 1.6, hands.z, 3, 0.2, 0.2, 0.2, 0);
            sl.sendParticles(ParticleTypes.END_ROD, hands.x, hands.y + 1.6, hands.z, 120, 0.4, 0.4, 0.4, 0.5);
            sl.sendParticles(ParticleTypes.SPLASH, c.x, c.y + 1, c.z, 400, 3, 1.5, 3, 0.8);
            sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, c.x, c.y + 1, c.z, 1, 0, 0, 0, 0);
            sp.connection.send(new ClientboundSetTitlesAnimationPacket(8, 70, 30));
            sp.connection.send(new ClientboundSetTitleTextPacket(Component.translatable("rite.title")));
            sp.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable("rite.subtitle")));
        }
        if (t > 150 && t < 230) {
            sl.sendParticles(ParticleTypes.END_ROD, bp.x, bp.y, bp.z, 2, 0.15, 0.15, 0.15, 0.02);
            sl.sendParticles(ParticleTypes.GLOW, bp.x, bp.y, bp.z, 2, 0.3, 0.3, 0.3, 0.02);
            if (t % 3 == 0) {
                for (int i = 0; i < 12; i++) {
                    double a = i * Math.PI / 6 + t * 0.4;
                    sl.sendParticles(ParticleTypes.BUBBLE_POP, bp.x + Math.cos(a) * 0.8, bp.y + Math.sin(t * 0.3 + i) * 0.3, bp.z + Math.sin(a) * 0.8, 1, 0, 0, 0, 0);
                }
            }
        }
        if (t == 175) {
            say(sp, "rite.3");
        }
        if (t == 225) {
            sl.playSound(null, sp.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 3.0f, 0.6f);
            sl.sendParticles(ParticleTypes.SPLASH, sp.getX(), sp.getY() + 1, sp.getZ(), 150, 0.6, 1.0, 0.6, 0.5);
            sl.sendParticles(ParticleTypes.END_ROD, sp.getX(), sp.getY() + 1.2, sp.getZ(), 60, 0.6, 1.0, 0.6, 0.2);
        }
        if (t >= 232) {
            // fin: el libro llega y se convierte en el grimorio de Marea
            r.book.discard();
            r.cam.discard();
            ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp), new CameraPacket(-1));
            TideQuest.setFlag(sp, "riteBook", false);
            TideAscension.transform(sp);
            TideQuest.setStage(sp, 4);
            TideQuest.setFlag(sp, "aura", true);
            TideQuest.setFlag(sp, "aura_on", true);
            sp.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
            sp.removeEffect(MobEffects.JUMP);
            say(sp, "rite.4");
            sp.displayClientMessage(Component.translatable("msg.magiaclover.tide_aura"), false);
            return true;
        }
        return false;
    }
}
