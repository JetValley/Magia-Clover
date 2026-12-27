package com.jetvalley.magiaclover.magic.spells;

import com.jetvalley.magiaclover.entity.MageEntity;
import com.jetvalley.magiaclover.magic.BookType;
import com.jetvalley.magiaclover.magic.ZoneManager;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.List;
import java.util.Random;
import java.util.function.Consumer;

/**
 * Hechizos de los magos errantes. Cada libro tiene 3 ataques firma y el archimago una ultimate más ligera que la de los
 * jugadores (con aviso previo y sin destruir terreno). Todo se construye con unas pocas piezas: proyectil, rayo, explosión
 * con aviso, zona y embestida, vestidas con las partículas y los sonidos del libro.
 */
public final class MageSpells {
    private static final Random RNG = new Random();

    private MageSpells() {
    }

    // ------------------------------------------------------------------ paleta de cada libro
    private static int color(BookType b) {
        return switch (b) {
            case PLANTAS -> 0x5BD66B;
            case CUERVOS -> 0x8A4FE0;
            case GODSPEED -> 0x4FD3FF;
            case REY_MALDITO -> 0xD62828;
            case BARAJA -> 0xFFC83C;
            default -> b.color;   // libro nuevo sin hechizos propios: usa su color
        };
    }

    private static DustParticleOptions dust(BookType b, float size) {
        int c = color(b);
        return new DustParticleOptions(new Vector3f(((c >> 16) & 255) / 255f, ((c >> 8) & 255) / 255f, (c & 255) / 255f), size);
    }

    private static ParticleOptions accent(BookType b) {
        return switch (b) {
            case PLANTAS -> ParticleTypes.HAPPY_VILLAGER;
            case CUERVOS -> ParticleTypes.SOUL;
            case GODSPEED -> ParticleTypes.ELECTRIC_SPARK;
            case REY_MALDITO -> ParticleTypes.SOUL_FIRE_FLAME;
            case BARAJA -> ParticleTypes.FIREWORK;
            default -> ParticleTypes.END_ROD;
        };
    }

    private static float dmg(MageEntity m, float base) {
        return base * m.tier().dmg;
    }

    private static ServerLevel lv(MageEntity m) {
        return (ServerLevel) m.level();
    }

    private static void sound(ServerLevel lv, Vec3 at, SoundEvent ev, float vol, float pitch) {
        lv.playSound(null, at.x, at.y, at.z, ev, SoundSource.HOSTILE, vol, pitch);
    }

    private static boolean valid(Player p) {
        return p.isAlive() && !p.isCreative() && !p.isSpectator();
    }

    private static List<Player> players(ServerLevel lv, AABB box) {
        return lv.getEntitiesOfClass(Player.class, box, MageSpells::valid);
    }

    private static void hit(MageEntity m, Player p, float dmg) {
        p.invulnerableTime = 0;
        p.hurt(m.level().damageSources().indirectMagic(m, m), dmg);
    }

    private static Vec3 aim(MageEntity m, LivingEntity t, double spread) {
        Vec3 from = m.getEyePosition();
        Vec3 to = t.getEyePosition().subtract(0, 0.3, 0);
        Vec3 d = to.subtract(from).normalize();
        return d.add((RNG.nextDouble() - 0.5) * spread, (RNG.nextDouble() - 0.5) * spread, (RNG.nextDouble() - 0.5) * spread).normalize();
    }

    private static double spread(MageEntity m) {
        return switch (m.tier()) {
            case APRENDIZ -> 0.3;
            case MAGO -> 0.18;
            case AVANZADO -> 0.08;
            default -> 0.03;
        };
    }

    /** Aura del archimago: anillo de polvo del color de su libro y chispas en la mano. */
    public static void aura(ServerLevel lv, MageEntity m) {
        double a = m.tickCount * 0.25;
        lv.sendParticles(dust(m.bookType(), 1.2f), m.getX() + Math.cos(a) * 0.9, m.getY() + 0.2 + (m.tickCount % 20) * 0.1, m.getZ() + Math.sin(a) * 0.9, 1, 0, 0, 0, 0);
        lv.sendParticles(accent(m.bookType()), m.getX(), m.getY() + 1.0, m.getZ(), 1, 0.4, 0.6, 0.4, 0.02);
    }

    // ------------------------------------------------------------------ piezas
    private static void projectile(MageEntity m, Vec3 from, Vec3 dir, double speed, int life, float damage, ParticleOptions trail,
                                   Consumer<Player> effect, boolean homing, boolean fire) {
        ServerLevel lv = lv(m);
        final Vec3[] p = {from};
        final Vec3[] d = {dir.normalize()};
        final boolean[] dead = {false};
        sound(lv, from, SoundEvents.ILLUSIONER_CAST_SPELL, 1.0f, 1.3f);
        ZoneManager.add(lv, () -> dead[0] ? null : p[0], life, (level, pos, age) -> {
            if (homing && m.getTarget() != null) {
                Vec3 to = m.getTarget().getEyePosition().subtract(pos).normalize();
                d[0] = d[0].scale(0.88).add(to.scale(0.12)).normalize();
            }
            Vec3 next = pos.add(d[0].scale(speed));
            var br = level.clip(new ClipContext(pos, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, m));
            if (br.getType() != HitResult.Type.MISS) {
                next = br.getLocation();
                dead[0] = true;
            }
            for (Player pl : players(level, new AABB(pos, next).inflate(0.55))) {
                hit(m, pl, damage);
                if (fire) {
                    pl.setSecondsOnFire(4);
                }
                if (effect != null) {
                    effect.accept(pl);
                }
                dead[0] = true;
            }
            level.sendParticles(trail, pos.x, pos.y, pos.z, 3, 0.05, 0.05, 0.05, 0.0);
            level.sendParticles(accent(m.bookType()), pos.x, pos.y, pos.z, 1, 0.1, 0.1, 0.1, 0.02);
            if (dead[0]) {
                level.sendParticles(ParticleTypes.POOF, next.x, next.y, next.z, 6, 0.2, 0.2, 0.2, 0.05);
                level.sendParticles(accent(m.bookType()), next.x, next.y, next.z, 12, 0.3, 0.3, 0.3, 0.1);
                sound(level, next, SoundEvents.GENERIC_EXPLODE, 0.5f, 1.6f);
            }
            p[0] = next;
        });
    }

    /** Rayo instantáneo que no atraviesa bloques. */
    private static void beam(MageEntity m, Vec3 dir, double range, float damage, ParticleOptions p, Consumer<Player> effect) {
        ServerLevel lv = lv(m);
        Vec3 from = m.getEyePosition().subtract(0, 0.2, 0);
        Vec3 to = from.add(dir.scale(range));
        var br = lv.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, m));
        Vec3 end = br.getType() == HitResult.Type.MISS ? to : br.getLocation();
        double len = from.distanceTo(end);
        for (double s = 0; s < len; s += 0.45) {
            Vec3 q = from.add(dir.scale(s));
            lv.sendParticles(p, q.x, q.y, q.z, 1, 0.03, 0.03, 0.03, 0.0);
        }
        for (Player pl : players(lv, new AABB(from, end).inflate(1.0))) {
            if (pl.getBoundingBox().inflate(0.35).clip(from, end).isPresent()) {
                hit(m, pl, damage);
                if (effect != null) {
                    effect.accept(pl);
                }
            }
        }
        sound(lv, from, SoundEvents.BEACON_ACTIVATE, 0.6f, 2.0f);
    }

    /** Explosión con aviso: un círculo en el suelo se cierra y a los {@code delay} ticks golpea a quien siga dentro. */
    private static void burst(MageEntity m, Vec3 center, double radius, int delay, float damage, ParticleOptions ring, ParticleOptions boom,
                              Consumer<Player> effect, boolean launch) {
        ServerLevel lv = lv(m);
        sound(lv, center, SoundEvents.EVOKER_PREPARE_ATTACK, 1.0f, 1.0f);
        ZoneManager.add(lv, () -> center, delay + 2, (level, pos, age) -> {
            if (age < delay) {
                int n = 22;
                double rr = radius * (0.35 + 0.65 * (1 - age / (double) delay));
                for (int i = 0; i < n; i++) {
                    double a = i * Math.PI * 2 / n + age * 0.1;
                    level.sendParticles(ring, pos.x + Math.cos(a) * radius, pos.y + 0.1, pos.z + Math.sin(a) * radius, 1, 0, 0, 0, 0);
                    level.sendParticles(ring, pos.x + Math.cos(a) * rr, pos.y + 0.1, pos.z + Math.sin(a) * rr, 1, 0, 0, 0, 0);
                }
            } else if (age == delay) {
                level.sendParticles(boom, pos.x, pos.y + 0.6, pos.z, 40 + (int) (radius * 8), radius * 0.45, 0.5, radius * 0.45, 0.12);
                level.sendParticles(ParticleTypes.EXPLOSION, pos.x, pos.y + 0.4, pos.z, 1 + (int) radius / 3, radius * 0.3, 0.2, radius * 0.3, 0);
                sound(level, pos, SoundEvents.GENERIC_EXPLODE, 0.9f, 1.3f);
                for (Player pl : players(level, new AABB(pos, pos).inflate(radius, 3.5, radius))) {
                    if (Math.hypot(pl.getX() - pos.x, pl.getZ() - pos.z) <= radius) {
                        hit(m, pl, damage);
                        if (launch) {
                            pl.setDeltaMovement(pl.getDeltaMovement().add(0, 0.55, 0));
                            pl.hurtMarked = true;
                        }
                        if (effect != null) {
                            effect.accept(pl);
                        }
                    }
                }
            }
        });
    }

    /** Zona persistente: daña y aplica un efecto cada {@code every} ticks a quien esté dentro. */
    private static void zone(MageEntity m, Vec3 center, double radius, int duration, int every, float damage, ParticleOptions p,
                             Consumer<Player> effect, Consumer<Vec3> flair) {
        ServerLevel lv = lv(m);
        ZoneManager.add(lv, () -> center, duration, (level, pos, age) -> {
            for (int i = 0; i < 6; i++) {
                double a = RNG.nextDouble() * Math.PI * 2;
                double r = Math.sqrt(RNG.nextDouble()) * radius;
                level.sendParticles(p, pos.x + Math.cos(a) * r, pos.y + 0.2 + RNG.nextDouble() * 2.0, pos.z + Math.sin(a) * r, 1, 0, 0.02, 0, 0.01);
            }
            if (age % every == 0) {
                for (Player pl : players(level, new AABB(pos, pos).inflate(radius, 4, radius))) {
                    if (Math.hypot(pl.getX() - pos.x, pl.getZ() - pos.z) <= radius) {
                        hit(m, pl, damage);
                        if (effect != null) {
                            effect.accept(pl);
                        }
                    }
                }
                if (flair != null) {
                    flair.accept(pos);
                }
            }
        });
    }

    /** Embestida: el mago sale disparado hacia el objetivo y golpea al llegar. */
    private static void dash(MageEntity m, LivingEntity t, float damage, ParticleOptions trail) {
        ServerLevel lv = lv(m);
        final boolean[] done = {false};
        sound(lv, m.position(), SoundEvents.LIGHTNING_BOLT_THUNDER, 0.6f, 2.0f);
        ZoneManager.add(lv, () -> m.isAlive() && !done[0] ? m.position() : null, 10, (level, pos, age) -> {
            Vec3 to = t.position().add(0, 0.2, 0).subtract(m.position());
            if (to.length() < 2.0) {
                done[0] = true;
                if (t instanceof Player pl && valid(pl)) {
                    hit(m, pl, damage);
                    pl.knockback(1.2, m.getX() - pl.getX(), m.getZ() - pl.getZ());
                }
                level.sendParticles(ParticleTypes.FLASH, t.getX(), t.getY() + 1, t.getZ(), 1, 0, 0, 0, 0);
                return;
            }
            m.setDeltaMovement(to.normalize().scale(1.5));
            m.hurtMarked = true;
            level.sendParticles(trail, pos.x, pos.y + 1.0, pos.z, 8, 0.3, 0.5, 0.3, 0.05);
        });
    }

    private static void slow(Player p, int ticks, int amp) {
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, amp));
    }

    // ------------------------------------------------------------------ ataques firma por libro
    public static void cast(MageEntity m, LivingEntity t, int idx) {
        ServerLevel lv = lv(m);
        BookType b = m.bookType();
        Vec3 eye = m.getEyePosition();
        Vec3 d = aim(m, t, spread(m));
        DustParticleOptions dust = dust(b, 1.3f);
        Vec3 tp = t.position();
        switch (b) {
            case PLANTAS -> {
                if (idx == 0) {
                    // Cañón de Flor
                    projectile(m, eye, d, 0.9, 40, dmg(m, 6f), dust, p -> p.addEffect(new MobEffectInstance(MobEffects.POISON, 40, 0)), false, false);
                } else if (idx == 1) {
                    // Látigo de Vides: tira del jugador hacia el mago
                    beam(m, d, 14, dmg(m, 4f), ParticleTypes.COMPOSTER, p -> {
                        Vec3 pull = m.position().subtract(p.position()).normalize().scale(1.1);
                        p.setDeltaMovement(pull.x, 0.3, pull.z);
                        p.hurtMarked = true;
                    });
                } else {
                    // Zarzas: círculo que inmoviliza
                    burst(m, tp, 3.2, 26, dmg(m, 5f), dust, ParticleTypes.SPORE_BLOSSOM_AIR, p -> slow(p, 60, 3), false);
                }
            }
            case CUERVOS -> {
                if (idx == 0) {
                    // Plumas afiladas: abanico de 3
                    for (int i = -1; i <= 1; i++) {
                        Vec3 side = d.cross(new Vec3(0, 1, 0)).normalize().scale(i * 0.12);
                        projectile(m, eye, d.add(side).normalize(), 1.1, 36, dmg(m, 4f), dust, null, false, false);
                    }
                } else if (idx == 1) {
                    // Bandada: proyectil lento que persigue y ciega
                    projectile(m, eye, d, 0.55, 80, dmg(m, 6f), ParticleTypes.SMOKE, p -> p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 50, 0)), true, false);
                } else {
                    // Peste negra: nube venenosa
                    zone(m, tp, 3.5, 70, 10, dmg(m, 1.5f), ParticleTypes.SQUID_INK,
                            p -> p.addEffect(new MobEffectInstance(MobEffects.WITHER, 50, 0)), null);
                }
            }
            case GODSPEED -> {
                if (idx == 0) {
                    // Estampida: embestida relámpago
                    dash(m, t, dmg(m, 7f), ParticleTypes.ELECTRIC_SPARK);
                } else if (idx == 1) {
                    // Rayo cinético
                    beam(m, d, 26, dmg(m, 8f), dust, p -> p.knockback(0.9, m.getX() - p.getX(), m.getZ() - p.getZ()));
                } else {
                    // Estela eléctrica: onda alrededor del mago que aparta y lo acelera
                    burst(m, m.position(), 4.2, 14, dmg(m, 5f), ParticleTypes.ELECTRIC_SPARK, ParticleTypes.END_ROD,
                            p -> p.knockback(1.4, m.getX() - p.getX(), m.getZ() - p.getZ()), false);
                    m.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 100, 1, false, false));
                }
            }
            case REY_MALDITO -> {
                if (idx == 0) {
                    // Corte: tajo largo
                    beam(m, d, 22, dmg(m, 8f), ParticleTypes.SWEEP_ATTACK, null);
                    beam(m, d, 22, 0f, dust, null);
                } else if (idx == 1) {
                    // Flecha de fuego
                    projectile(m, eye, d, 1.0, 44, dmg(m, 7f), ParticleTypes.FLAME, null, false, true);
                } else {
                    // Telaraña: red que frena
                    burst(m, tp, 3.4, 22, dmg(m, 5f), ParticleTypes.SOUL_FIRE_FLAME, ParticleTypes.CRIMSON_SPORE, p -> slow(p, 80, 2), false);
                }
            }
            case BARAJA -> {
                if (idx == 0) {
                    // Dado: la tirada decide el daño
                    int roll = 1 + RNG.nextInt(6);
                    float base = roll == 1 ? 0f : roll <= 3 ? 4f : roll <= 5 ? 7f : 12f;
                    if (roll == 1) {
                        lv.sendParticles(ParticleTypes.SMOKE, m.getX(), m.getY() + 2.2, m.getZ(), 10, 0.3, 0.2, 0.3, 0.02);
                    }
                    final int r = roll;
                    projectile(m, eye, d, 0.85, 40, dmg(m, Math.max(base, 0.5f)), dust, p -> {
                        if (r >= 4) {
                            slow(p, 50, 1);
                        }
                        if (r == 6) {
                            p.addEffect(new MobEffectInstance(MobEffects.GLOWING, 100, 0));
                        }
                    }, false, false);
                } else if (idx == 1) {
                    // Lluvia de cartas: abanico de 5
                    for (int i = -2; i <= 2; i++) {
                        Vec3 side = d.cross(new Vec3(0, 1, 0)).normalize().scale(i * 0.1);
                        projectile(m, eye, d.add(side).normalize(), 1.0, 34, dmg(m, 3f), ParticleTypes.CRIT, null, false, false);
                    }
                } else {
                    // Ruleta: el efecto lo decide el azar
                    burst(m, tp, 3.6, 24, dmg(m, 4f), dust, ParticleTypes.FIREWORK, p -> {
                        switch (RNG.nextInt(3)) {
                            case 0 -> p.addEffect(new MobEffectInstance(MobEffects.POISON, 60, 0));
                            case 1 -> p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 120, 0));
                            default -> slow(p, 80, 2);
                        }
                    }, true);
                }
            }
            default -> {
                // libro nuevo sin ataques a medida: proyectil, rayo y explosión con aviso, con el color del libro
                if (idx == 0) {
                    projectile(m, eye, d, 0.95, 40, dmg(m, 6f), dust, null, false, false);
                } else if (idx == 1) {
                    beam(m, d, 24, dmg(m, 7f), dust, p -> p.knockback(0.6, m.getX() - p.getX(), m.getZ() - p.getZ()));
                } else {
                    burst(m, tp, 3.4, 24, dmg(m, 5f), dust, accent(b), p -> slow(p, 60, 1), false);
                }
            }
        }
    }

    // ------------------------------------------------------------------ ultimates del archimago
    public static void ultimate(MageEntity m, LivingEntity t) {
        ServerLevel lv = lv(m);
        BookType b = m.bookType();
        Vec3 c = t.position();
        DustParticleOptions dust = dust(b, 1.8f);
        sound(lv, m.position(), SoundEvents.WITHER_SPAWN, 1.2f, 1.2f);
        for (Player pl : players(lv, new AABB(m.blockPosition()).inflate(40))) {
            pl.displayClientMessage(net.minecraft.network.chat.Component.literal("✦ " + ultName(b) + " ✦").withStyle(net.minecraft.ChatFormatting.BOLD), true);
        }
        switch (b) {
            case PLANTAS -> {
                // Girasol Radiante: gran círculo que estalla en luz
                burst(m, c, 11, 55, 16f, dust, ParticleTypes.END_ROD, p -> p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0)), true);
                zone(m, c, 11, 80, 10, 2f, ParticleTypes.HAPPY_VILLAGER, p -> slow(p, 30, 1), null);
            }
            case CUERVOS -> {
                // Noche de Mil Alas: oscuridad y lluvia de plumas
                zone(m, c, 11, 140, 8, 2.5f, ParticleTypes.SQUID_INK, p -> p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 60, 0)), pos -> {
                    for (int i = 0; i < 3; i++) {
                        double a = RNG.nextDouble() * Math.PI * 2, r = Math.sqrt(RNG.nextDouble()) * 11;
                        burst(m, pos.add(Math.cos(a) * r, 0, Math.sin(a) * r), 2.2, 16, 7f, dust, ParticleTypes.SOUL, null, false);
                    }
                });
            }
            case GODSPEED -> {
                // Torbellino: rayos cayendo sin parar alrededor del objetivo
                zone(m, c, 13, 120, 6, 1.5f, ParticleTypes.ELECTRIC_SPARK, null, pos -> {
                    double a = RNG.nextDouble() * Math.PI * 2, r = Math.sqrt(RNG.nextDouble()) * 13;
                    Vec3 s = pos.add(Math.cos(a) * r, 0, Math.sin(a) * r);
                    LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(lv);
                    if (bolt != null) {
                        bolt.moveTo(s.x, s.y, s.z);
                        bolt.setVisualOnly(true);
                        lv.addFreshEntity(bolt);
                    }
                    burst(m, s, 2.4, 6, 9f, dust, ParticleTypes.END_ROD, null, false);
                });
            }
            case REY_MALDITO -> {
                // Santuario Malevolente: cortes por todo el área durante varios segundos
                zone(m, c, 13, 160, 8, 3f, ParticleTypes.SOUL_FIRE_FLAME, p -> slow(p, 30, 1), pos -> {
                    for (int i = 0; i < 4; i++) {
                        double a = RNG.nextDouble() * Math.PI * 2, r = Math.sqrt(RNG.nextDouble()) * 13;
                        lv.sendParticles(ParticleTypes.SWEEP_ATTACK, pos.x + Math.cos(a) * r, pos.y + 1 + RNG.nextDouble() * 3, pos.z + Math.sin(a) * r, 1, 0.3, 0.3, 0.3, 0);
                    }
                });
            }
            case BARAJA -> {
                // La Casa Siempre Gana: dados gigantes que caen sobre el jugador
                zone(m, c, 13, 150, 25, 0f, ParticleTypes.FIREWORK, null, pos -> {
                    for (int i = 0; i < 3; i++) {
                        double a = RNG.nextDouble() * Math.PI * 2, r = Math.sqrt(RNG.nextDouble()) * 12;
                        burst(m, pos.add(Math.cos(a) * r, 0, Math.sin(a) * r), 2.8, 18, 11f, dust, ParticleTypes.FIREWORK, null, true);
                    }
                    burst(m, t.position(), 2.8, 20, 11f, dust, ParticleTypes.FIREWORK, null, true);
                });
            }
            default -> {
                // ultimate genérica: gran círculo con aviso y una zona de explosiones aleatorias
                burst(m, c, 10, 55, 15f, dust, accent(b), p -> slow(p, 40, 1), true);
                zone(m, c, 11, 120, 20, 0f, accent(b), null, pos -> {
                    for (int i = 0; i < 3; i++) {
                        double a = RNG.nextDouble() * Math.PI * 2, r = Math.sqrt(RNG.nextDouble()) * 11;
                        burst(m, pos.add(Math.cos(a) * r, 0, Math.sin(a) * r), 2.4, 16, 8f, dust, accent(b), null, false);
                    }
                });
            }
        }
    }

    public static String ultName(BookType b) {
        return switch (b) {
            case PLANTAS -> "Girasol Radiante";
            case CUERVOS -> "Noche de Mil Alas";
            case GODSPEED -> "Torbellino Relámpago";
            case REY_MALDITO -> "Santuario Malevolente";
            case BARAJA -> "La Casa Siempre Gana";
            default -> "Ultimate";
        };
    }
}
