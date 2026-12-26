package com.jetvalley.magiaclover.world;

import com.jetvalley.magiaclover.entity.CasinoBossEntity;
import com.jetvalley.magiaclover.network.GambitFxPacket;
import com.jetvalley.magiaclover.network.ShinFxPacket;
import com.jetvalley.magiaclover.registry.ModEntities;
import com.jetvalley.magiaclover.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Reunión con Mammón: una apuesta al azar entre dos casillas del suelo (quien no se para en una, pierde), la escena en la
 * que el jefe se levanta del trono, el combate con sus "Doble o nada" y el cierre (cofre y salida).
 * Estados: 0 llegada · 1 apuesta abierta · 2 suspenso · 3 escena del jefe · 4 combate · 5 terminado.
 */
public final class CasinoBoss {
    private CasinoBoss() {
    }

    private static final UUID SOUL_ID = UUID.fromString("c0a5e0a0-5a11-4e0d-9b1a-3f3a6d6e0b01");
    private static final double PAD_R = 4.6, PAD_DX = 13;

    /** Apuestas de cara o cruz: etiqueta izquierda, derecha y qué se "tira". */
    private static final String[][] BETS = {
            {"CARA", "CRUZ", "la moneda"},
            {"ROJO", "NEGRO", "la ruleta"},
            {"PAR", "IMPAR", "el dado"},
            {"ALTO (4-6)", "BAJO (1-3)", "el dado"},
            {"CARTA ROJA", "CARTA NEGRA", "la baraja"},
    };

    private static final class Bet {
        int labels0, purpose, win; // purpose 0 reunión, 1 y 2 doble o nada
        boolean swap;
        int stage;                 // 0 abierta, 1 suspenso
        long deadline, resolveAt, lastFx;
        Entity signL, signR;
    }

    private static final class Fight {
        int sub; // 0 llegada · 1 apuesta de reunión · 3 escena del jefe · 4 combate · 5 terminado
        long t0, lastSeen;
        UUID boss;
        Bet bet;
        boolean done;
        int count;
        float baseHp;
    }

    private static final Map<Integer, Fight> FIGHTS = new HashMap<>();
    private static final Set<UUID> PAWNED = new HashSet<>();

    // ------------------------------------------------------------------ utilidades
    private static Vec3 padPos(int cx, int side) {
        return new Vec3(cx + 0.5 + (side == 0 ? -PAD_DX : PAD_DX), CasinoBuilder.BY + 0.06, CasinoBuilder.ZA + 0.5);
    }

    private static String label(Bet b, int side) {
        return BETS[b.labels0][b.swap ? 1 - side : side];
    }

    public static void speak(ServerLevel dl, Vec3 near, String msg) {
        for (ServerPlayer p : dl.players()) {
            if (Math.abs(p.getX() - near.x) < 200) {
                p.displayClientMessage(Component.literal("§4§lMammón§r§7: §f" + msg), false);
            }
        }
    }

    public static void titleAll(ServerLevel dl, Vec3 near, String main, String sub) {
        for (ServerPlayer p : dl.players()) {
            if (Math.abs(p.getX() - near.x) < 200) {
                p.connection.send(new ClientboundSetTitlesAnimationPacket(8, 60, 20));
                p.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal(sub)));
                p.connection.send(new ClientboundSetTitleTextPacket(Component.literal(main)));
            }
        }
    }

    private static void padFx(ServerLevel dl, Vec3 p, int color, int life) {
        GambitFxPacket.send(dl, p, new GambitFxPacket(GambitFxPacket.WARN, p, Vec3.ZERO, (float) PAD_R, 0, life, color));
    }

    private static CasinoBossEntity boss(ServerLevel dl, Fight f) {
        if (f.boss == null) {
            return null;
        }
        Entity e = dl.getEntity(f.boss);
        return e instanceof CasinoBossEntity b && b.isAlive() ? b : null;
    }

    private static List<ServerPlayer> alive(List<ServerPlayer> ps) {
        List<ServerPlayer> l = new ArrayList<>();
        for (ServerPlayer p : ps) {
            if (p.isAlive() && !p.isSpectator() && !DungeonManager.isExpelling(p)) {
                l.add(p);
            }
        }
        return l;
    }

    // ------------------------------------------------------------------ ciclo de vida
    static void reset(ServerLevel dl, DungeonData.Instance in) {
        Fight f = FIGHTS.remove(in.id);
        for (Entity e : dl.getEntities((Entity) null, CasinoManager.range(in), e -> e instanceof CasinoBossEntity || e.getTags().contains("casino_bet"))) {
            e.discard();
        }
        if (f != null && f.bet != null) {
            killSigns(f.bet);
        }
        for (ServerPlayer p : dl.players()) {
            unpawn(p);
        }
    }

    static void begin(ServerLevel dl, DungeonData d, DungeonData.Instance in, List<ServerPlayer> ps, long t) {
        if (FIGHTS.containsKey(in.id)) {
            in.stage = 5;
            return;
        }
        int cx = CasinoManager.cxOf(in);
        List<ServerPlayer> a = alive(ps);
        Fight f = new Fight();
        f.t0 = t;
        f.lastSeen = t;
        f.count = Math.max(1, a.size());
        f.baseHp = (float) (2600 * (1 + 0.55 * Math.max(0, f.count - 1)));
        FIGHTS.put(in.id, f);
        in.stage = 5;
        CasinoBuilder.setGate(dl, cx, 3, true);
        CasinoBossEntity b = ModEntities.MAMMON.get().create(dl);
        double sx = cx + 0.5;
        Vec3 seat = new Vec3(sx, CasinoBuilder.BY, CasinoBuilder.Z_THRONE - 2.5);
        Vec3 stand = new Vec3(sx, CasinoBuilder.BY + 3, CasinoBuilder.Z_DAIS + 8.5);
        Vec3 land = new Vec3(sx, CasinoBuilder.BY, CasinoBuilder.ZA + 20.5);
        b.moveTo(seat.x, seat.y, seat.z, 180f, 0f);
        b.setup(in.id, sx, CasinoBuilder.ZA + 0.5, CasinoBuilder.BY, seat, stand, land);
        b.setBossHealth(f.baseHp);
        b.sit();
        dl.addFreshEntity(b);
        f.boss = b.getUUID();
        f.sub = 0;
        titleAll(dl, seat, "§4§l✦ MAMMÓN ✦", "§7Serafín de la Casa");
        CasinoManager.sound(dl, seat.x, seat.y + 8, seat.z, ModSounds.CASA_STING.get(), 14f, 0.6f);
        CasinoManager.sound(dl, seat.x, seat.y + 8, seat.z, ModSounds.CASA_BOOM.get(), 10f, 0.5f);
        GambitFxPacket.send(dl, seat, new GambitFxPacket(GambitFxPacket.SHOCK, new Vec3(sx, CasinoBuilder.BY + 0.1, CasinoBuilder.ZA), Vec3.ZERO, 40f, 0, 40, 0));
        ShinFxPacket.send(dl, seat, new ShinFxPacket(ShinFxPacket.SHAKE, Vec3.ZERO, Vec3.ZERO, 0.7f, 0, 30, 0));
        speak(dl, seat, "Vaya, vaya... carne fresca en mi casa.");
        d.setDirty();
    }

    private static Bet makeBet(ServerLevel dl, int cx, int purpose, long now) {
        Bet b = new Bet();
        b.purpose = purpose;
        b.labels0 = dl.random.nextInt(BETS.length);
        b.swap = dl.random.nextBoolean();
        b.win = dl.random.nextInt(2);
        b.deadline = now + (purpose == 0 ? 340 : 260);
        for (int side = 0; side < 2; side++) {
            Vec3 p = padPos(cx, side);
            String col = side == 0 ? "§e" : "§b";
            Entity e = CasinoManager.sign(dl, p.x, CasinoBuilder.BY + 5.2, p.z, col + "§l" + label(b, side) + "\n§7" + (side == 0 ? "◀ izquierda" : "derecha ▶"), 2.6f);
            if (e != null) {
                e.addTag("casino_bet");
            }
            if (side == 0) {
                b.signL = e;
            } else {
                b.signR = e;
            }
        }
        return b;
    }

    private static void killSigns(Bet b) {
        if (b.signL != null) {
            b.signL.discard();
        }
        if (b.signR != null) {
            b.signR.discard();
        }
    }

    // ------------------------------------------------------------------ bucle
    static void tick(ServerLevel dl, DungeonData d, DungeonData.Instance in, List<ServerPlayer> ps, long t) {
        Fight f = FIGHTS.get(in.id);
        if (f == null) {
            if (in.stage == 5 || in.stage == 6) {
                begin(dl, d, in, ps, t);
            }
            return;
        }
        int cx = CasinoManager.cxOf(in);
        // los que llegan tarde (o se escapan hacia atrás) vuelven a la sala del trono
        if (f.sub < 5 && t % 10 == 0) {
            for (ServerPlayer p : alive(ps)) {
                if (!p.isCreative() && p.getZ() < CasinoBuilder.RIB[3] + 6) {
                    p.teleportTo(dl, cx + 0.5 + (dl.random.nextDouble() - 0.5) * 10, CasinoBuilder.BY, CasinoBuilder.RIB[3] + 20, 0f, 0f);
                }
            }
        }
        CasinoBossEntity boss = boss(dl, f);
        if (boss != null) {
            f.lastSeen = t;
        }
        switch (f.sub) {
            case 0 -> {
                if (t - f.t0 >= 90) {
                    speak(dl, new Vec3(cx, 64, CasinoBuilder.Z_THRONE), "Aquí todos apuestan. Una sola mano, y que decida la casa.");
                    f.bet = makeBet(dl, cx, 0, t);
                    f.sub = 1;
                    CasinoManager.chat(ps, "§6Mammón: §7Elegid una casilla del suelo: quien no esté en ninguna, §cpierde§7.");
                }
            }
            case 3 -> {
                if (boss == null && t - f.lastSeen > 80) {
                    finish(dl, d, in, f, ps, t);
                }
            }
            case 4 -> {
                if (f.done || (boss == null && t - f.lastSeen > 100)) {
                    finish(dl, d, in, f, ps, t);
                }
            }
            default -> {
            }
        }
        if (f.bet != null && f.sub != 5) {
            tickBet(dl, d, in, f, ps, t, cx);
        }
        if (in.stage == 5 && f.sub >= 4) {
            in.stage = 6;
            d.setDirty();
        }
    }

    private static void tickBet(ServerLevel dl, DungeonData d, DungeonData.Instance in, Fight f, List<ServerPlayer> ps, long t, int cx) {
        Bet b = f.bet;
        if (t - b.lastFx >= 36) {
            b.lastFx = t;
            padFx(dl, padPos(cx, 0), 1, 44);
            padFx(dl, padPos(cx, 1), 2, 44);
        }
        if (b.stage == 0) {
            long left = b.deadline - t;
            if (t % 10 == 0) {
                for (ServerPlayer p : alive(ps)) {
                    int pad = padOf(p, cx);
                    String where = pad < 0 ? "§cNo estás en ninguna casilla" : "§aApuestas a §e§l" + label(b, pad);
                    p.displayClientMessage(Component.literal("§6" + (b.purpose == 0 ? "La apuesta" : "§e¿Doble o nada?") + " §7(" + BETS[b.labels0][2] + ") · §e" + label(b, 0) + " §7◀ ▶ §b" + label(b, 1) + " §7· " + where + " §7· §f" + Math.max(0, (left + 19) / 20) + "s"), true);
                }
            }
            if (left <= 0) {
                b.stage = 1;
                b.resolveAt = t + 70;
                CasinoManager.sound(dl, cx, CasinoBuilder.BY + 2, CasinoBuilder.ZA, ModSounds.CASA_DRUMROLL.get(), 8f, 1f);
                for (ServerPlayer p : alive(ps)) {
                    p.displayClientMessage(Component.literal("§6Se acabó el tiempo... §7la casa tira " + BETS[b.labels0][2] + "."), true);
                }
            }
        } else {
            if (t % 6 == 0) {
                CasinoManager.sound(dl, cx, CasinoBuilder.BY + 2, CasinoBuilder.ZA, ModSounds.CASA_TICK.get(), 3f, 0.8f + (70 - Math.max(0, b.resolveAt - t)) / 90f);
            }
            if (t >= b.resolveAt) {
                resolve(dl, d, in, f, ps, t, cx);
            }
        }
    }

    private static int padOf(ServerPlayer p, int cx) {
        for (int side = 0; side < 2; side++) {
            Vec3 pp = padPos(cx, side);
            if (Math.hypot(p.getX() - pp.x, p.getZ() - pp.z) <= PAD_R && Math.abs(p.getY() - CasinoBuilder.BY) < 4) {
                return side;
            }
        }
        return -1;
    }

    private static void resolve(ServerLevel dl, DungeonData d, DungeonData.Instance in, Fight f, List<ServerPlayer> ps, long t, int cx) {
        Bet b = f.bet;
        f.bet = null;
        int wins = 0, total = 0;
        List<ServerPlayer> a = alive(ps);
        Vec3 wp = padPos(cx, b.win), lp = padPos(cx, 1 - b.win);
        padFx(dl, wp, 3, 50);
        padFx(dl, lp, 0, 50);
        String won = label(b, b.win);
        for (ServerPlayer p : a) {
            total++;
            boolean w = padOf(p, cx) == b.win;
            if (w) {
                wins++;
            }
            if (b.purpose == 0) {
                if (w) {
                    p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 2400, 1));
                    p.displayClientMessage(Component.literal("§a✔ Ganaste tu apuesta: §7la casa te presta su suerte (§eabsorción§7)."), false);
                } else {
                    pawn(p);
                    p.displayClientMessage(Component.literal("§4✖ Perdiste: §7tu alma ha sido §cempeñada §7(−3 corazones durante el combate)."), false);
                }
            } else {
                if (w) {
                    p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 600, 1));
                    p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 160, 1));
                    p.displayClientMessage(Component.literal("§a✔ ¡Doble! §7Tu apuesta salió bien."), false);
                } else {
                    p.hurt(dl.damageSources().magic(), 6f);
                    p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 2));
                    p.displayClientMessage(Component.literal("§c✖ Nada. §7La casa cobra."), false);
                }
            }
        }
        boolean groupWon = total > 0 && wins * 2 > total;
        titleAll(dl, wp, "§e§l" + won + "!", "§7Ha salido " + BETS[b.labels0][2] + "...");
        CasinoManager.sound(dl, wp.x, wp.y + 2, wp.z, ModSounds.CASA_STING.get(), 10f, 1f);
        CasinoManager.sound(dl, wp.x, wp.y + 2, wp.z, groupWon ? ModSounds.CASA_JACKPOT.get() : ModSounds.CASA_BELL.get(), 8f, 1f);
        dl.sendParticles(ParticleTypes.FIREWORK, wp.x, wp.y + 2, wp.z, 60, 2, 2, 2, 0.2);
        killSigns(b);
        CasinoBossEntity boss = boss(dl, f);
        if (b.purpose == 0) {
            if (boss != null) {
                boss.setBossHealth(f.baseHp * (groupWon ? 0.85f : 1f));
                boss.startIntro(!groupWon);
            }
            f.sub = 3;
        } else {
            f.sub = 4;
            if (boss != null) {
                boss.endBet(groupWon);
                speak(dl, boss.position(), groupWon ? "Tch... Tuvisteis suerte. Una vez." : "¿Veis? La casa siempre recupera lo que presta.");
            }
        }
        d.setDirty();
    }

    /** Lo pide el jefe al bajar de fase: pausa el combate y abre un doble o nada. */
    public static boolean requestBet(ServerLevel dl, int inst, CasinoBossEntity boss, int phase) {
        Fight f = FIGHTS.get(inst);
        if (f == null || f.bet != null) {
            return false;
        }
        int cx = (int) Math.floor(boss.ax);
        boss.beginBet();
        boss.moveTo(cx + 0.5, CasinoBuilder.BY, CasinoBuilder.ZA + 22.5, 180f, 0f);
        ShinFxPacket.send(dl, boss.position(), new ShinFxPacket(ShinFxPacket.FLASH, Vec3.ZERO, Vec3.ZERO, 0, 0, 8, 5));
        speak(dl, boss.position(), phase == 1 ? "Qué aburrido... ¿Doble o nada? Elegid." : "¡Basta! Una última apuesta... ¿doble o nada?");
        f.bet = makeBet(dl, cx, phase, dl.getGameTime());
        return true;
    }

    public static void fightStarted(ServerLevel dl, int inst, CasinoBossEntity boss) {
        Fight f = FIGHTS.get(inst);
        if (f != null) {
            f.sub = 4;
        }
        titleAll(dl, boss.position(), "§c§l¡A JUGAR!", "§7Derrota a la casa");
    }

    public static void bossDone(ServerLevel dl, int inst) {
        Fight f = FIGHTS.get(inst);
        if (f != null) {
            f.done = true;
        }
    }

    // ------------------------------------------------------------------ cierre
    private static void finish(ServerLevel dl, DungeonData d, DungeonData.Instance in, Fight f, List<ServerPlayer> ps, long t) {
        if (f.sub == 5) {
            return;
        }
        f.sub = 5;
        int cx = CasinoManager.cxOf(in);
        BlockPos chest = new BlockPos(cx, CasinoBuilder.BY, CasinoBuilder.ZA + 6);
        dl.setBlock(chest, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.NORTH), 3);
        DungeonManager.fillLoot(dl, chest, 4, 3, dl.random);
        dl.sendParticles(ParticleTypes.WAX_ON, chest.getX() + 0.5, chest.getY() + 1, chest.getZ() + 0.5, 60, 0.6, 1.0, 0.6, 0.05);
        ExitPortals.spawn(dl, in.arenaCenter, CasinoBuilder.FLOOR, 4);
        CasinoManager.say(ps, "§6✔ Mammón ha caído. §7La casa pierde... por esta noche.");
        for (ServerPlayer rp : ps) {
            if (!rp.getInventory().add(new net.minecraft.world.item.ItemStack(com.jetvalley.magiaclover.registry.ModItems.MARKED_CHIP.get(), 1 + dl.random.nextInt(2)))) {
                rp.drop(new net.minecraft.world.item.ItemStack(com.jetvalley.magiaclover.registry.ModItems.MARKED_CHIP.get()), false);
            }
            if (!rp.getInventory().contains(new net.minecraft.world.item.ItemStack(com.jetvalley.magiaclover.registry.ModItems.MAMMON_CHIP.get()))) {
                if (!rp.getInventory().add(new net.minecraft.world.item.ItemStack(com.jetvalley.magiaclover.registry.ModItems.MAMMON_CHIP.get()))) {
                    rp.drop(new net.minecraft.world.item.ItemStack(com.jetvalley.magiaclover.registry.ModItems.MAMMON_CHIP.get()), false);
                }
                rp.sendSystemMessage(net.minecraft.network.chat.Component.literal("§5✦ Obtienes la Ficha de Mammón: ofrécela en el altar para evolucionar tu grimorio."));
            }
        }
        CasinoManager.chat(ps, "§6✔ Has vencido a Mammón. §7Abre el cofre y cruza el portal para salir.");
        CasinoBuilder.setGate(dl, cx, 3, false);
        for (ServerPlayer p : dl.players()) {
            unpawn(p);
        }
        in.bossDead = true;
        in.finished = t;
        in.stage = 7;
        d.setDirty();
    }

    /** Comando de desarrollo: 1..8 fuerza ese ataque; 11..100 deja al jefe con ese % de vida (11 = 11 %). */
    public static boolean debug(ServerLevel dl, int inst, int n) {
        for (Entity e : dl.getEntities((Entity) null, new AABB(inst * DungeonBuilder.SLOT, -64, -20, (inst + 1) * DungeonBuilder.SLOT, 320, 400), x -> x instanceof CasinoBossEntity)) {
            CasinoBossEntity b = (CasinoBossEntity) e;
            if (n <= 8) {
                b.debugAttack(n);
            } else {
                b.setHealth(Math.max(2f, b.getMaxHealth() * n / 100f));
            }
            return true;
        }
        return false;
    }

    // ------------------------------------------------------------------ almas empeñadas
    private static void pawn(ServerPlayer p) {
        AttributeInstance a = p.getAttribute(Attributes.MAX_HEALTH);
        if (a != null && a.getModifier(SOUL_ID) == null) {
            a.addTransientModifier(new AttributeModifier(SOUL_ID, "Alma empeñada", -6.0, AttributeModifier.Operation.ADDITION));
            if (p.getHealth() > p.getMaxHealth()) {
                p.setHealth(p.getMaxHealth());
            }
        }
        PAWNED.add(p.getUUID());
        p.connection.send(new ClientboundSetTitlesAnimationPacket(5, 40, 15));
        p.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal("§7Tu alma ahora pertenece a la casa")));
        p.connection.send(new ClientboundSetTitleTextPacket(Component.literal("§4§lALMA EMPEÑADA")));
    }

    private static void unpawn(ServerPlayer p) {
        AttributeInstance a = p.getAttribute(Attributes.MAX_HEALTH);
        if (a != null && a.getModifier(SOUL_ID) != null) {
            a.removeModifier(SOUL_ID);
        }
        PAWNED.remove(p.getUUID());
    }

    /** Quita el alma empeñada a quien ya no esté en un combate activo (salió, murió o la partida terminó). */
    public static void globalTick(MinecraftServer server, long t) {
        if (t % 40 != 0 || PAWNED.isEmpty()) {
            return;
        }
        for (UUID id : new ArrayList<>(PAWNED)) {
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            if (p == null) {
                PAWNED.remove(id);
                continue;
            }
            boolean inFight = false;
            if (p.level().dimension().equals(DungeonManager.DIM_CARMESI) && !DungeonManager.isExpelling(p)) {
                int inst = (int) Math.floor(p.getX() / DungeonBuilder.SLOT);
                Fight f = FIGHTS.get(inst);
                inFight = f != null && f.sub >= 1 && f.sub <= 4;
            }
            if (!inFight) {
                unpawn(p);
            }
        }
    }
}
