package com.jetvalley.magiaclover.magic.gambit;

import com.jetvalley.magiaclover.magic.MagicCapability;
import com.jetvalley.magiaclover.magic.MagicManager;
import com.jetvalley.magiaclover.magic.BookType;
import com.jetvalley.magiaclover.magic.PlayerMagic;
import com.jetvalley.magiaclover.network.GambitFxPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/** La Tirada: cada hechizo de la Baraja del Bufón lanza un dado de 6 caras que decide su calidad. */
public final class Gambit {
    public static final int JACKPOTS_FOR_SECRET = 5;
    public static final int MAX_STREAK = 5;
    /** Pesos base de las caras 1..6: el Jackpot es raro y la Racha lo hace más probable. */
    private static final double[] BASE = {14, 18, 24, 24, 17.5, 2.5};
    private static final Random RNG = new Random();
    /** Quien sacó 1 la última vez no puede sacar otro 1 seguido. */
    private static final Map<UUID, Boolean> LAST_WAS_ONE = new HashMap<>();
    /** Fin de la forma Comodín por jugador (tick del servidor). */
    private static final Map<UUID, Long> COMODIN = new HashMap<>();

    /** Orden de las 37 casillas de la ruleta europea, empezando por el cero verde. */
    public static final int[] WHEEL = {0, 32, 15, 19, 4, 21, 2, 25, 17, 34, 6, 27, 13, 36, 11, 30, 8, 23, 10, 5, 24, 16, 33, 1,
            20, 14, 31, 9, 22, 18, 29, 7, 28, 12, 35, 3, 26};
    private static final java.util.Set<Integer> RED = java.util.Set.of(1, 3, 5, 7, 9, 12, 14, 16, 18, 19, 21, 23, 25, 27, 30, 32, 34, 36);

    /** Color de un numero: 0 rojo, 1 negro, 2 verde. */
    public static int colorOf(int number) {
        return number == 0 ? 2 : RED.contains(number) ? 0 : 1;
    }

    /** Un numero al azar de ese color, con su posicion en la rueda. */
    public static int randomPocket(int color) {
        java.util.List<Integer> pos = new java.util.ArrayList<>();
        for (int i = 0; i < WHEEL.length; i++) {
            if (colorOf(WHEEL[i]) == color) {
                pos.add(i);
            }
        }
        return pos.get(RNG.nextInt(pos.size()));
    }

    public static final int PIFIA = 0;
    public static final int NORMAL = 1;
    public static final int BUENA = 2;
    public static final int JACKPOT = 3;

    /** Resultado de una tirada. */
    public record Roll(int v) {
        public int tier() {
            return v == 1 ? PIFIA : v <= 3 ? NORMAL : v <= 5 ? BUENA : JACKPOT;
        }

        public boolean jackpot() {
            return v == 6;
        }

        public boolean good() {
            return v >= 4;
        }

        /** Multiplicador de daño y tamaño según la tirada. */
        public float mul() {
            return switch (tier()) {
                case PIFIA -> 0.7f;
                case NORMAL -> 1.0f;
                case BUENA -> 1.25f;
                default -> 1.6f;
            };
        }
    }

    public static boolean comodin(ServerPlayer p) {
        Long end = COMODIN.get(p.getUUID());
        return end != null && p.serverLevel().getGameTime() < end;
    }

    public static void setComodin(ServerPlayer p, long untilTick) {
        COMODIN.put(p.getUUID(), untilTick);
    }

    public static void clearComodin(UUID id) {
        COMODIN.remove(id);
    }

    /** Multiplicador general de daño de los hechizos mientras dura el Comodín. */
    public static float formMul(ServerPlayer p) {
        return comodin(p) ? 1.2f : 1.0f;
    }

    private static int draw(PlayerMagic m, boolean comodin, boolean noOne) {
        double[] w = BASE.clone();
        int r = m.streak;
        w[0] = Math.max(0, w[0] - 3.0 * r);
        w[3] += 0.8 * r;
        w[4] += 1.6 * r;
        w[5] += 0.3 * r;
        if (comodin) {
            w[0] = 0;
            w[1] = 0;
        }
        if (noOne) {
            w[0] = 0;
        }
        double total = 0;
        for (double x : w) {
            total += x;
        }
        double roll = RNG.nextDouble() * total;
        for (int i = 0; i < 6; i++) {
            roll -= w[i];
            if (roll < 0) {
                return i + 1;
            }
        }
        return 6;
    }

    /** Lanza la Tirada del hechizo. Agachado con 2 fichas: Apuesta (se tiran dos dados y vale el mejor). */
    public static Roll roll(ServerPlayer p, PlayerMagic m, boolean allowBet) {
        boolean com = comodin(p);
        boolean noOne = LAST_WAS_ONE.getOrDefault(p.getUUID(), false);
        int v = draw(m, com, noOne);
        String note = "";
        if (allowBet && p.isShiftKeyDown() && m.chips >= 2) {
            m.chips -= 2;
            int v2 = draw(m, com, noOne);
            note = "  \u00A77(Apuesta: " + v + " y " + v2 + ")";
            v = Math.max(v, v2);
        } else if (v == 1 && m.chips >= 1) {
            m.chips--;
            int v2 = draw(m, com, true);
            note = "  \u00A77(la casa te cubre: 1 ficha repite el 1)";
            v = v2;
        }
        Roll r = new Roll(v);
        LAST_WAS_ONE.put(p.getUUID(), v == 1);
        if (v == 1) {
            m.streak = 0;
            m.chips++;
        } else if (v >= 4) {
            m.streak = Math.min(MAX_STREAK, m.streak + 1);
        }
        m.lastDie = v;
        m.dieSeq++;
        ServerLevel level = p.serverLevel();
        if (v == 6) {
            m.chips += com ? 10 : 5;
            MagicManager.addSecretProgress(p, BookType.BARAJA, 1);
            MagicManager.questProgress(p, 0);
        }
        String name = switch (r.tier()) {
            case PIFIA -> "\u00A77Pifia";
            case NORMAL -> "\u00A7fTirada normal";
            case BUENA -> "\u00A7eBuena tirada";
            default -> "\u00A76\u00A7l\u00A1JACKPOT!";
        };
        p.displayClientMessage(Component.literal("\u00A7e\u2684 \u00A7f" + v + "  \u00A78\u2014  " + name + note
                + "  \u00A78[\u00A7a" + m.chips + " fichas\u00A78]").withStyle(ChatFormatting.RESET), true);
        GambitFxPacket.send(level, p.position(), new GambitFxPacket(GambitFxPacket.DIE, p.position(), Vec3.ZERO, v, 0, 36, p.getId()));
        if (v == 6) {
            level.playSound(null, p.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.2f, 1.2f);
            level.playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0f, 0.8f);
            GambitFxPacket.send(level, p.position(), new GambitFxPacket(GambitFxPacket.JACKPOT, p.position(), Vec3.ZERO, 0, 0, 50, p.getId()));
        } else if (v == 1) {
            level.playSound(null, p.blockPosition(), SoundEvents.NOTE_BLOCK_BASS.get(), SoundSource.PLAYERS, 1.0f, 0.6f);
            level.playSound(null, p.blockPosition(), SoundEvents.NOTE_BLOCK_COW_BELL.get(), SoundSource.PLAYERS, 0.8f, 0.7f);
            GambitFxPacket.send(level, p.position(), new GambitFxPacket(GambitFxPacket.POOF, p.position().add(0, 2.0, 0), Vec3.ZERO, 0.4f, 0, 1, 0));
        } else {
            level.playSound(null, p.blockPosition(), SoundEvents.NOTE_BLOCK_HAT.get(), SoundSource.PLAYERS, 0.9f, 0.8f + v * 0.1f);
            if (v >= 4) {
                level.sendParticles(net.minecraft.core.particles.ParticleTypes.FIREWORK, p.getX(), p.getY() + 1.0, p.getZ(), 10, 0.5, 0.7, 0.5, 0.08);
            }
        }
        MagicManager.sync(p);
        return r;
    }

    public static Roll roll(ServerPlayer p, PlayerMagic m) {
        return roll(p, m, true);
    }

    private static boolean solidAt(net.minecraft.world.level.BlockGetter lv, Vec3 p) {
        net.minecraft.core.BlockPos bp = net.minecraft.core.BlockPos.containing(p);
        var st = lv.getBlockState(bp);
        return !st.isAir() && !st.getCollisionShape(lv, bp).isEmpty();
    }

    /**
     * Un tick de física de un dado lanzado (servidor y cliente usan exactamente esto para que coincidan).
     * Devuelve {posición nueva, velocidad nueva, (rebotó ? 1 : 0, 0, 0)}.
     */
    public static Vec3[] stepDie(net.minecraft.world.level.BlockGetter lv, Vec3 pos, Vec3 vel, float half) {
        Vec3 v = vel.add(0, -0.035, 0);
        Vec3 np = pos.add(v);
        boolean bounced = false;
        if (solidAt(lv, np.add(0, -half, 0)) && v.y < 0) {
            v = new Vec3(v.x * 0.8, -v.y * 0.62, v.z * 0.8);
            np = pos.add(v.x, 0.02, v.z);
            bounced = true;
        } else if (solidAt(lv, np.add(v.x > 0 ? half : -half, 0, 0)) && Math.abs(v.x) > 0.01) {
            v = new Vec3(-v.x * 0.7, v.y, v.z);
            np = pos;
            bounced = true;
        } else if (solidAt(lv, np.add(0, 0, v.z > 0 ? half : -half)) && Math.abs(v.z) > 0.01) {
            v = new Vec3(v.x, v.y, -v.z * 0.7);
            np = pos;
            bounced = true;
        }
        return new Vec3[]{np, v, bounced ? new Vec3(1, 0, 0) : Vec3.ZERO};
    }

    private Gambit() {
    }
}
