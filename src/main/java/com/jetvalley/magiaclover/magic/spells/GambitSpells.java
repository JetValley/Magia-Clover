package com.jetvalley.magiaclover.magic.spells;

import com.jetvalley.magiaclover.MagiaClover;
import com.jetvalley.magiaclover.entity.CardSoldierEntity;
import com.jetvalley.magiaclover.entity.MagiaBoss;
import com.jetvalley.magiaclover.magic.BookType;
import com.jetvalley.magiaclover.magic.MagicCapability;
import com.jetvalley.magiaclover.magic.MagicManager;
import com.jetvalley.magiaclover.magic.MagicUtil;
import com.jetvalley.magiaclover.magic.Party;
import com.jetvalley.magiaclover.magic.PlayerMagic;
import com.jetvalley.magiaclover.magic.SpellDef;
import com.jetvalley.magiaclover.magic.SpellKind;
import com.jetvalley.magiaclover.magic.gambit.Gambit;
import com.jetvalley.magiaclover.network.GambitFxPacket;
import com.jetvalley.magiaclover.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Libro 5: Baraja del Bufón. Cada hechizo tira un dado ({@link Gambit}) y su calidad cambia con el resultado:
 * 1 pifia, 2 a 3 normal, 4 a 5 buena, 6 Jackpot. La física de los dados se calcula igual en servidor y cliente.
 */
@Mod.EventBusSubscriber(modid = MagiaClover.MODID)
public final class GambitSpells {
    private static final Random RNG = new Random();
    private static long tick;
    private static final String[] SYM = {"cereza", "7", "BAR", "diamante", "coraz\u00F3n", "estrella"};

    private static final class Task {
        long at;
        Runnable run;
    }

    private static final class Die {
        ServerLevel lv;
        ServerPlayer o;
        Vec3 pos;
        Vec3 vel;
        float half;
        int value;
        int sum;
        boolean dbl;
        int age;
        int life;
        float mul;
        final Set<UUID> hit = new HashSet<>();
    }

    private static final class Ult {
        ServerLevel lv;
        ServerPlayer o;
        Vec3 c;
        int age;
        int dur;
        int rolls;
        boolean dungeon;
    }

    private static final List<Task> TASKS = new ArrayList<>();
    private static final List<Die> DICE = new ArrayList<>();
    private static final List<Ult> ULTS = new ArrayList<>();

    private static void later(int ticks, Runnable r) {
        Task t = new Task();
        t.at = tick + ticks;
        t.run = r;
        TASKS.add(t);
    }

    // ------------------------------------------------------------------ registro
    public static void register(Consumer<SpellDef> reg) {
        BookType b = BookType.BARAJA;
        SpellKind n = SpellKind.NORMAL;
        reg.accept(new SpellDef("baraja_dados", b, n, 12, 30, 0, 0, 0).caster(GambitSpells::dados));
        reg.accept(new SpellDef("baraja_poker", b, n, 25, 140, 1, -1, 1, "baraja_dados").caster(GambitSpells::poker));
        reg.accept(new SpellDef("baraja_slot", b, n, 35, 200, 1, 1, 1, "baraja_dados").caster(GambitSpells::slot));
        reg.accept(new SpellDef("baraja_ruleta", b, n, 45, 400, 2, -1, 2, "baraja_poker").caster(GambitSpells::ruleta));
        reg.accept(new SpellDef("baraja_truco", b, n, 30, 160, 2, 1, 2, "baraja_slot").caster(GambitSpells::truco));
        reg.accept(new SpellDef("baraja_doble", b, n, 35, 320, 3, -1, 3, "baraja_ruleta", "baraja_truco").caster(GambitSpells::doble));
        reg.accept(new SpellDef("forma_comodin", b, SpellKind.SECRET, 0, 2400, 3, 0, 0).caster(GambitSpells::comodin));
        reg.accept(new SpellDef("casa_gana", b, SpellKind.ULTIMATE, 0, 200, 4, 0, 4, "baraja_doble", "baraja_truco")
                .leaves(4).caster(GambitSpells::casa));
    }

    // ------------------------------------------------------------------ utilidades
    private static boolean hurt(ServerPlayer owner, LivingEntity e, float dmg) {
        e.invulnerableTime = 0;
        return e.hurt(((ServerLevel) e.level()).damageSources().indirectMagic(owner, owner), dmg);
    }

    private static void fx(ServerLevel level, Vec3 near, int kind, Vec3 pos, Vec3 dir, float a, float b, int life, int extra) {
        GambitFxPacket.send(level, near, new GambitFxPacket(kind, pos, dir, a, b, life, extra));
    }

    private static void sound(ServerLevel level, Vec3 at, SoundEvent ev, float vol, float pitch) {
        level.playSound(null, at.x, at.y, at.z, ev, SoundSource.PLAYERS, vol, pitch);
    }

    private static Vec3 ground(ServerLevel lv, Vec3 p) {
        int x = Mth.floor(p.x);
        int z = Mth.floor(p.z);
        for (int y = Mth.floor(p.y) + 3; y >= Mth.floor(p.y) - 14; y--) {
            BlockPos bp = new BlockPos(x, y, z);
            if (!lv.getBlockState(bp).getCollisionShape(lv, bp).isEmpty()) {
                return new Vec3(p.x, y + 1.0, p.z);
            }
        }
        return p;
    }

    private static List<LivingEntity> enemies(ServerLevel lv, ServerPlayer o, Vec3 c, double r) {
        List<LivingEntity> out = new ArrayList<>();
        for (LivingEntity e : lv.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(r, Math.max(r, 6), r))) {
            if (!(e instanceof CardSoldierEntity) && MagicUtil.canHurt(e, o) && e.position().distanceToSqr(c) <= r * r) {
                out.add(e);
            }
        }
        return out;
    }

    private static List<ServerPlayer> allies(ServerLevel lv, ServerPlayer o, Vec3 c, double r) {
        List<ServerPlayer> out = new ArrayList<>();
        for (ServerPlayer q : lv.players()) {
            if (q.isAlive() && !q.isSpectator() && Party.friendly(q, o) && q.position().distanceToSqr(c) <= r * r) {
                out.add(q);
            }
        }
        return out;
    }

    private static void poof(ServerLevel lv, Vec3 at, float size, boolean big) {
        fx(lv, at, GambitFxPacket.POOF, at, Vec3.ZERO, size, 0, 1, big ? 1 : 0);
    }

    private static double segDist(Vec3 a, Vec3 b, Vec3 p) {
        Vec3 ab = b.subtract(a);
        double l2 = ab.lengthSqr();
        double t = l2 < 1.0E-6 ? 0 : Mth.clamp(p.subtract(a).dot(ab) / l2, 0, 1);
        return a.add(ab.scale(t)).distanceTo(p);
    }

    // ------------------------------------------------------------------ 1. Dados Rebotadores
    private static int dados(ServerPlayer p, PlayerMagic m, SpellDef def) {
        Gambit.Roll r = Gambit.roll(p, m);
        ServerLevel lv = p.serverLevel();
        float mul = r.mul() * Gambit.formMul(p);
        Vec3 look = p.getLookAngle();
        Vec3 eye = p.getEyePosition();
        if (r.jackpot()) {
            Vec3 target = ground(lv, MagicUtil.trace(p, look, 26).end());
            lv.playSound(null, p.blockPosition(), SoundEvents.ANVIL_PLACE, SoundSource.PLAYERS, 1.2f, 0.7f);
            for (int i = 0; i < 6; i++) {
                final int k = i;
                later(i * 4, () -> {
                    double a = RNG.nextDouble() * Math.PI * 2;
                    double rr = 1.5 + RNG.nextDouble() * 5.0;
                    Vec3 at = ground(lv, target.add(Math.cos(a) * rr, 0, Math.sin(a) * rr));
                    fx(lv, at, GambitFxPacket.DROP_DIE, at, Vec3.ZERO, 1.7f, 0, 34, 6);
                    later(20, () -> {
                        sound(lv, at, SoundEvents.ANVIL_LAND, 1.1f, 0.6f);
                        sound(lv, at, SoundEvents.GENERIC_EXPLODE, 0.8f, 1.4f);
                        lv.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y + 0.5, at.z, 1, 0, 0, 0, 0);
                        for (LivingEntity e : enemies(lv, p, at, 4.2)) {
                            hurt(p, e, 10f * mul);
                            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 2));
                        }
                    });
                });
            }
            MagicUtil.msg(p, "\u00A76\u00A7l\u00A1SEIS SEISES! \u00A7e\u2684 \u2684 \u2684 \u2684 \u2684 \u2684");
            return def.cooldown;
        }
        int n = r.tier() >= Gambit.BUENA ? 3 : 2;
        int[] vals = new int[n];
        int sum = 0;
        for (int i = 0; i < n; i++) {
            vals[i] = 1 + RNG.nextInt(6);
            sum += vals[i];
        }
        boolean dbl = n == 2 && vals[0] == vals[1];
        int life = r.tier() >= Gambit.BUENA ? 48 : 40;
        for (int i = 0; i < n; i++) {
            double spread = (i - (n - 1) / 2.0) * 0.16;
            Vec3 side = new Vec3(-look.z, 0, look.x).normalize();
            Vec3 vel = look.scale(0.85).add(side.scale(spread)).add(0, 0.12, 0);
            Vec3 start = eye.add(look.scale(0.9)).add(0, -0.25, 0);
            Die d = new Die();
            d.lv = lv;
            d.o = p;
            d.pos = start;
            d.vel = vel;
            d.half = 0.16f;
            d.value = vals[i];
            d.sum = sum;
            d.dbl = dbl;
            d.life = life;
            d.mul = mul;
            DICE.add(d);
            fx(lv, start, GambitFxPacket.DICE, start, vel, 0.32f, 0, life, vals[i]);
        }
        StringBuilder sb = new StringBuilder("\u00A7e\u2684 Dados: ");
        for (int i = 0; i < n; i++) {
            sb.append(i > 0 ? " + " : "").append(vals[i]);
        }
        sb.append(" = ").append(sum).append(dbl ? "  \u00A76\u00A7l\u00A1DOBLES!" : "");
        MagicUtil.msg(p, sb.toString());
        sound(lv, p.position(), SoundEvents.NOTE_BLOCK_XYLOPHONE.get(), 1.0f, 1.4f);
        return def.cooldown;
    }

    private static void tickDie(Die d) {
        d.age++;
        float half = Math.max(0.12f, d.half);
        Vec3[] st = Gambit.stepDie(d.lv, d.pos, d.vel, half);
        d.pos = st[0];
        d.vel = st[1];
        for (LivingEntity e : d.lv.getEntitiesOfClass(LivingEntity.class, new AABB(d.pos, d.pos).inflate(half + 0.55))) {
            if (!(e instanceof CardSoldierEntity) && MagicUtil.canHurt(e, d.o) && d.hit.add(e.getUUID())) {
                hurt(d.o, e, d.value * 1.5f * d.mul);
                d.lv.sendParticles(ParticleTypes.CRIT, e.getX(), e.getY() + e.getBbHeight() * 0.6, e.getZ(), 6, 0.2, 0.2, 0.2, 0.25);
            }
        }
        if (d.age >= d.life) {
            float rad = d.dbl ? 3.8f : 2.4f;
            float dmg = (d.dbl ? d.sum * 1.3f : d.value * 0.9f) * d.mul;
            d.lv.sendParticles(d.dbl ? ParticleTypes.EXPLOSION : ParticleTypes.POOF, d.pos.x, d.pos.y, d.pos.z, 1, 0, 0, 0, 0);
            sound(d.lv, d.pos, SoundEvents.GENERIC_EXPLODE, d.dbl ? 0.9f : 0.4f, 1.6f);
            for (LivingEntity e : enemies(d.lv, d.o, d.pos, rad)) {
                hurt(d.o, e, dmg);
            }
        }
    }

    // ------------------------------------------------------------------ 2. Mano de P\u00F3ker
    private static int poker(ServerPlayer p, PlayerMagic m, SpellDef def) {
        Gambit.Roll r = Gambit.roll(p, m);
        ServerLevel lv = p.serverLevel();
        float mul = r.mul() * Gambit.formMul(p);
        int count = r.jackpot() ? 8 : r.tier() == Gambit.BUENA ? 5 : r.tier() == Gambit.PIFIA ? 3 : 4;
        int life = r.jackpot() ? 240 : r.tier() == Gambit.BUENA ? 140 : 80;
        // tope: como mucho 12 naipes por jugador
        List<CardSoldierEntity> mine = new ArrayList<>();
        for (CardSoldierEntity c : lv.getEntitiesOfClass(CardSoldierEntity.class, p.getBoundingBox().inflate(80))) {
            if (p.getUUID().equals(c.ownerId())) {
                mine.add(c);
            }
        }
        mine.sort((a, b) -> Integer.compare(b.tickCount, a.tickCount));
        while (mine.size() + count > 12 && !mine.isEmpty()) {
            mine.remove(0).discard();
        }
        Vec3 look = p.getLookAngle();
        Vec3 hand = p.getEyePosition().add(look.scale(0.7)).add(0, -0.3, 0);
        double base = Math.atan2(look.z, look.x);
        for (int i = 0; i < count; i++) {
            double a = base + (i - (count - 1) / 2.0) * 0.5;
            Vec3 dir = new Vec3(Math.cos(a), 0, Math.sin(a));
            CardSoldierEntity c = ModEntities.CARD_SOLDIER.get().create(lv);
            if (c == null) {
                continue;
            }
            c.moveTo(hand.x, hand.y - 0.6, hand.z, (float) Math.toDegrees(a) - 90f, 0);
            c.setup(p, r.jackpot() ? i % 4 : i % 4, r.jackpot(), life, 4f * mul, false, r.jackpot(), 28f * Gambit.formMul(p));
            c.setDeltaMovement(dir.x * 0.5, 0.32, dir.z * 0.5);
            lv.addFreshEntity(c);
        }
        poof(lv, hand, 0.8f, false);
        sound(lv, p.position(), SoundEvents.UI_BUTTON_CLICK.value(), 0.8f, 1.8f);
        sound(lv, p.position(), SoundEvents.BOOK_PAGE_TURN, 1.2f, 1.6f);
        if (r.jackpot()) {
            MagicUtil.msg(p, "\u00A76\u00A7l\u00A1ESCALERA REAL! \u00A7e\u2660 \u2665 \u2666 \u2663 \u2014 los cuatro palos a la vez");
        }
        return def.cooldown;
    }

    // ------------------------------------------------------------------ 3. Tragamonedas
    private static int slot(ServerPlayer p, PlayerMagic m, SpellDef def) {
        Gambit.Roll r = Gambit.roll(p, m);
        ServerLevel lv = p.serverLevel();
        float mul = r.mul() * Gambit.formMul(p);
        int[] s = new int[3];
        if (r.jackpot()) {
            s[0] = s[1] = s[2] = 1;
        } else {
            float p3 = r.tier() == Gambit.PIFIA ? 0f : r.tier() == Gambit.BUENA ? 0.14f : 0.05f;
            float p2 = r.tier() == Gambit.PIFIA ? 0.15f : r.tier() == Gambit.BUENA ? 1f - p3 : 0.35f;
            float u = RNG.nextFloat();
            int a = RNG.nextInt(6);
            int b = (a + 1 + RNG.nextInt(5)) % 6;
            if (u < p3) {
                s[0] = s[1] = s[2] = a;
            } else if (u < p3 + p2) {
                int pos = RNG.nextInt(3);
                s[0] = s[1] = s[2] = a;
                s[pos] = b;
            } else {
                s[0] = a;
                s[1] = b;
                int c = RNG.nextInt(6);
                while (c == a || c == b) {
                    c = RNG.nextInt(6);
                }
                s[2] = c;
                for (int i = 2; i > 0; i--) {
                    int j = RNG.nextInt(i + 1);
                    int tmp = s[i];
                    s[i] = s[j];
                    s[j] = tmp;
                }
            }
        }
        boolean all = s[0] == s[1] && s[1] == s[2];
        boolean two = !all && (s[0] == s[1] || s[1] == s[2] || s[0] == s[2]);
        boolean j777 = all && s[0] == 1;
        int pay = j777 ? 77 : all ? 12 : two ? 6 : 2;
        float dmg = (j777 ? 60f : all ? 38f : two ? 18f : 8f) * mul / (r.jackpot() ? 1.6f : 1f);
        float rad = j777 ? 2.1f : all ? 1.4f : two ? 0.95f : 0.55f;
        int tier = j777 ? 3 : all ? 3 : two ? 2 : 1;
        Vec3 look = p.getLookAngle();
        Vec3 face = p.getEyePosition().add(look.scale(2.2)).add(0, -0.15, 0);
        int code = s[0] | (s[1] << 3) | (s[2] << 6);
        fx(lv, face, GambitFxPacket.SLOT, face, look, 0, 0, 62, code);
        sound(lv, p.position(), SoundEvents.NOTE_BLOCK_CHIME.get(), 1.0f, 1.0f);
        MagicUtil.msg(p, "\u00A7e\u2688 " + SYM[s[0]] + " | " + SYM[s[1]] + " | " + SYM[s[2]] + "  \u00A7f\u2014 \u00A76" + pay + " por 1" + (j777 ? " \u00A7l\u00A1777!" : ""));
        final boolean jk = j777;
        later(30, () -> {
            if (!p.isAlive() || p.hasDisconnected()) {
                return;
            }
            Vec3 eye = p.getEyePosition();
            Vec3 d = p.getLookAngle();
            Vec3 start = eye.add(d.scale(2.0)).add(0, -0.15, 0);
            Vec3 end = start.add(d.scale(30));
            BlockHitResult hit = lv.clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
            if (hit.getType() != HitResult.Type.MISS) {
                end = hit.getLocation();
            }
            fx(lv, start, GambitFxPacket.BEAM, start, end.subtract(start), rad, tier, jk ? 22 : 14, 0);
            sound(lv, start, jk ? SoundEvents.BEACON_ACTIVATE : SoundEvents.AMETHYST_BLOCK_RESONATE, 1.6f, jk ? 1.4f : 1.2f);
            sound(lv, start, SoundEvents.GENERIC_EXPLODE, 0.7f, 1.2f);
            Vec3 e2 = end;
            for (LivingEntity e : lv.getEntitiesOfClass(LivingEntity.class, new AABB(start, e2).inflate(rad + 1.5))) {
                if (!(e instanceof CardSoldierEntity) && MagicUtil.canHurt(e, p) && segDist(start, e2, e.position().add(0, e.getBbHeight() * 0.5, 0)) <= rad + 0.6 + e.getBbWidth() * 0.5) {
                    hurt(p, e, dmg);
                    Vec3 k = d.scale(0.6);
                    e.setDeltaMovement(e.getDeltaMovement().add(k.x, 0.25, k.z));
                    e.hurtMarked = true;
                }
            }
            lv.sendParticles(ParticleTypes.FIREWORK, e2.x, e2.y, e2.z, 14, 0.3, 0.3, 0.3, 0.15);
            if (jk) {
                fx(lv, p.position(), GambitFxPacket.COINS, p.position(), Vec3.ZERO, 7f, 0, 80, 0);
                for (int k = 0; k < 8; k++) {
                    later(10 * k, () -> {
                        for (ServerPlayer q : allies(lv, p, p.position(), 9)) {
                            q.heal(3f);
                            lv.sendParticles(ParticleTypes.HEART, q.getX(), q.getY() + 1.9, q.getZ(), 2, 0.3, 0.2, 0.3, 0);
                        }
                    });
                }
            }
        });
        return def.cooldown;
    }

    // ------------------------------------------------------------------ 4. Ruleta del Buf\u00F3n
    private static final int SPIN = 40;
    private static final int PERIOD = 46;

    private static int sectorOf(Vec3 c, Vec3 p) {
        double ang = Math.toDegrees(Math.atan2(p.z - c.z, p.x - c.x));
        return Math.floorMod((int) Math.floor((ang + 90 + 15) / 30.0), 12);
    }

    private static int ruleta(ServerPlayer p, PlayerMagic m, SpellDef def) {
        Gambit.Roll r = Gambit.roll(p, m, false);
        ServerLevel lv = p.serverLevel();
        float mul = r.mul() * Gambit.formMul(p);
        boolean black = p.isShiftKeyDown();
        int bet = black ? 1 : 0;
        Vec3 c = ground(lv, MagicUtil.trace(p, p.getLookAngle(), 24).end());
        float R = 9f * (r.tier() == Gambit.PIFIA ? 0.85f : r.tier() == Gambit.BUENA ? 1.25f : r.jackpot() ? 1.4f : 1f);
        int rounds = 3;
        int[] pockets = new int[rounds];
        int[] colors = new int[rounds];
        int packed = 0;
        for (int k = 0; k < rounds; k++) {
            int col;
            if (r.jackpot() && k == rounds - 1) {
                col = 2;
            } else if (r.jackpot() || r.tier() == Gambit.BUENA) {
                col = bet;
            } else if (r.tier() == Gambit.PIFIA) {
                col = 1 - bet;
            } else {
                float u = RNG.nextFloat();
                col = u < 1f / 37f ? 2 : u < 0.5135f ? 0 : 1;
            }
            colors[k] = col;
            pockets[k] = Gambit.randomPocket(col);
            packed |= pockets[k] << (6 * k);
        }
        fx(lv, c, GambitFxPacket.BOARD, c, Vec3.ZERO, R, black ? 1 : 0, rounds * PERIOD + 34, packed);
        sound(lv, c, SoundEvents.NOTE_BLOCK_BIT.get(), 1.2f, 0.8f);
        MagicUtil.msg(p, black ? "\u00A78\u25A0 Ruleta: apuestas NEGRO \u00A77(control)" : "\u00A7c\u25A0 Ruleta: apuestas ROJO \u00A77(da\u00F1o)");
        for (int k = 0; k < rounds; k++) {
            final int round = k;
            later(8 + k * PERIOD + SPIN, () -> resolveSpin(lv, p, c, R, bet, colors[round], Gambit.WHEEL[pockets[round]], mul, r.tier() >= Gambit.BUENA));
        }
        if (r.jackpot()) {
            MagicUtil.msg(p, "\u00A76\u00A7l\u00A1PLENO AL CERO! \u00A7a35 por 1");
        }
        return def.cooldown;
    }

    /** La canica cae: si coincide con tu color se aplica todo el efecto; en el otro color, poco; en el cero verde, el m\u00E1ximo. */
    private static void resolveSpin(ServerLevel lv, ServerPlayer o, Vec3 c, float R, int bet, int color, int number, float mul, boolean good) {
        if (!o.isAlive() || o.hasDisconnected()) {
            return;
        }
        boolean green = color == 2;
        boolean win = color == bet;
        float k = green ? 2.2f : win ? 1f : 0.35f;
        String cn = green ? "\u00A7aVERDE" : color == 0 ? "\u00A7cROJO" : "\u00A78NEGRO";
        MagicUtil.msg(o, "\u00A7e\u25CF La canica cae en \u00A7f" + number + " " + cn + " \u00A7e\u2014 "
                + (green ? "\u00A7a\u00A1LA CASA SE LLEVA TODO!" : win ? "\u00A76\u00A1aciertas!" : "\u00A77fallas"));
        sound(lv, c, green ? SoundEvents.UI_TOAST_CHALLENGE_COMPLETE : win ? SoundEvents.PLAYER_LEVELUP : SoundEvents.NOTE_BLOCK_BASS.get(), 1.3f, green ? 1.0f : win ? 1.5f : 0.6f);
        sound(lv, c, SoundEvents.GENERIC_EXPLODE, 0.9f, green ? 0.8f : 1.3f);
        DustParticleOptions dust = new DustParticleOptions(green ? new Vector3f(0.2f, 1f, 0.4f) : color == 0 ? new Vector3f(1f, 0.2f, 0.25f) : new Vector3f(0.55f, 0.35f, 1f), 1.5f);
        for (int i = 0; i < 24; i++) {
            double a = Math.PI * 2 * i / 24;
            lv.sendParticles(dust, c.x + Math.cos(a) * R * 0.55, c.y + 0.4, c.z + Math.sin(a) * R * 0.55, 1, 0.2, 0.2, 0.2, 0);
        }
        lv.sendParticles(green ? ParticleTypes.EXPLOSION_EMITTER : ParticleTypes.EXPLOSION, c.x, c.y + 0.5, c.z, 1, 0, 0, 0, 0);
        for (LivingEntity e : lv.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(R, 8, R))) {
            if (e instanceof CardSoldierEntity) {
                continue;
            }
            double dx = e.getX() - c.x, dz = e.getZ() - c.z;
            if (dx * dx + dz * dz > R * R) {
                continue;
            }
            if (e instanceof ServerPlayer sp && Party.friendly(sp, o)) {
                sp.addEffect(new MobEffectInstance(MobEffects.REGENERATION, win || green ? 80 : 50, win || green ? 1 : 0));
                if (green) {
                    sp.heal(8f);
                    sp.setAbsorptionAmount(Math.max(sp.getAbsorptionAmount(), 6f));
                    sp.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 200, 1));
                    sp.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 200, 1));
                }
                continue;
            }
            if (!MagicUtil.canHurt(e, o)) {
                continue;
            }
            if (bet == 1) {
                hurt(o, e, 5f * mul * k);
                int dur = (good ? 100 : 50);
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, green ? 70 : win ? dur : 30, green ? 6 : win ? 2 : 0));
                e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, win || green ? dur * 2 : 40, 1));
            } else {
                hurt(o, e, 16f * mul * k);
                if (green) {
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 6));
                }
            }
        }
        if (green) {
            fx(lv, c, GambitFxPacket.COINS, c, Vec3.ZERO, R, 0, 50, 0);
        }
    }

    // ------------------------------------------------------------------ 5. Truco de Carta
    private static int truco(ServerPlayer p, PlayerMagic m, SpellDef def) {
        Gambit.Roll r = Gambit.roll(p, m);
        ServerLevel lv = p.serverLevel();
        float mul = r.mul() * Gambit.formMul(p);
        Vec3 eye = p.getEyePosition();
        Vec3 look = p.getLookAngle();
        double range = r.tier() == Gambit.PIFIA ? 18 : 30;
        ServerPlayer ally = null;
        double best = 0.985;
        for (ServerPlayer o : lv.players()) {
            if (o != p && o.isAlive() && !o.isSpectator() && Party.friendly(o, p)) {
                Vec3 to = o.getEyePosition().subtract(eye);
                double d = to.length();
                if (d > 2 && d < range + 4 && to.normalize().dot(look) > best && p.hasLineOfSight(o)) {
                    best = to.normalize().dot(look);
                    ally = o;
                }
            }
        }
        Vec3 from = p.position();
        final Vec3 originGround = from;
        Vec3 dest;
        if (ally != null) {
            dest = ally.position();
        } else {
            MagicUtil.Hit hit = MagicUtil.trace(p, look, range);
            Vec3 end = hit.end();
            Vec3 back = look.scale(hit.entity() != null ? 1.6 : 0.8);
            dest = end.subtract(back).subtract(0, p.getEyeHeight(), 0);
            for (int i = 0; i < 6 && !lv.noCollision(p, p.getBoundingBox().move(dest.subtract(p.position()))); i++) {
                dest = dest.subtract(look.scale(0.7)).add(0, 0.25, 0);
            }
        }
        int suit = RNG.nextInt(4);
        Vec3 mid = eye.add(look.scale(0.8));
        Vec3 target = dest.add(0, p.getEyeHeight(), 0);
        fx(lv, mid, GambitFxPacket.CARD, mid, target.subtract(mid).scale(1.0 / 5.0), 0, 0, 5, suit);
        poof(lv, from.add(0, 1, 0), 1f, false);
        sound(lv, from, SoundEvents.BOOK_PAGE_TURN, 1.2f, 1.7f);
        final ServerPlayer fAlly = ally;
        final Vec3 fDest = dest;
        later(5, () -> {
            if (!p.isAlive() || p.hasDisconnected()) {
                return;
            }
            if (fAlly != null && fAlly.isAlive()) {
                Vec3 ap = fAlly.position();
                fAlly.connection.teleport(originGround.x, originGround.y, originGround.z, fAlly.getYRot(), fAlly.getXRot());
                p.connection.teleport(ap.x, ap.y, ap.z, p.getYRot(), p.getXRot());
                poof(lv, originGround.add(0, 1, 0), 1f, false);
            } else {
                p.connection.teleport(fDest.x, fDest.y, fDest.z, p.getYRot(), p.getXRot());
            }
            p.fallDistance = 0;
            Vec3 at = p.position();
            poof(lv, at.add(0, 1, 0), r.tier() >= Gambit.BUENA ? 1.5f : 1f, r.jackpot());
            sound(lv, at, SoundEvents.AMETHYST_BLOCK_CHIME, 1.2f, 1.6f);
            if (r.tier() >= Gambit.BUENA) {
                float rad = r.jackpot() ? 5.5f : 4f;
                for (LivingEntity e : enemies(lv, p, at, rad)) {
                    hurt(p, e, (r.jackpot() ? 16f : 8f) * mul / (r.jackpot() ? 1.6f : 1.25f));
                    Vec3 k = e.position().subtract(at).multiply(1, 0, 1).normalize().scale(0.9);
                    e.setDeltaMovement(e.getDeltaMovement().add(k.x, 0.4, k.z));
                    e.hurtMarked = true;
                }
                lv.sendParticles(ParticleTypes.FIREWORK, at.x, at.y + 0.6, at.z, 18, 0.5, 0.4, 0.5, 0.2);
            }
            if (r.jackpot()) {
                CardSoldierEntity c = ModEntities.CARD_SOLDIER.get().create(lv);
                if (c != null) {
                    c.moveTo(originGround.x, originGround.y, originGround.z, p.getYRot(), 0);
                    c.setup(p, 4, true, 50, 0f, true, true, 30f * Gambit.formMul(p));
                    lv.addFreshEntity(c);
                }
                MagicUtil.msg(p, "\u00A76\u00A7l\u00A1COMOD\u00CDN! \u00A7ePrepara otra carta al instante");
            }
        });
        return r.jackpot() ? 20 : def.cooldown;
    }

    // ------------------------------------------------------------------ 6. Doble o Nada
    private static int doble(ServerPlayer p, PlayerMagic m, SpellDef def) {
        Gambit.Roll r = Gambit.roll(p, m);
        ServerLevel lv = p.serverLevel();
        float base = 8f * (r.tier() == Gambit.PIFIA ? 0.7f : r.tier() == Gambit.BUENA ? 1.5f : r.jackpot() ? 3f : 1f);
        Vec3 eye = p.getEyePosition();
        Vec3 look = p.getLookAngle();
        ServerPlayer tgt = p;
        double best = 0.97;
        for (ServerPlayer o : lv.players()) {
            if (o != p && o.isAlive() && !o.isSpectator() && Party.friendly(o, p)) {
                Vec3 to = o.getEyePosition().subtract(eye);
                double d = to.length();
                if (d < 26 && to.normalize().dot(look) > best && p.hasLineOfSight(o)) {
                    best = to.normalize().dot(look);
                    tgt = o;
                }
            }
        }
        List<ServerPlayer> group = new ArrayList<>();
        group.add(tgt);
        if (r.jackpot()) {
            for (ServerPlayer q : allies(lv, p, p.position(), 10)) {
                if (!group.contains(q)) {
                    group.add(q);
                }
            }
            if (!group.contains(p)) {
                group.add(p);
            }
        }
        for (ServerPlayer q : group) {
            q.setAbsorptionAmount(Math.max(q.getAbsorptionAmount(), base));
            fx(lv, q.position(), GambitFxPacket.CHIPS, q.position(), Vec3.ZERO, 1.1f, 0, 170, q.getId());
        }
        sound(lv, p.position(), SoundEvents.AMETHYST_BLOCK_CHIME, 1.2f, 0.9f);
        MagicUtil.msg(p, "\u00A7e\u2B24 Apuestas el escudo\u2026 aguanta 8 s para duplicarlo" + (r.jackpot() ? "  \u00A76(\u00D73 por 1)" : ""));
        final float amt = base;
        later(160, () -> {
            boolean ownerBroke = false;
            for (ServerPlayer q : group) {
                if (!q.isAlive() || q.hasDisconnected()) {
                    continue;
                }
                if (q.getAbsorptionAmount() > 0.01f) {
                    q.setAbsorptionAmount(Math.min(amt * 2f, q.getAbsorptionAmount() + amt));
                    q.heal(amt);
                    q.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 1));
                    lv.sendParticles(new DustParticleOptions(new Vector3f(1f, 0.82f, 0.2f), 1.4f), q.getX(), q.getY() + 1.0, q.getZ(), 20, 0.5, 0.8, 0.5, 0.1);
                    sound(lv, q.position(), SoundEvents.PLAYER_LEVELUP, 0.8f, 1.5f);
                    poof(lv, q.position().add(0, 1, 0), 1f, false);
                } else if (q == p) {
                    ownerBroke = true;
                }
            }
            if (ownerBroke && p.isAlive()) {
                PlayerMagic mm = MagicCapability.of(p);
                mm.mana = Math.max(0, mm.mana - 25);
                MagicManager.sync(p);
                MagicUtil.msg(p, "\u00A7c\u00A1La Casa cobra! \u00A77Tu escudo se rompi\u00F3: pierdes man\u00E1.");
                sound(lv, p.position(), SoundEvents.NOTE_BLOCK_BASS.get(), 1.0f, 0.5f);
            } else if (!ownerBroke && p.isAlive()) {
                PlayerMagic mm = MagicCapability.of(p);
                mm.chips = Math.min(30, mm.chips + 1);
                MagicManager.sync(p);
            }
        });
        return def.cooldown;
    }

    // ------------------------------------------------------------------ Secreto: Comod\u00EDn
    private static int comodin(ServerPlayer p, PlayerMagic m, SpellDef def) {
        ServerLevel lv = p.serverLevel();
        int dur = 1200;
        Gambit.setComodin(p, lv.getGameTime() + dur);
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, dur, 0, false, false));
        p.addEffect(new MobEffectInstance(MobEffects.JUMP, dur, 0, false, false));
        p.setAbsorptionAmount(Math.max(p.getAbsorptionAmount(), 8f));
        fx(lv, p.position(), GambitFxPacket.FORM, p.position(), Vec3.ZERO, 0, 0, dur, p.getId());
        fx(lv, p.position(), GambitFxPacket.JACKPOT, p.position(), Vec3.ZERO, 0, 0, 50, p.getId());
        poof(lv, p.position().add(0, 1, 0), 1.6f, true);
        sound(lv, p.position(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.3f, 1.0f);
        sound(lv, p.position(), SoundEvents.NOTE_BLOCK_BELL.get(), 1.4f, 1.2f);
        MagicUtil.msg(p, "\u00A76\u00A7lCOMOD\u00CDN \u00A7e\u2014 tus dados nunca bajan de 3 y los Jackpots dan doble ficha");
        return def.cooldown;
    }

    // ------------------------------------------------------------------ Ultimate: La Casa Siempre Gana
    private static final int ULT_R = 60;
    private static final int ULT_DUR = 800;

    private static int casa(ServerPlayer p, PlayerMagic m, SpellDef def) {
        ServerLevel lv = p.serverLevel();
        Ult u = new Ult();
        u.lv = lv;
        u.o = p;
        u.c = ground(lv, p.position());
        u.dur = ULT_DUR;
        ULTS.add(u);
        u.dungeon = com.jetvalley.magiaclover.world.DungeonManager.isDungeonDim(lv.dimension());
        if (!u.dungeon) {
            // en el mundo normal se dibuja el piso y la carpa; en mazmorras no se toca nada visual del suelo
            fx(lv, u.c, GambitFxPacket.ULT, u.c, Vec3.ZERO, ULT_R, 0, ULT_DUR + 60, p.getId());
            fx(lv, u.c, GambitFxPacket.COINS, u.c, Vec3.ZERO, 42f, 0, ULT_DUR, 0);
        }
        fx(lv, u.c, GambitFxPacket.GLOVES, u.c.add(0, 26, 0), p.getLookAngle(), 5.5f, 0, ULT_DUR, 0);
        sound(lv, u.c, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 6f, 0.7f);
        sound(lv, u.c, SoundEvents.BEACON_ACTIVATE, 6f, 0.6f);
        return def.cooldown;
    }

    private static void tickUlt(Ult u) {
        u.age++;
        ServerLevel lv = u.lv;
        // cortina de carpa: empuja suavemente hacia dentro a los enemigos que no son jefes
        if (u.age % 10 == 0) {
            List<Mob> edge = lv.getEntitiesOfClass(Mob.class, new AABB(u.c, u.c).inflate(ULT_R + 14, 40, ULT_R + 14));
            for (Mob e : edge) {
                double dx = e.getX() - u.c.x, dz = e.getZ() - u.c.z;
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d > ULT_R - 2 && d < ULT_R + 14 && !(e instanceof MagiaBoss) && !(e instanceof CardSoldierEntity) && MagicUtil.canHurt(e, u.o)) {
                    e.setDeltaMovement(e.getDeltaMovement().add(-dx / d * 0.55, 0.12, -dz / d * 0.55));
                    e.hurtMarked = true;
                }
            }
        }
        if (u.age >= 40 && (u.age - 40) % 100 == 0 && u.rolls < 8) {
            u.rolls++;
            houseRoll(u, u.rolls == 8);
        }
        if (u.age == u.dur) {
            Vec3 at = u.c.add(0, 2, 0);
            poof(lv, at, 2.4f, true);
            sound(lv, u.c, SoundEvents.PLAYER_LEVELUP, 4f, 0.6f);
            MagicUtil.msg(u.o, "\u00A76\u00A7lLa Casa cierra... \u00A7egracias por jugar.");
        }
    }

    private static void houseRoll(Ult u, boolean last) {
        ServerLevel lv = u.lv;
        ServerPlayer o = u.o;
        int v = last ? 6 : 1 + RNG.nextInt(6);
        Vec3 top = u.c.add(0, 32, 0);
        fx(lv, u.c, GambitFxPacket.HOUSE_DIE, top, Vec3.ZERO, 6f, 0, 64, v);
        sound(lv, u.c, SoundEvents.NOTE_BLOCK_XYLOPHONE.get(), 4f, 0.6f + v * 0.1f);
        MagicUtil.msg(o, last ? "\u00A76\u00A7l\u00A1LA CASA SACA 777!" : "\u00A7eLa Casa tira: \u00A7f" + v);
        later(28, () -> {
            if (!o.isAlive() && !last) {
                return;
            }
            float base = (last ? 40f : 5f * v) * Gambit.formMul(o);
            List<LivingEntity> foes = enemies(lv, o, u.c, ULT_R);
            for (LivingEntity e : foes) {
                hurt(o, e, e instanceof MagiaBoss ? base * 0.5f : base);
                if (RNG.nextInt(4) == 0) {
                    lv.sendParticles(ParticleTypes.FIREWORK, e.getX(), e.getY() + 1, e.getZ(), 4, 0.3, 0.4, 0.3, 0.1);
                }
            }
            // dados gigantes que caen sobre los enemigos (hasta 6)
            Collections.shuffle(foes, RNG);
            int drops = Math.min(last ? 8 : 6, foes.size());
            for (int i = 0; i < drops; i++) {
                LivingEntity t = foes.get(i);
                final int face = 1 + RNG.nextInt(6);
                later(i * 3, () -> {
                    if (!t.isAlive()) {
                        return;
                    }
                    Vec3 at = ground(lv, t.position());
                    fx(lv, at, GambitFxPacket.DROP_DIE, at, Vec3.ZERO, 2.4f, 0, 34, face);
                    later(20, () -> {
                        sound(lv, at, SoundEvents.ANVIL_LAND, 1.4f, 0.5f);
                        for (LivingEntity e : enemies(lv, o, at, 5)) {
                            hurt(o, e, (14f + 2f * face) * Gambit.formMul(o));
                            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 2));
                        }
                    });
                });
            }
            // aliados: bonificaci\u00F3n si est\u00E1n sobre una casilla SAFE (la del tablero) o en toda la zona con el 777
            for (ServerPlayer q : allies(lv, o, u.c, ULT_R)) {
                int sec = sectorOf(u.c, q.position());
                boolean safe = u.dungeon || sec == 3 || sec == 7 || sec == 11;
                q.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 50, 0));
                if (safe || last) {
                    int lvl = v >= 6 ? 2 : v >= 3 ? 1 : 0;
                    q.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, lvl));
                    q.setAbsorptionAmount(Math.max(q.getAbsorptionAmount(), 2f * v));
                    if (v >= 5) {
                        q.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 200, v >= 6 ? 1 : 0));
                        q.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 200, 0));
                    }
                    if (v >= 6) {
                        q.heal(q.getMaxHealth());
                        q.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 200, 1));
                    }
                    lv.sendParticles(ParticleTypes.HAPPY_VILLAGER, q.getX(), q.getY() + 1, q.getZ(), 8, 0.4, 0.6, 0.4, 0.1);
                    if (safe) {
                        MagicUtil.msg(q, "\u00A7a\u2714 En SAFE: bono de la Casa (" + v + ")");
                    }
                }
            }
            PlayerMagic mm = MagicCapability.of(o);
            mm.chips = Math.min(30, mm.chips + (last ? 5 : 1));
            MagicManager.sync(o);
            if (last) {
                fx(lv, u.c, GambitFxPacket.JACKPOT, o.position(), Vec3.ZERO, 0, 0, 60, o.getId());
                poof(lv, u.c.add(0, 3, 0), 2.6f, true);
                sound(lv, u.c, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 6f, 1.0f);
            }
        });
    }

    // ------------------------------------------------------------------ tick
    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        tick++;
        if (!DICE.isEmpty()) {
            for (Iterator<Die> it = DICE.iterator(); it.hasNext(); ) {
                Die d = it.next();
                if (!d.o.isAlive() || d.o.hasDisconnected()) {
                    it.remove();
                    continue;
                }
                tickDie(d);
                if (d.age >= d.life) {
                    it.remove();
                }
            }
        }
        for (Iterator<Ult> it = ULTS.iterator(); it.hasNext(); ) {
            Ult u = it.next();
            if (u.o.hasDisconnected() || u.age > u.dur + 80) {
                it.remove();
                continue;
            }
            tickUlt(u);
        }
        if (!TASKS.isEmpty()) {
            List<Task> due = new ArrayList<>();
            for (Iterator<Task> it = TASKS.iterator(); it.hasNext(); ) {
                Task t = it.next();
                if (tick >= t.at) {
                    due.add(t);
                    it.remove();
                }
            }
            for (Task t : due) {
                try {
                    t.run.run();
                } catch (RuntimeException ex) {
                    com.mojang.logging.LogUtils.getLogger().warn("Baraja del Buf\u00F3n: tarea fallida", ex);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        Gambit.clearComodin(event.getEntity().getUUID());
    }

    private GambitSpells() {
    }
}
