package com.jetvalley.magiaclover.world;

import com.jetvalley.magiaclover.MagiaClover;
import com.jetvalley.magiaclover.entity.BookPortalEntity;
import com.jetvalley.magiaclover.entity.ColossusEntity;
import com.jetvalley.magiaclover.entity.DungeonMobEntity;
import com.jetvalley.magiaclover.registry.ModEntities;
import com.jetvalley.magiaclover.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/** Cerebro de las mazmorras: instancias, portales, activación de salas, trampas, descanso, recompensas y ruinas. */
public final class DungeonManager {
    public static final ResourceKey<Level> DIM = ResourceKey.create(Registries.DIMENSION, new ResourceLocation(MagiaClover.MODID, "mazmorra"));
    public static final ResourceKey<Level> DIM_FOREST = ResourceKey.create(Registries.DIMENSION, new ResourceLocation(MagiaClover.MODID, "bosque"));
    public static final ResourceKey<Level> DIM_SPEED = ResourceKey.create(Registries.DIMENSION, new ResourceLocation(MagiaClover.MODID, "velocidad"));
    public static final ResourceKey<Level> DIM_SHIN = ResourceKey.create(Registries.DIMENSION, new ResourceLocation(MagiaClover.MODID, "shinjuku"));
    public static final ResourceKey<Level> DIM_CASINO = ResourceKey.create(Registries.DIMENSION, new ResourceLocation(MagiaClover.MODID, "casino"));
    /** Casino Carmesí (tema 4): el casino del Libro 5, con su propia dimensión. */
    public static final ResourceKey<Level> DIM_CARMESI = ResourceKey.create(Registries.DIMENSION, new ResourceLocation(MagiaClover.MODID, "carmesi"));
    /** Templo Sumergido (tema 5): el templo de la Marea Profunda del Libro 6. */
    public static final ResourceKey<Level> DIM_ABISMO = ResourceKey.create(Registries.DIMENSION, new ResourceLocation(MagiaClover.MODID, "abismo"));
    public static final int REGION = 384;

    /** Tema de una dimensión de mazmorra: 0 bosque, 1 catedral, 2 circuito relámpago. */
    public static int dimTheme(ResourceKey<Level> k) {
        return k == DIM_FOREST ? 0 : k == DIM_SPEED ? 2 : k == DIM_SHIN ? 3 : k == DIM_CARMESI ? 4 : k == DIM_ABISMO ? 5 : 1;
    }

    /** Las escobas solo se permiten en mazmorras especiales (temas 2 en adelante); las de Plantas y Cuervos no. */
    public static boolean broomsAllowed(ServerPlayer sp) {
        if (!isDungeonDim(sp.level().dimension())) {
            return true;
        }
        DungeonData.Instance in = DungeonData.get(sp.getServer()).byId(Math.floorDiv(sp.getBlockX(), DungeonBuilder.SLOT));
        return in != null && in.theme == 2;
    }

    public static boolean isDungeonDim(ResourceKey<Level> k) {
        return k == DIM || k == DIM_FOREST || k == DIM_SPEED || k == DIM_SHIN || k == DIM_CASINO || k == DIM_CARMESI || k == DIM_ABISMO;
    }

    public static ServerLevel dimFor(MinecraftServer server, int theme) {
        return server.getLevel(theme == 0 ? DIM_FOREST : theme == 2 ? DIM_SPEED : theme == 3 ? DIM_SHIN : theme == 4 ? DIM_CARMESI : theme >= 5 ? DIM_ABISMO : DIM);
    }
    private static final Map<Integer, DungeonBuilder.Job> JOBS = new HashMap<>();
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();

    public record Candidate(BlockPos pos, int theme, long key) {
    }

    private DungeonManager() {
    }

    // ============================================================ instancias
    public static ServerLevel dimension(MinecraftServer server) {
        return server.getLevel(DIM);
    }

    public static DungeonData.Instance create(MinecraftServer server, int theme, BlockPos returnPos) {
        DungeonData d = DungeonData.get(server);
        DungeonData.Instance in = new DungeonData.Instance();
        in.id = d.nextSlot++;
        in.theme = theme;
        in.origin = new BlockPos(in.id * DungeonBuilder.SLOT, DungeonBuilder.FY, 8);
        in.returnPos = returnPos;
        in.created = server.overworld().getGameTime();
        d.instances.add(in);
        d.setDirty();
        startJob(server, in);
        return in;
    }

    private static void startJob(MinecraftServer server, DungeonData.Instance in) {
        ServerLevel dl = dimFor(server, in.theme);
        if (dl == null) {
            return;
        }
        in.rooms.clear();
        in.traps.clear();
        in.bossGate.clear();
        JOBS.put(in.id, DungeonBuilder.create(dl, in));
    }

    public static void enter(ServerPlayer sp, DungeonData.Instance in) {
        MinecraftServer server = sp.getServer();
        ServerLevel dl = dimFor(server, in.theme);
        if (dl == null) {
            sp.displayClientMessage(Component.literal("La dimensión de mazmorras no está disponible."), false);
            return;
        }
        if (!in.built) {
            in.waiting.add(sp.getUUID());
            sp.displayClientMessage(Component.literal("§5El portal se estremece... la mazmorra está tomando forma."), true);
            return;
        }
        sp.getPersistentData().remove("magia_dm_bypass");
        BlockPos s = in.spawn;
        sp.teleportTo(dl, s.getX() + 0.5, s.getY(), s.getZ() + 0.5, 0, 0);
        sp.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 4));
        sp.displayClientMessage(Component.literal(in.theme == 0 ? "§a✦ Jardín Corrupto §7— el bosque recuerda..." : in.theme == 2 ? "§b⚡ Circuito Relámpago §7— no parpadees..." : in.theme == 3 ? "§d✦ Shinjuku §7— la ciudad contiene el aliento..." : in.theme == 4 ? "§c✦ Casino Carmesí §7— la casa nunca cierra..." : in.theme == 6 ? "§b≈ Santuario del Dragón §7— la Marea Primera te observa..." : in.theme == 5 ? "§9≈ Templo Sumergido §7— la marea recuerda..." : "§5✦ Catedral de la Noche Larga §7— mil ojos te observan..."), true);
    }

    public static void leave(ServerPlayer sp, int id) {
        MinecraftServer server = sp.getServer();
        DungeonData d = DungeonData.get(server);
        DungeonData.Instance in = d.byId(id);
        BlockPos r = in != null ? in.returnPos : server.overworld().getSharedSpawnPos();
        sp.teleportTo(server.overworld(), r.getX() + 0.5, r.getY(), r.getZ() + 0.5, 0, 0);
        sp.displayClientMessage(Component.literal("§7Regresas al mundo exterior."), true);
    }

    public static void usePortal(ServerPlayer sp, BlockPos pos, int theme) {
        MinecraftServer server = sp.getServer();
        if (isDungeonDim(sp.level().dimension())) {
            leave(sp, Math.floorDiv(sp.getBlockX(), DungeonBuilder.SLOT));
            return;
        }
        DungeonData d = DungeonData.get(server);
        DungeonData.Ruin ruin = null;
        double best = 15 * 15;
        for (DungeonData.Ruin r : d.ruins) {
            double dd = r.pos.distSqr(pos);
            if (dd < best) {
                best = dd;
                ruin = r;
            }
        }
        if (ruin == null) {
            ruin = new DungeonData.Ruin();
            ruin.pos = pos;
            ruin.theme = theme;
            d.ruins.add(ruin);
        }
        DungeonData.Instance in = ruin.instance >= 0 ? d.byId(ruin.instance) : null;
        if (in == null || in.bossDead) {
            in = create(server, ruin.theme, ruin.pos.offset(0, 1, 5));
            ruin.instance = in.id;
        }
        d.setDirty();
        enter(sp, in);
    }


    // ============================================================ "No eres digno": en vez de morir te expulsan
    private static final int EXPEL_TICKS = 90;
    private static final List<Object[]> CLOSE_ANIMS = new ArrayList<>();

    public static boolean isExpelling(ServerPlayer sp) {
        return sp.getPersistentData().getInt("magia_expel") > 0;
    }

    private static String eggTitle(int roll) {
        if (roll < 5) {
            return "NO ERES DIGNO DE QUE SEA TU CF";
        }
        if (roll < 10) {
            return "NO ERES DIGNO DE MIS PASES";
        }
        return "NO ERES DIGNO";
    }

    public static void beginExpel(ServerPlayer sp) {
        boolean forest = sp.level().dimension() == DIM_FOREST;
        boolean speed = sp.level().dimension() == DIM_SPEED;
        boolean shin = sp.level().dimension() == DIM_SHIN;
        boolean casino = sp.level().dimension() == DIM_CARMESI;
        sp.getPersistentData().putInt("magia_expel", EXPEL_TICKS);
        sp.setHealth(Math.max(4.0f, sp.getMaxHealth() * 0.3f));
        sp.removeAllEffects();
        sp.setSecondsOnFire(0);
        sp.fallDistance = 0;
        sp.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, EXPEL_TICKS + 10, 5, false, false));
        sp.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, EXPEL_TICKS, 6, false, false));
        sp.addEffect(new MobEffectInstance(MobEffects.DARKNESS, EXPEL_TICKS, 0, false, false));
        sp.setDeltaMovement(0, 0, 0);
        sp.hurtMarked = true;
        sp.connection.send(new net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket(8, 55, 25));
        sp.connection.send(new net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket(Component.literal(forest ? "§2El bosque te devuelve a la tierra..." : casino ? "§cLa casa se queda con todo lo que traías..." : shin ? "§dLa ciudad te escupe de vuelta a la calle..." : speed ? "§bEl circuito te expulsa, demasiado lento..." : "§5La noche te escupe de su catedral...")));
        sp.connection.send(new net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket(Component.literal((forest ? "§a§l" : speed ? "§b§l" : shin ? "§d§l" : casino ? "§c§l" : "§4§l") + eggTitle(sp.level().random.nextInt(100)))));
        sp.level().playSound(null, sp.blockPosition(), SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), SoundSource.PLAYERS, 1.6f, 0.5f);
        sp.level().playSound(null, sp.blockPosition(), forest ? SoundEvents.WITHER_AMBIENT : speed ? SoundEvents.LIGHTNING_BOLT_THUNDER : SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 1.2f, 0.5f);
    }

    public static void tickExpel(ServerPlayer sp) {
        int left = sp.getPersistentData().getInt("magia_expel");
        if (left <= 0) {
            return;
        }
        boolean forest = sp.level().dimension() == DIM_FOREST;
        boolean speed = sp.level().dimension() == DIM_SPEED;
        sp.getPersistentData().putInt("magia_expel", left - 1);
        if (sp.getHealth() < 4.0f) {
            sp.setHealth(4.0f);
        }
        if (!(sp.level() instanceof ServerLevel lv)) {
            return;
        }
        if (!isDungeonDim(lv.dimension())) {
            sp.getPersistentData().putInt("magia_expel", 0);
            return;
        }
        double prog = 1.0 - left / (double) EXPEL_TICKS;
        for (int i = 0; i < 3; i++) {
            double a = (EXPEL_TICKS - left) * 0.35 + i * Math.PI * 2 / 3;
            double rad = 2.4 - prog * 1.8;
            double x = sp.getX() + Math.cos(a) * rad, z = sp.getZ() + Math.sin(a) * rad, y = sp.getY() + prog * 2.4 + i * 0.3;
            if (speed) {
                lv.sendParticles(i == 0 ? ParticleTypes.ELECTRIC_SPARK : i == 1 ? ParticleTypes.END_ROD : ParticleTypes.GLOW, x, y, z, 2, 0.05, 0.05, 0.05, 0.02);
            } else if (forest) {
                lv.sendParticles(i == 0 ? ParticleTypes.CHERRY_LEAVES : i == 1 ? ParticleTypes.FALLING_SPORE_BLOSSOM : ParticleTypes.COMPOSTER, x, y, z, 2, 0.05, 0.05, 0.05, 0.02);
            } else {
                lv.sendParticles(i == 0 ? ParticleTypes.SOUL : i == 1 ? ParticleTypes.WHITE_ASH : ParticleTypes.SQUID_INK, x, y, z, 2, 0.05, 0.05, 0.05, 0.02);
            }
        }
        if (left == 50) {
            lv.playSound(null, sp.blockPosition(), forest ? SoundEvents.AZALEA_LEAVES_BREAK : speed ? SoundEvents.LIGHTNING_BOLT_IMPACT : SoundEvents.RAVAGER_ROAR, SoundSource.PLAYERS, 1.5f, 0.6f);
        }
        if (left == 1) {
            finishExpel(sp, forest);
        }
    }

    private static void finishExpel(ServerPlayer sp, boolean forest) {
        MinecraftServer server = sp.getServer();
        int id = Math.floorDiv(sp.getBlockX(), DungeonBuilder.SLOT);
        DungeonData.Instance in = DungeonData.get(server).byId(id);
        BlockPos r = in != null ? in.returnPos : server.overworld().getSharedSpawnPos();
        ServerLevel ow = server.overworld();
        sp.removeAllEffects();
        sp.teleportTo(ow, r.getX() + 0.5, r.getY(), r.getZ() + 0.5, 180, 0);
        sp.setHealth(Math.max(6.0f, sp.getMaxHealth() * 0.5f));
        sp.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 100, 4));
        sp.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 20 * 60, 0));
        sp.getPersistentData().putLong("magia_portal_ban", ow.getGameTime() + 20 * 45);
        sp.displayClientMessage(Component.literal(forest ? "§7El portal se marchita ante ti. §8Podrás volver a intentarlo en 45 segundos." : "§7Las puertas de la catedral se cierran tras de ti. §8Podrás volver a intentarlo en 45 segundos."), false);
        // el portal de la ruina se marchita / se sella
        List<BlockPos> ps = new ArrayList<>();
        for (BlockPos q : BlockPos.betweenClosed(r.offset(-12, -4, -12), r.offset(12, 10, 12))) {
            if (ow.getBlockState(q).is(com.jetvalley.magiaclover.registry.ModBlocks.DUNGEON_PORTAL.get())) {
                ps.add(q.immutable());
            }
        }
        if (!ps.isEmpty()) {
            CLOSE_ANIMS.add(new Object[]{ps, forest, 70});
        }
    }

    private static void tickCloseAnims(MinecraftServer server) {
        ServerLevel ow = server.overworld();
        Iterator<Object[]> it = CLOSE_ANIMS.iterator();
        while (it.hasNext()) {
            Object[] a = it.next();
            @SuppressWarnings("unchecked") List<BlockPos> ps = (List<BlockPos>) a[0];
            boolean forest = (Boolean) a[1];
            int left = (Integer) a[2];
            a[2] = left - 1;
            double prog = 1.0 - left / 70.0;
            int top = Integer.MIN_VALUE, bot = Integer.MAX_VALUE;
            for (BlockPos q : ps) {
                top = Math.max(top, q.getY());
                bot = Math.min(bot, q.getY());
            }
            for (BlockPos q : ps) {
                if (left % 2 == 0 && ow.random.nextDouble() < 0.5) {
                    double h = (q.getY() - bot) / (double) Math.max(1, top - bot);
                    double wither = h > 1 - prog ? 3 : 1; // se marchita de arriba hacia abajo
                    if (forest) {
                        ow.sendParticles(ParticleTypes.FALLING_SPORE_BLOSSOM, q.getX() + 0.5, q.getY() + 0.5, q.getZ() + 0.5, (int) wither, 0.4, 0.4, 0.4, 0.0);
                        ow.sendParticles(ParticleTypes.COMPOSTER, q.getX() + 0.5, q.getY() + 0.5, q.getZ() + 0.5, 1, 0.4, 0.4, 0.4, 0.0);
                        ow.sendParticles(ParticleTypes.ASH, q.getX() + 0.5, q.getY() + 0.5, q.getZ() + 0.5, (int) wither, 0.4, 0.4, 0.4, 0.0);
                    } else {
                        ow.sendParticles(ParticleTypes.SOUL, q.getX() + 0.5, q.getY() + 0.5, q.getZ() + 0.5, (int) wither, 0.4, 0.5, 0.4, 0.01);
                        ow.sendParticles(ParticleTypes.SMOKE, q.getX() + 0.5, q.getY() + 0.5, q.getZ() + 0.5, 1, 0.4, 0.4, 0.4, 0.0);
                    }
                }
            }
            BlockPos c = ps.get(ps.size() / 2);
            if (left == 69) {
                ow.playSound(null, c, SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), SoundSource.BLOCKS, 2.0f, 0.5f);
            }
            if (left == 8) {
                ow.playSound(null, c, forest ? SoundEvents.WOODEN_DOOR_CLOSE : SoundEvents.IRON_DOOR_CLOSE, SoundSource.BLOCKS, 3.0f, 0.4f);
                ow.sendParticles(ParticleTypes.POOF, c.getX() + 0.5, c.getY() + 1, c.getZ() + 0.5, 30, 1.0, 1.5, 1.0, 0.05);
            }
            if (left <= 1) {
                it.remove();
            }
        }
    }

    public static boolean portalBanned(ServerPlayer sp) {
        long ban = sp.getPersistentData().getLong("magia_portal_ban");
        if (sp.level().getGameTime() < ban) {
            sp.displayClientMessage(Component.literal("§8El portal te rechaza... aún no eres digno §7(" + ((ban - sp.level().getGameTime()) / 20 + 1) + "s)"), true);
            return true;
        }
        return false;
    }

    // ============================================================ tick
    public static void tick(MinecraftServer server) {
        DungeonData d = DungeonData.get(server);
        long t = server.overworld().getGameTime();
        tickCloseAnims(server);
        ExitPortals.tick(server);
        tickDim(server, dimFor(server, 0), 0, d, t);
        tickDim(server, dimFor(server, 1), 1, d, t);
        tickDim(server, dimFor(server, 2), 2, d, t);
        tickDim(server, dimFor(server, 3), 3, d, t);
        tickDim(server, dimFor(server, 4), 4, d, t);
        tickDim(server, dimFor(server, 5), 5, d, t);
        ShinjukuManager.globalTick(server, t);
        CasinoManager.globalTick(server, t);
        if (t % 100 == 50) {
            scanRuins(server, d);
        }
    }

    /** El Santuario del Dragón (tema 6) vive en la misma dimensión que el Templo Sumergido (tema 5). */
    static int tier(int theme) {
        return theme == 6 ? 5 : theme;
    }

    private static void tickDim(MinecraftServer server, ServerLevel dl, int theme, DungeonData d, long t) {
        if (dl != null) {
            // reanuda construcciones interrumpidas
            if (t % 100 == 5) {
                for (DungeonData.Instance in : d.instances) {
                    if (tier(in.theme) == theme && !in.built && !JOBS.containsKey(in.id)) {
                        startJob(server, in);
                    }
                }
            }
            Iterator<Map.Entry<Integer, DungeonBuilder.Job>> it = JOBS.entrySet().iterator();
            while (it.hasNext()) {
                var e = it.next();
                DungeonData.Instance own = d.byId(e.getKey());
                if (own == null || tier(own.theme) != theme) {
                    continue;
                }
                if (DungeonBuilder.step(e.getValue(), 14_000_000L)) {
                    DungeonData.Instance in = d.byId(e.getKey());
                    it.remove();
                    if (in != null) {
                        in.built = true;
                        d.setDirty();
                        for (java.util.UUID u : new ArrayList<>(in.waiting)) {
                            ServerPlayer sp = server.getPlayerList().getPlayer(u);
                            if (sp != null) {
                                enter(sp, in);
                            }
                        }
                        in.waiting.clear();
                    }
                } else if (t % 40 == 0) {
                    DungeonData.Instance in = d.byId(e.getKey());
                    if (in != null) {
                        for (java.util.UUID u : in.waiting) {
                            ServerPlayer sp = server.getPlayerList().getPlayer(u);
                            if (sp != null) {
                                sp.displayClientMessage(Component.literal("§5Tejiendo la mazmorra... " + Math.max(0, 100 - DungeonBuilder.remaining(e.getValue()) / 8) + "%"), true);
                            }
                        }
                    }
                }
            }
            if (!dl.players().isEmpty()) {
                Map<Integer, List<ServerPlayer>> by = new HashMap<>();
                for (ServerPlayer p : dl.players()) {
                    if (!p.isSpectator() || true) {
                        by.computeIfAbsent(Math.floorDiv(p.getBlockX(), DungeonBuilder.SLOT), k -> new ArrayList<>()).add(p);
                    }
                }
                for (var e : by.entrySet()) {
                    DungeonData.Instance in = d.byId(e.getKey());
                    if (in != null && in.built && tier(in.theme) == theme) {
                        tickInstance(dl, d, in, e.getValue(), t);
                    }
                }
            }
        }
    }

    private static void tickInstance(ServerLevel dl, DungeonData d, DungeonData.Instance in, List<ServerPlayer> ps, long t) {
        if (in.theme == 3) {
            ShinjukuManager.tick(dl, d, in, ps, t);
            return;
        }
        if (in.theme == 4) {
            CasinoManager.tick(dl, d, in, ps, t);
            return;
        }
        tickMovers(dl, in, ps);
        for (DungeonData.Trap tr : in.traps) {
            boolean near = false;
            double tcx = tr.type == DungeonData.TR_SWEEP ? tr.x + tr.a / 2.0 : tr.x, tcz = tr.type == DungeonData.TR_SWEEP ? tr.z + tr.b / 2.0 : tr.z;
            double trr = tr.type == DungeonData.TR_SWEEP ? 34 + tr.b / 2.0 : 34;
            for (ServerPlayer p : ps) {
                if (Math.abs(p.getX() - tcx) < trr && Math.abs(p.getZ() - tcz) < trr) {
                    near = true;
                    break;
                }
            }
            if (near) {
                tickTrap(dl, tr, ps, t);
            }
        }
        if (t % 5 == 0) {
            tickRooms(dl, d, in, ps);
        }
        if (t % 10 == 0) {
            RandomSource rn = dl.random;
            for (ServerPlayer p : ps) {
                for (int i = 0; i < 2; i++) {
                    double x = p.getX() + (rn.nextDouble() - 0.5) * 36, y = p.getY() + rn.nextDouble() * 12 - 2, z = p.getZ() + (rn.nextDouble() - 0.5) * 36;
                    if (in.theme == 0) {
                        dl.sendParticles(rn.nextInt(3) == 0 ? ParticleTypes.FALLING_SPORE_BLOSSOM : ParticleTypes.END_ROD, x, y, z, 1, 0.2, 0.2, 0.2, 0.01);
                    } else if (in.theme == 2) {
                        dl.sendParticles(rn.nextInt(4) == 0 ? ParticleTypes.END_ROD : ParticleTypes.ELECTRIC_SPARK, x, y, z, 1, 0.3, 0.3, 0.3, 0.05);
                    } else if (in.theme >= 5) {
                        dl.sendParticles(rn.nextInt(3) == 0 ? ParticleTypes.GLOW : ParticleTypes.BUBBLE, x, y, z, 1, 0.3, 0.3, 0.3, 0.02);
                    } else {
                        dl.sendParticles(rn.nextInt(3) == 0 ? ParticleTypes.SOUL : ParticleTypes.WHITE_ASH, x, y, z, 2, 0.5, 0.4, 0.5, 0.01);
                    }
                }
            }
        }
        if (t % 20 == 0) {
            for (BlockPos rp : new BlockPos[]{in.rest, in.rest2}) {
                if (rp.equals(BlockPos.ZERO)) {
                    continue;
                }
                for (ServerPlayer p : ps) {
                    if (p.distanceToSqr(rp.getX() + 0.5, rp.getY(), rp.getZ() + 0.5) < 5.2 * 5.2) {
                        p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 2));
                        p.getFoodData().eat(2, 0.5f);
                        dl.sendParticles(ParticleTypes.HEART, p.getX(), p.getY() + 1.8, p.getZ(), 3, 0.4, 0.3, 0.4, 0.02);
                    }
                }
                dl.sendParticles(in.theme == 0 ? ParticleTypes.HAPPY_VILLAGER : in.theme == 2 ? ParticleTypes.ELECTRIC_SPARK : in.theme == 5 ? ParticleTypes.BUBBLE_POP : ParticleTypes.SOUL_FIRE_FLAME, rp.getX() + 0.5, rp.getY() + 0.3, rp.getZ() + 0.5, 12, 3, 0.1, 3, 0.01);
            }
        }
    }

    // ============================================================ trampas
    private static boolean playerIn(List<ServerPlayer> ps, AABB box) {
        for (ServerPlayer p : ps) {
            if (p.isAlive() && !p.isSpectator() && p.getBoundingBox().intersects(box)) {
                return true;
            }
        }
        return false;
    }

    private static void hurtIn(ServerLevel dl, AABB box, float dmg, int fire, MobEffectInstance eff, double knockY) {
        for (ServerPlayer p : dl.getEntitiesOfClass(ServerPlayer.class, box)) {
            if (p.isCreative() || p.isSpectator()) {
                continue;
            }
            p.hurt(dl.damageSources().magic(), dmg);
            if (fire > 0) {
                p.setSecondsOnFire(fire);
            }
            if (eff != null) {
                p.addEffect(new MobEffectInstance(eff));
            }
            if (knockY > 0) {
                p.setDeltaMovement(p.getDeltaMovement().add(0, knockY, 0));
                p.hurtMarked = true;
            }
        }
    }

    private static void tickTrap(ServerLevel dl, DungeonData.Trap tr, List<ServerPlayer> ps, long t) {
        switch (tr.type) {
            case DungeonData.TR_DART -> {
                long ct = (t + tr.phase) % 60;
                double cx = tr.x + 0.5, cy = tr.y + 0.5, cz = tr.z + 0.5;
                if (ct == 40 && anyNear(ps, cx, cy, cz, 16)) {
                    dl.playSound(null, cx, cy, cz, SoundEvents.DISPENSER_FAIL, SoundSource.BLOCKS, 1.0f, 1.2f);
                    dl.sendParticles(ParticleTypes.SMOKE, cx + tr.dx * 0.7, cy, cz + tr.dz * 0.7, 4, 0.1, 0.1, 0.1, 0.01);
                }
                if (ct == 50 && anyNear(ps, cx, cy, cz, 18)) {
                    Arrow a = new Arrow(dl, cx + tr.dx * 0.9, cy - 0.1, cz + tr.dz * 0.9);
                    a.shoot(tr.dx, 0.02, tr.dz, 1.9f, 0.4f);
                    a.setBaseDamage(2.5);
                    a.pickup = AbstractArrow.Pickup.DISALLOWED;
                    a.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 0));
                    a.setNoGravity(false);
                    dl.addFreshEntity(a);
                    dl.playSound(null, cx, cy, cz, SoundEvents.DISPENSER_LAUNCH, SoundSource.BLOCKS, 1.0f, 1.0f);
                }
            }
            case DungeonData.TR_SPIKES -> {
                long ct = (t + tr.phase) % 100;
                AABB pad = new AABB(tr.x, tr.y, tr.z, tr.x + tr.a, tr.y + 2.5, tr.z + tr.b);
                if (ct == 60 && playerIn(ps, pad.inflate(10, 3, 10))) {
                    dl.playSound(null, tr.x + tr.a / 2.0, tr.y, tr.z + tr.b / 2.0, SoundEvents.STONE_PRESSURE_PLATE_CLICK_ON, SoundSource.BLOCKS, 1.4f, 0.6f);
                }
                if (ct >= 60 && ct < 80 && ct % 4 == 0) {
                    for (int i = 0; i < tr.a * tr.b; i++) {
                        dl.sendParticles(ParticleTypes.CRIT, tr.x + dl.random.nextDouble() * tr.a, tr.y + 0.1, tr.z + dl.random.nextDouble() * tr.b, 1, 0, 0.05, 0, 0.02);
                    }
                }
                if (ct == 80) {
                    BlockState spike = Blocks.POINTED_DRIPSTONE.defaultBlockState();
                    for (int dx = 0; dx < tr.a; dx++) {
                        for (int dz = 0; dz < tr.b; dz++) {
                            BlockPos bp = new BlockPos(tr.x + dx, tr.y, tr.z + dz);
                            if (dl.getBlockState(bp).isAir()) {
                                dl.setBlock(bp, spike, 2);
                            }
                        }
                    }
                    dl.playSound(null, tr.x + tr.a / 2.0, tr.y, tr.z + tr.b / 2.0, SoundEvents.POINTED_DRIPSTONE_LAND, SoundSource.BLOCKS, 2.0f, 0.6f);
                    hurtIn(dl, pad, 6, 0, null, 0.5);
                }
                if (ct == 88) {
                    hurtIn(dl, pad, 4, 0, null, 0.3);
                }
                if (ct == 95 || ct == 2) {
                    for (int dx = 0; dx < tr.a; dx++) {
                        for (int dz = 0; dz < tr.b; dz++) {
                            BlockPos bp = new BlockPos(tr.x + dx, tr.y, tr.z + dz);
                            if (dl.getBlockState(bp).is(Blocks.POINTED_DRIPSTONE)) {
                                dl.setBlock(bp, AIR, 2);
                            }
                        }
                    }
                }
            }
            case DungeonData.TR_FLAME -> {
                long ct = (t + tr.phase) % 140;
                double cx = tr.x + 0.5, cy = tr.y + 0.5, cz = tr.z + 0.5;
                if (ct >= 80 && ct < 100 && ct % 3 == 0) {
                    dl.sendParticles(ParticleTypes.SMOKE, cx + tr.dx * 0.8, cy, cz + tr.dz * 0.8, 3, 0.1, 0.1, 0.1, 0.02);
                    if (ct == 81) {
                        dl.playSound(null, cx, cy, cz, SoundEvents.LAVA_POP, SoundSource.BLOCKS, 1.6f, 0.6f);
                    }
                }
                if (ct >= 100 && ct < 126) {
                    if (ct == 100) {
                        dl.playSound(null, cx, cy, cz, SoundEvents.BLAZE_SHOOT, SoundSource.BLOCKS, 2.0f, 0.5f);
                    }
                    for (double s = 0.8; s < 7.5; s += 0.9) {
                        dl.sendParticles(ParticleTypes.FLAME, cx + tr.dx * s, cy, cz + tr.dz * s, 2, 0.15, 0.2, 0.15, 0.01);
                        if (s > 2 && ct % 3 == 0) {
                            dl.sendParticles(ParticleTypes.LAVA, cx + tr.dx * s, cy, cz + tr.dz * s, 1, 0.2, 0.2, 0.2, 0);
                        }
                    }
                    if (ct % 5 == 0) {
                        AABB line = new AABB(cx, cy - 1.2, cz, cx + tr.dx * 7.5, cy + 1.8, cz + tr.dz * 7.5).inflate(tr.dz != 0 ? 0.9 : 0.4, 0, tr.dx != 0 ? 0.9 : 0.4);
                        hurtIn(dl, line, 4, 4, null, 0);
                    }
                }
            }
            case DungeonData.TR_CRUSH -> {
                long ct = (t + tr.phase) % 110;
                AABB pad = new AABB(tr.x, tr.y, tr.z, tr.x + tr.a, tr.y + 5, tr.z + tr.b);
                if (ct == 50 && playerIn(ps, pad.inflate(10, 3, 10))) {
                    dl.playSound(null, tr.x + tr.a / 2.0, tr.y + 4, tr.z + tr.b / 2.0, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 1.5f, 0.5f);
                }
                if (ct >= 50 && ct < 75 && ct % 3 == 0) {
                    DustParticleOptions red = new DustParticleOptions(new Vector3f(1.0f, 0.1f, 0.1f), 1.4f);
                    for (int i = 0; i < 8; i++) {
                        dl.sendParticles(red, tr.x + dl.random.nextDouble() * tr.a, tr.y + 0.15, tr.z + dl.random.nextDouble() * tr.b, 1, 0, 0, 0, 0);
                    }
                    double fall = (ct - 50) / 25.0;
                    dl.sendParticles(ParticleTypes.CRIT, tr.x + tr.a / 2.0, tr.y + 5.5 - fall * 4, tr.z + tr.b / 2.0, 6, tr.a / 3.0, 0.1, tr.b / 3.0, 0.02);
                }
                if (ct == 75) {
                    dl.playSound(null, tr.x + tr.a / 2.0, tr.y, tr.z + tr.b / 2.0, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 2.5f, 0.5f);
                    dl.playSound(null, tr.x + tr.a / 2.0, tr.y, tr.z + tr.b / 2.0, SoundEvents.IRON_GOLEM_ATTACK, SoundSource.BLOCKS, 2.0f, 0.5f);
                    dl.sendParticles(ParticleTypes.EXPLOSION, tr.x + tr.a / 2.0, tr.y + 0.5, tr.z + tr.b / 2.0, 3, tr.a / 3.0, 0.2, tr.b / 3.0, 0);
                    dl.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, Blocks.DEEPSLATE_TILES.defaultBlockState()), tr.x + tr.a / 2.0, tr.y + 0.5, tr.z + tr.b / 2.0, 40, tr.a / 3.0, 0.3, tr.b / 3.0, 0.2);
                    hurtIn(dl, pad, 14, 0, new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 1), 0.2);
                }
            }
            case DungeonData.TR_CRUMBLE -> {
                BlockPos bp = new BlockPos(tr.x, tr.y, tr.z);
                BlockState cur = dl.getBlockState(bp);
                if (tr.timer == 0) {
                    if (cur.isAir()) {
                        BlockState orig = BuiltInRegistries.BLOCK.get(new ResourceLocation(tr.block)).defaultBlockState();
                        dl.setBlock(bp, orig, 2);
                    } else if (playerIn(ps, new AABB(tr.x + 0.1, tr.y + 1.0, tr.z + 0.1, tr.x + 0.9, tr.y + 1.3, tr.z + 0.9))) {
                        tr.timer = 1;
                        dl.playSound(null, bp, SoundEvents.STONE_BREAK, SoundSource.BLOCKS, 1.0f, 0.5f);
                    }
                } else {
                    tr.timer++;
                    if (tr.timer == 10) {
                        dl.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, cur), tr.x + 0.5, tr.y + 1, tr.z + 0.5, 8, 0.3, 0.1, 0.3, 0.02);
                        dl.playSound(null, bp, SoundEvents.GRAVEL_BREAK, SoundSource.BLOCKS, 1.0f, 0.6f);
                    }
                    if (tr.timer == 24) {
                        dl.levelEvent(2001, bp, net.minecraft.world.level.block.Block.getId(cur));
                        dl.setBlock(bp, AIR, 2);
                    }
                    if (tr.timer >= 170) {
                        tr.timer = 0;
                    }
                }
            }
            case DungeonData.TR_BOOST -> {
                // placa de impulso: lanza hacia delante con velocidad
                AABB pad = new AABB(tr.x, tr.y - 0.2, tr.z, tr.x + tr.a, tr.y + 1.2, tr.z + tr.b);
                if (t % 4 == 0) {
                    dl.sendParticles(ParticleTypes.ELECTRIC_SPARK, tr.x + dl.random.nextDouble() * tr.a, tr.y + 0.15, tr.z + dl.random.nextDouble() * tr.b, 3, 0.1, 0.1, 0.1, 0.05);
                    dl.sendParticles(ParticleTypes.END_ROD, tr.x + tr.a / 2.0 + tr.dx * (t % 12) * 0.2, tr.y + 0.3, tr.z + tr.b / 2.0 + tr.dz * (t % 12) * 0.2, 1, 0.3, 0, 0.3, 0.0);
                }
                for (ServerPlayer p : ps) {
                    if (!p.isAlive() || p.isSpectator() || !p.getBoundingBox().intersects(pad)) {
                        continue;
                    }
                    long last = p.getPersistentData().getLong("magia_boost");
                    if (t - last < 8) {
                        continue;
                    }
                    p.getPersistentData().putLong("magia_boost", t);
                    p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 70, 3, false, false, true));
                    double hs = tr.phase >= 1000 ? (tr.phase / 1000) / 100.0 : 1.5;
                    double up = tr.phase >= 1000 ? (tr.phase % 1000) / 100.0 : tr.phase > 0 ? tr.phase / 100.0 : 0.52;
                    p.setDeltaMovement(tr.dx * hs, up, tr.dz * hs);
                    p.getPersistentData().putInt("magia_fly", 1);
                    p.getPersistentData().putDouble("magia_fvy", up);
                    p.getPersistentData().putDouble("magia_fhs", hs);
                    p.getPersistentData().putInt("magia_fdx", tr.dx);
                    p.getPersistentData().putInt("magia_fdz", tr.dz);
                    p.hurtMarked = true;
                    p.fallDistance = 0;
                    dl.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.BLOCKS, 0.7f, 2.0f);
                    dl.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.BLOCKS, 1.0f, 1.4f);
                    dl.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.getX(), p.getY() + 0.2, p.getZ(), 30, 0.4, 0.2, 0.4, 0.4);
                    dl.sendParticles(ParticleTypes.FLASH, p.getX(), p.getY() + 0.5, p.getZ(), 1, 0, 0, 0, 0);
                }
            }
            case DungeonData.TR_AMBUSH -> {
                if (tr.b != 0 || t % 3 != 0) {
                    break;
                }
                for (ServerPlayer p : ps) {
                    if (!p.isAlive() || p.isSpectator()) {
                        continue;
                    }
                    double ddx = p.getX() - (tr.x + 0.5), ddz = p.getZ() - (tr.z + 0.5);
                    if (ddx * ddx + ddz * ddz < 12.0 && Math.abs(p.getY() - tr.y) < 5) {
                        tr.b = 1;
                        DungeonData.get(dl.getServer()).setDirty();
                        int n = Math.max(1, ps.size());
                        int melee = tr.a == 0 ? 3 : tr.a == 1 ? 2 : 4;
                        int ranged = tr.a == 0 ? 0 : tr.a == 1 ? 2 : 3;
                        for (int i = 0; i < melee; i++) {
                            ambushMob(dl, ModEntities.CHISPA.get(), tr, n);
                        }
                        for (int i = 0; i < ranged; i++) {
                            ambushMob(dl, ModEntities.CORREDOR.get(), tr, n);
                        }
                        dl.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.HOSTILE, 1.4f, 1.8f);
                        p.displayClientMessage(Component.literal("§c⚡ ¡Emboscada! Corre o pelea."), true);
                        break;
                    }
                }
            }
            case DungeonData.TR_LEVER -> {
                if (tr.phase != 0) {
                    break;
                }
                BlockPos lp = new BlockPos(tr.x, tr.y, tr.z);
                net.minecraft.world.level.block.state.BlockState ls = dl.getBlockState(lp);
                if (ls.is(Blocks.LEVER) && ls.getValue(net.minecraft.world.level.block.LeverBlock.POWERED)) {
                    tr.phase = 1;
                    DungeonData.get(dl.getServer()).setDirty();
                    for (int gx = tr.a; gx < tr.a + tr.dx; gx++) {
                        for (int gy = tr.dz; gy <= tr.dz + 22; gy++) {
                            BlockPos gp = new BlockPos(gx, gy, tr.b);
                            if (dl.getBlockState(gp).is(Blocks.IRON_BARS)) {
                                dl.setBlock(gp, AIR, 2);
                            }
                        }
                    }
                    double gcx = tr.a + tr.dx / 2.0, gcy = tr.dz + 14;
                    dl.playSound(null, gcx, gcy, tr.b, SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, 2.0f, 0.6f);
                    dl.playSound(null, gcx, gcy, tr.b, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.BLOCKS, 1.5f, 1.4f);
                    dl.sendParticles(ParticleTypes.ELECTRIC_SPARK, gcx, gcy, tr.b + 0.5, 160, tr.dx / 2.0, 8, 0.4, 0.5);
                    for (ServerPlayer p : ps) {
                        p.displayClientMessage(Component.literal("§b⚡ La compuerta se abre."), true);
                    }
                } else if (t % 100 == 0) {
                    for (ServerPlayer p : ps) {
                        if (Math.abs(p.getZ() - tr.b) < 25 && Math.abs(p.getX() - tr.x) < 20) {
                            p.displayClientMessage(Component.literal("§7La compuerta está sellada. Activa la palanca."), true);
                        }
                    }
                }
            }
            case DungeonData.TR_CHECK -> {
                if (t % 5 != 0) {
                    break;
                }
                String key = "magia_cp_" + tr.phase;
                for (ServerPlayer p : ps) {
                    double ddx = p.getX() - (tr.x + 0.5), ddz = p.getZ() - (tr.z + 0.5);
                    if (ddx * ddx + ddz * ddz < 30 && Math.abs(p.getY() - tr.y) < 3 && p.getPersistentData().getInt(key) < tr.a) {
                        p.getPersistentData().putInt(key, tr.a);
                        p.displayClientMessage(Component.literal("§b✔ Punto de guardado"), true);
                        dl.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 1.0f, 1.6f);
                    }
                }
            }
            case DungeonData.TR_SWEEP -> {
                // pulso eléctrico que barre el pasillo a ras de suelo: salta o corre más rápido que él
                int period = 110;
                long ct = (t + tr.phase) % period;
                double speed = 1.7;
                double dur = tr.b / speed;
                if (ct < 30) {
                    if (ct % 3 == 0) {
                        for (int i = 0; i < tr.a; i += 2) {
                            dl.sendParticles(new DustParticleOptions(new Vector3f(0.35f, 0.8f, 1.0f), 1.4f), tr.x + i + 0.5, tr.y + 0.15, tr.z + 0.5, 1, 0.1, 0.05, 0.1, 0);
                        }
                    }
                    if (ct == 14 && anyNear(ps, tr.x + tr.a / 2.0, tr.y, tr.z + tr.b / 2.0, 34 + tr.b / 2.0)) {
                        dl.playSound(null, tr.x + tr.a / 2.0, tr.y, tr.z + 2, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 2.0f, 2.0f);
                    }
                } else if (ct < 30 + dur + 1) {
                    double pos = tr.z + (ct - 30) * speed;
                    double prev = pos - speed;
                    if (ct == 30) {
                        dl.playSound(null, tr.x + tr.a / 2.0, tr.y, tr.z + 2, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.BLOCKS, 1.6f, 1.6f);
                    }
                    for (int i = 0; i < tr.a; i++) {
                        dl.sendParticles(ParticleTypes.ELECTRIC_SPARK, tr.x + i + 0.5, tr.y + 0.2, pos, 3, 0.1, 0.2, 0.6, 0.05);
                        dl.sendParticles(new DustParticleOptions(new Vector3f(0.35f, 0.8f, 1.0f), 1.8f), tr.x + i + 0.5, tr.y + 0.3, pos, 3, 0.15, 0.3, 0.5, 0);
                        if (i % 2 == 0) {
                            dl.sendParticles(ParticleTypes.END_ROD, tr.x + i + 0.5, tr.y + 0.5, pos, 1, 0.1, 0.3, 0.2, 0.0);
                        }
                    }
                    AABB band = new AABB(tr.x, tr.y - 0.3, Math.min(prev, pos) - 0.8, tr.x + tr.a, tr.y + 0.9, Math.max(prev, pos) + 0.8);
                    for (ServerPlayer p : dl.getEntitiesOfClass(ServerPlayer.class, band)) {
                        if (p.isCreative() || p.isSpectator() || !p.onGround()) {
                            continue;
                        }
                        p.hurt(dl.damageSources().lightningBolt(), 7);
                        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 1));
                        p.setDeltaMovement(p.getDeltaMovement().add(0, 0.45, 0));
                        p.hurtMarked = true;
                        dl.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.getX(), p.getY() + 1, p.getZ(), 30, 0.4, 0.8, 0.4, 0.5);
                    }
                }
            }
            default -> {
            }
        }
    }

    private static boolean anyNear(List<ServerPlayer> ps, double x, double y, double z, double r) {
        for (ServerPlayer p : ps) {
            if (p.distanceToSqr(x, y, z) < r * r) {
                return true;
            }
        }
        return false;
    }

    // ============================================================ salas
    private static boolean inside(DungeonData.Room r, ServerPlayer p, int mx, int mz) {
        return p.getX() >= r.x1 + mx && p.getX() <= r.x2 + 1 - mx && p.getZ() >= r.z1 + mz && p.getZ() <= r.z2 + 1 - mz && p.getY() >= r.y1 - (r.type == DungeonData.T_PIT ? 12 : 3) && p.getY() <= r.y2 + 2;
    }

    private static String tagOf(DungeonData.Instance in, int idx) {
        return "mz" + in.id + "r" + idx;
    }

    private static List<DungeonMobEntity> mobsOf(ServerLevel dl, DungeonData.Room r, String tag) {
        AABB box = new AABB(r.x1 - 3, r.y1 - 12, r.z1 - 3, r.x2 + 4, r.y2 + 6, r.z2 + 4);
        return dl.getEntitiesOfClass(DungeonMobEntity.class, box, e -> e.isAlive() && e.getTags().contains(tag));
    }

    public static void fillRect(ServerLevel dl, int[] g, BlockState s) {
        for (int x = g[0]; x <= g[3]; x++) {
            for (int y = g[1]; y <= g[4]; y++) {
                for (int z = g[2]; z <= g[5]; z++) {
                    dl.setBlock(new BlockPos(x, y, z), s, 2 | 16);
                }
            }
        }
    }

    public static BlockState gateBlock(int theme) {
        if (theme == 4) {
            return com.jetvalley.magiaclover.registry.ModBlocks.CINTA.get().defaultBlockState();
        }
        if (theme == 3) {
            return Blocks.BLACK_STAINED_GLASS.defaultBlockState();
        }
        return theme == 0 ? net.minecraft.world.level.block.Blocks.FLOWERING_AZALEA_LEAVES.defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true) : Blocks.IRON_BARS.defaultBlockState();
    }

    public static void setGates(ServerLevel dl, DungeonData.Room r, boolean closed) {
        int theme = dimTheme(dl.dimension());
        for (int[] g : r.gates) {
            fillRect(dl, g, closed ? gateBlock(theme) : AIR);
        }
        if (!r.gates.isEmpty()) {
            int[] g = r.gates.get(0);
            dl.playSound(null, g[0], g[1], g[2], closed ? SoundEvents.IRON_DOOR_CLOSE : SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, 2.0f, 0.6f);
        }
    }

    /** Abre o cierra una sola compuerta de una sala (0 = la de entrada, 1 = la de salida). */
    public static void setGate(ServerLevel dl, DungeonData.Room r, int idx, boolean closed) {
        if (idx < 0 || idx >= r.gates.size()) {
            return;
        }
        int theme = dimTheme(dl.dimension());
        int[] g = r.gates.get(idx);
        fillRect(dl, g, closed ? gateBlock(theme) : AIR);
        dl.playSound(null, g[0], g[1], g[2], closed ? SoundEvents.IRON_DOOR_CLOSE : SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, 2.0f, 0.6f);
    }

    public static void sealBoss(ServerLevel any, int id, boolean sealed) {
        MinecraftServer server = any.getServer();
        DungeonData d = DungeonData.get(server);
        DungeonData.Instance in = d.byId(id);
        ServerLevel dl = in == null ? null : dimFor(server, in.theme);
        if (dl == null || in == null) {
            return;
        }
        in.bossSealed = sealed;
        for (int[] g : in.bossGate) {
            fillRect(dl, g, sealed ? gateBlock(in.theme) : AIR);
        }
        if (!in.bossGate.isEmpty()) {
            int[] g = in.bossGate.get(0);
            dl.playSound(null, g[0], g[1], g[2], sealed ? SoundEvents.IRON_DOOR_CLOSE : SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, 3.0f, 0.4f);
        }
        d.setDirty();
    }

    private static void tell(List<ServerPlayer> ps, DungeonData.Room r, String msg) {
        for (ServerPlayer p : ps) {
            if (inside(r, p, 0, 0)) {
                p.displayClientMessage(Component.literal(msg), true);
            }
        }
    }

    /** Impide saltarse salas de combate: quien esté más allá de una sala sin despejar vuelve a su entrada. */
    private static void enforceProgress(ServerLevel dl, DungeonData.Instance in, List<ServerPlayer> ps) {
        for (ServerPlayer p : ps) {
            if (!p.isAlive() || p.isCreative() || p.isSpectator() || p.getPersistentData().getBoolean("magia_dm_bypass")) {
                continue;
            }
            for (DungeonData.Room r : in.rooms) {
                if ((r.type != DungeonData.T_COMBAT && r.type != DungeonData.T_MINI) || r.cleared) {
                    continue;
                }
                boolean overXZ = p.getX() > r.x1 - 2 && p.getX() < r.x2 + 3 && p.getZ() > r.z1 - 2 && p.getZ() < r.z2 + 3;
                boolean past = p.getZ() > r.z2 + 3 || (overXZ && p.getY() > r.y2 + 2);
                if (past) {
                    p.teleportTo(dl, (r.x1 + r.x2) / 2.0 + 0.5, r.sy, r.z1 + 2.5, p.getYRot(), 0);
                    p.fallDistance = 0;
                    p.setDeltaMovement(0, 0, 0);
                    p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket(Component.literal("§cNo puedes saltarte la sala: supérala primero.")));
                    break;
                }
            }
        }
    }

    private static void tickRooms(ServerLevel dl, DungeonData d, DungeonData.Instance in, List<ServerPlayer> ps) {
        enforceProgress(dl, in, ps);
        boolean dirty = false;
        for (int idx = 0; idx < in.rooms.size(); idx++) {
            DungeonData.Room r = in.rooms.get(idx);
            if (r.cleared || r.type >= 20 || r.type == DungeonData.T_ENTRY || r.type == DungeonData.T_CORR || r.type == DungeonData.T_ANTE || r.type == DungeonData.T_BOSSCORR || r.type == DungeonData.T_BOSS) {
                continue;
            }
            String tag = tagOf(in, idx);
            int inRoom = 0;
            boolean center = false;
            for (ServerPlayer p : ps) {
                if (p.isAlive() && !p.isSpectator() && inside(r, p, 0, 0)) {
                    inRoom++;
                    if (inside(r, p, 3, 5)) {
                        center = true;
                    }
                }
            }
            int n = Math.max(1, inRoom);
            switch (r.type) {
                case DungeonData.T_COMBAT -> {
                    if (!r.active) {
                        if (center) {
                            r.active = true;
                            r.wave = 0;
                            r.delay = 20;
                            r.idle = 0;
                            setGates(dl, r, true);
                            tell(ps, r, "§c⚔ ¡Las puertas se sellan! Sobrevive a las oleadas.");
                            dirty = true;
                        }
                    } else {
                        if (inRoom == 0) {
                            r.idle += 5;
                            if (r.idle > 400) {
                                resetRoom(dl, in, idx, r);
                                dirty = true;
                            }
                            continue;
                        }
                        r.idle = 0;
                        int alive = mobsOf(dl, r, tag).size();
                        if (alive == 0) {
                            if (r.delay > 0) {
                                r.delay -= 5;
                            } else if (r.wave < 3) {
                                r.wave++;
                                spawnWave(dl, in, idx, r, n);
                                r.delay = 15;
                                tell(ps, r, "§e⚔ Oleada " + r.wave + "/3");
                                dirty = true;
                            } else {
                                r.cleared = true;
                                r.active = false;
                                setGates(dl, r, false);
                                clearedFx(dl, r);
                                tell(ps, r, "§a✔ Sala despejada");
                                dirty = true;
                            }
                        }
                    }
                }
                case DungeonData.T_MINI -> {
                    if (!r.active) {
                        if (center) {
                            r.active = true;
                            r.wave = 1;
                            r.idle = 0;
                            setGates(dl, r, true);
                            spawnWave(dl, in, idx, r, n);
                            tell(ps, r, "§4☠ Un guardián despierta en la sala...");
                            dirty = true;
                        }
                    } else {
                        if (inRoom == 0) {
                            r.idle += 5;
                            if (r.idle > 400) {
                                resetRoom(dl, in, idx, r);
                                dirty = true;
                            }
                            continue;
                        }
                        r.idle = 0;
                        boolean bossAlive = false;
                        for (DungeonMobEntity m : mobsOf(dl, r, tag)) {
                            if (m.kind.mini) {
                                bossAlive = true;
                                break;
                            }
                        }
                        if (!bossAlive) {
                            for (DungeonMobEntity m : mobsOf(dl, r, tag)) {
                                m.discard();
                            }
                            r.cleared = true;
                            r.active = false;
                            setGates(dl, r, false);
                            clearedFx(dl, r);
                            if (r.chest != null) {
                                dl.setBlock(r.chest, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, net.minecraft.core.Direction.NORTH), 3);
                                fillLoot(dl, r.chest, in.theme, 2, dl.random);
                                dl.sendParticles(ParticleTypes.END_ROD, r.chest.getX() + 0.5, r.chest.getY() + 1, r.chest.getZ() + 0.5, 40, 0.5, 0.8, 0.5, 0.05);
                            }
                            for (ServerPlayer p : ps) {
                                if (inside(r, p, 0, 0)) {
                                    com.jetvalley.magiaclover.magic.PlayerMagic m = com.jetvalley.magiaclover.magic.MagicCapability.of(p);
                                    if (m.hasBook()) {
                                        m.keptPoints += 1;
                                        com.jetvalley.magiaclover.magic.MagicManager.sync(p);
                                    }
                                }
                            }
                            tell(ps, r, "§a✔ Guardián vencido (+1 punto de habilidad). Un cofre aparece.");
                            dirty = true;
                        }
                    }
                }
                case DungeonData.T_PIT, DungeonData.T_GAUNT -> {
                    if (!r.active) {
                        if (center) {
                            r.active = true;
                            r.wave = 1;
                            spawnWave(dl, in, idx, r, n);
                            tell(ps, r, r.type == DungeonData.T_PIT ? "§c☠ ¡Emboscada sobre el foso!" : "§c☠ ¡La galería cobra vida!");
                            dirty = true;
                        }
                    } else if (mobsOf(dl, r, tag).isEmpty()) {
                        r.cleared = true;
                        r.active = false;
                        tell(ps, r, "§a✔ Despejado");
                        dirty = true;
                    }
                }
                default -> {
                }
            }
        }
        if (dirty) {
            d.setDirty();
        }
    }

    private static void clearedFx(ServerLevel dl, DungeonData.Room r) {
        double cx = (r.x1 + r.x2) / 2.0 + 0.5, cz = (r.z1 + r.z2) / 2.0 + 0.5;
        dl.playSound(null, cx, r.y1 + 1, cz, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.2f, 1.0f);
        dl.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, cx, r.y1 + 2, cz, 60, 4, 1.5, 4, 0.3);
    }

    private static void resetRoom(ServerLevel dl, DungeonData.Instance in, int idx, DungeonData.Room r) {
        for (DungeonMobEntity m : mobsOf(dl, r, tagOf(in, idx))) {
            m.discard();
        }
        r.active = false;
        r.wave = 0;
        r.idle = 0;
        setGates(dl, r, false);
    }

    private static void spawnWave(ServerLevel dl, DungeonData.Instance in, int idx, DungeonData.Room r, int n) {
        String tag = tagOf(in, idx);
        boolean plants = in.theme == 0;
        boolean spd = in.theme == 2;
        boolean sea = in.theme >= 5;
        EntityType<DungeonMobEntity> melee = (sea ? ModEntities.CANGREJO : spd ? ModEntities.CHISPA : plants ? ModEntities.BROTE : ModEntities.CUERVO).get();
        EntityType<DungeonMobEntity> ranged = (sea ? ModEntities.MEDUSA : spd ? ModEntities.CORREDOR : plants ? ModEntities.ESPORA : ModEntities.CULTISTA).get();
        EntityType<DungeonMobEntity> mini = (sea ? ModEntities.TRITON : spd ? ModEntities.CENTINELA : plants ? ModEntities.ENT_MENOR : ModEntities.CABALLERO).get();
        switch (r.type) {
            case DungeonData.T_COMBAT -> {
                int w = r.wave;
                for (int i = 0; i < 2 + w + n; i++) {
                    spawnMob(dl, melee, r, tag, n, false);
                }
                for (int i = 0; i < w; i++) {
                    spawnMob(dl, ranged, r, tag, n, false);
                }
                if (w == 3) {
                    spawnMob(dl, sea ? ModEntities.MEDUSA.get() : spd ? ModEntities.CORREDOR.get() : plants ? ModEntities.CULTISTA.get() : ModEntities.BROTE.get(), r, tag, n, false);
                }
            }
            case DungeonData.T_MINI -> {
                spawnMob(dl, mini, r, tag, n, true);
                for (int i = 0; i < 2 + n; i++) {
                    spawnMob(dl, i % 2 == 0 ? melee : ranged, r, tag, n, false);
                }
            }
            case DungeonData.T_PIT -> {
                for (int i = 0; i < 3 + n; i++) {
                    spawnMob(dl, sea ? ModEntities.CANGREJO.get() : spd ? ModEntities.CHISPA.get() : plants ? ModEntities.ESPORA.get() : ModEntities.CUERVO.get(), r, tag, n, false);
                }
                for (int i = 0; i < 2; i++) {
                    spawnMob(dl, sea ? ModEntities.MEDUSA.get() : spd ? ModEntities.CORREDOR.get() : plants ? ModEntities.BROTE.get() : ModEntities.CULTISTA.get(), r, tag, n, false);
                }
            }
            case DungeonData.T_GAUNT -> {
                for (int i = 0; i < 4 + n; i++) {
                    spawnMob(dl, melee, r, tag, n, false);
                }
                for (int i = 0; i < 3; i++) {
                    spawnMob(dl, ranged, r, tag, n, false);
                }
            }
            default -> {
            }
        }
    }


    private static void ambushMob(ServerLevel dl, EntityType<DungeonMobEntity> type, DungeonData.Trap tr, int players) {
        RandomSource rnd = dl.random;
        for (int tries = 0; tries < 24; tries++) {
            double x = tr.x + 0.5 + (rnd.nextInt(7) - 3);
            double z = tr.z + 0.5 + 9 + rnd.nextInt(8);
            BlockPos bp = BlockPos.containing(x, tr.y, z);
            if (!dl.getBlockState(bp).isAir() || !dl.getBlockState(bp.above()).isAir() || dl.getBlockState(bp.below()).isAir()
                    || !dl.getBlockState(bp.below()).getFluidState().isEmpty()) {
                continue;
            }
            DungeonMobEntity m = type.create(dl);
            if (m == null) {
                return;
            }
            m.moveTo(x, tr.y, z, 180, 0);
            m.addTag("magia_ambush");
            m.setPersistenceRequired();
            m.finalizeSpawn(dl, dl.getCurrentDifficultyAt(bp), MobSpawnType.EVENT, null, null);
            if (players > 1) {
                double hp = m.getAttributeBaseValue(Attributes.MAX_HEALTH) * (1 + 0.35 * (players - 1));
                m.getAttribute(Attributes.MAX_HEALTH).setBaseValue(hp);
                m.setHealth((float) hp);
            }
            dl.addFreshEntity(m);
            dl.sendParticles(ParticleTypes.ELECTRIC_SPARK, x, tr.y + 0.8, z, 20, 0.3, 0.7, 0.3, 0.1);
            return;
        }
    }

    /** Vuelo tras una placa de impulso (corrige la fricción del primer tick) y caída al agua del foso (vuelves al último guardado). */
    private static void tickMovers(ServerLevel dl, DungeonData.Instance in, List<ServerPlayer> ps) {
        for (ServerPlayer p : ps) {
            var pd = p.getPersistentData();
            int fl = pd.getInt("magia_fly");
            if (fl > 0) {
                // vuelo guiado: la velocidad se fija tick a tick con el modelo del salto (igual que el cálculo de las islas)
                if ((fl >= 4 && p.onGround()) || fl > 160 || !p.isAlive()) {
                    pd.remove("magia_fly");
                } else {
                    int fdx = pd.getInt("magia_fdx"), fdz = pd.getInt("magia_fdz");
                    double v = pd.getDouble("magia_fhs") * Math.pow(0.91, fl);
                    double vy = (pd.getDouble("magia_fvy") - 0.08) * 0.98;
                    pd.putDouble("magia_fvy", vy);
                    net.minecraft.world.phys.Vec3 dm = p.getDeltaMovement();
                    p.setDeltaMovement(fdx != 0 ? fdx * v : dm.x, vy, fdz != 0 ? fdz * v : dm.z);
                    p.hurtMarked = true;
                    p.fallDistance = 0;
                    pd.putInt("magia_fly", fl + 1);
                }
            }
            if (!p.isAlive() || p.isCreative() || p.isSpectator() || p.getY() >= DungeonBuilder.FY - 4.5) {
                continue;
            }
            for (DungeonData.Room r : in.rooms) {
                if (r.type == DungeonData.T_PIT && inside(r, p, 0, 0)) {
                    int idx = pd.getInt("magia_cp_" + in.id);
                    for (DungeonData.Trap tr : in.traps) {
                        if (tr.type == DungeonData.TR_CHECK && tr.a == idx && tr.phase == in.id) {
                            p.teleportTo(dl, tr.x + 0.5, tr.y, tr.z + 0.5, p.getYRot(), 0);
                            p.setDeltaMovement(0, 0, 0);
                            p.fallDistance = 0;
                            p.clearFire();
                            dl.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0f, 1.4f);
                            dl.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.getX(), p.getY() + 1, p.getZ(), 30, 0.4, 0.8, 0.4, 0.3);
                            p.displayClientMessage(Component.literal("§b⚡ Vuelves a tu último punto de guardado"), true);
                            break;
                        }
                    }
                    break;
                }
            }
        }
    }

    private static void spawnMob(ServerLevel dl, EntityType<DungeonMobEntity> type, DungeonData.Room r, String tag, int players, boolean center) {
        RandomSource rnd = dl.random;
        for (int tries = 0; tries < 14; tries++) {
            double x, z;
            double y = r.sy;
            if (center) {
                x = (r.x1 + r.x2) / 2.0 + 0.5;
                z = (r.z1 + r.z2) / 2.0 + 0.5;
            } else {
                x = r.x1 + 2 + rnd.nextInt(Math.max(1, r.x2 - r.x1 - 3)) + 0.5;
                z = r.z1 + 3 + rnd.nextInt(Math.max(1, r.z2 - r.z1 - 5)) + 0.5;
            }
            if (r.type == DungeonData.T_PIT) {
                y = type == ModEntities.ESPORA.get() || type == ModEntities.CUERVO.get() ? r.sy + 4 : r.sy;
                if (y == r.sy) {
                    z = r.z1 + 2 + rnd.nextInt(4) + 0.5;
                }
            }
            BlockPos bp = BlockPos.containing(x, y, z);
            if (!dl.getBlockState(bp).isAir() || !dl.getBlockState(bp.above()).isAir()) {
                continue;
            }
            DungeonMobEntity m = type.create(dl);
            if (m == null) {
                return;
            }
            m.moveTo(x, y, z, rnd.nextFloat() * 360, 0);
            m.addTag(tag);
            m.setPersistenceRequired();
            m.finalizeSpawn(dl, dl.getCurrentDifficultyAt(bp), MobSpawnType.EVENT, null, null);
            if (players > 1) {
                double hp = m.getAttributeBaseValue(Attributes.MAX_HEALTH) * (1 + 0.35 * (players - 1));
                m.getAttribute(Attributes.MAX_HEALTH).setBaseValue(hp);
                m.setHealth((float) hp);
            }
            dl.addFreshEntity(m);
            dl.sendParticles(ParticleTypes.POOF, x, y + 0.6, z, 14, 0.3, 0.5, 0.3, 0.05);
            dl.sendParticles(m.kind.theme == 3 ? ParticleTypes.ELECTRIC_SPARK : m.kind.theme == 1 ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.COMPOSTER, x, y + 0.6, z, 14, 0.3, 0.6, 0.3, 0.04);
            return;
        }
    }

    // ============================================================ jefe vencido
    public static void onBossDefeated(ServerLevel sl, int id, BlockPos arena, int floorY, ColossusEntity boss) {
        MinecraftServer server = sl.getServer();
        DungeonData d = DungeonData.get(server);
        DungeonData.Instance in = id >= 0 ? d.byId(id) : null;
        if (in != null) {
            ExitPortals.spawn(sl, arena, floorY, in.theme);
        }
        BookPortalEntity portal = in != null ? null : ModEntities.BOOK_PORTAL.get().create(sl);
        if (portal != null) {
            portal.exitInstance = in != null ? id : -1;
            if (in == null) {
                portal.exitInstance = -2;
            }
            portal.moveTo(arena.getX() + 0.5, floorY + 1.0, arena.getZ() + 0.5, 0, 0);
            sl.addFreshEntity(portal);
        }
        BlockPos chest = new BlockPos(arena.getX() + 6, floorY + 1, arena.getZ());
        sl.setBlock(chest, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, net.minecraft.core.Direction.WEST), 3);
        fillLoot(sl, chest, in != null ? in.theme : 0, 3, sl.random);
        sl.sendParticles(ParticleTypes.END_ROD, chest.getX() + 0.5, chest.getY() + 1, chest.getZ() + 0.5, 60, 0.6, 1.0, 0.6, 0.06);
        if (in != null) {
            in.bossDead = true;
            in.finished = sl.getGameTime();
            d.setDirty();
        }
    }

    // ============================================================ botín
    public static void fillLoot(ServerLevel lv, BlockPos pos, int theme, int tier, RandomSource r) {
        if (!(lv.getBlockEntity(pos) instanceof ChestBlockEntity ch)) {
            return;
        }
        ch.clearContent();
        List<ItemStack> loot = new ArrayList<>();
        loot.add(new ItemStack(Items.GOLD_NUGGET, 6 + r.nextInt(14) * tier));
        loot.add(new ItemStack(Items.EMERALD, 1 + r.nextInt(3 * tier)));
        loot.add(new ItemStack(Items.AMETHYST_SHARD, 2 + r.nextInt(5 * tier)));
        loot.add(new ItemStack(Items.COOKED_BEEF, 3 + r.nextInt(5)));
        if (r.nextInt(100) < 35 + tier * 25) {
            loot.add(new ItemStack(ModItems.ANCIENT_PAGE.get(), 1 + r.nextInt(2 * tier)));
        }
        if (r.nextInt(100) < 15 + tier * 20) {
            loot.add(new ItemStack(theme >= 5 ? ModItems.SEA_SCALE.get() : theme == 0 ? ModItems.ROOT_ESSENCE.get() : theme == 2 ? ModItems.LIGHTNING_ESSENCE.get() : ModItems.MIDNIGHT_FEATHER.get(), 1 + r.nextInt(tier)));
        }
        if (theme >= 5 && r.nextInt(100) < 20 + tier * 15) {
            loot.add(new ItemStack(ModItems.BLACK_PEARL.get()));
        }
        if (theme == 3 && r.nextInt(100) < 25 + tier * 20) {
            loot.add(new ItemStack(ModItems.RULER_FINGER.get(), 1 + r.nextInt(tier + 1)));
        }
        if (theme == 4) {
            if (tier >= 2 && r.nextInt(100) < 35) {
                loot.add(new ItemStack(ModItems.MARKED_CHIP.get()));
            }
            loot.add(new ItemStack(Items.GOLD_INGOT, 4 + r.nextInt(6 * tier)));
            loot.add(new ItemStack(Items.REDSTONE_BLOCK, 1 + r.nextInt(2 * tier)));
            if (r.nextInt(100) < 20 + tier * 15) {
                loot.add(new ItemStack(Items.GOLD_BLOCK, 1 + r.nextInt(tier)));
            }
        }
        if (r.nextInt(100) < 10 * tier) {
            loot.add(new ItemStack(Items.GOLDEN_APPLE));
        }
        if (tier >= 2) {
            loot.add(new ItemStack(Items.DIAMOND, 1 + r.nextInt(tier)));
            loot.add(new ItemStack(Items.EXPERIENCE_BOTTLE, 4 + r.nextInt(8)));
        }
        if (tier >= 3) {
            loot.add(new ItemStack(Items.ENCHANTED_GOLDEN_APPLE));
            loot.add(new ItemStack(ModItems.ANCIENT_PAGE.get(), 6));
            loot.add(new ItemStack(Items.NETHERITE_SCRAP, 1 + r.nextInt(2)));
        }
        List<Integer> slots = new ArrayList<>();
        for (int i = 0; i < ch.getContainerSize(); i++) {
            slots.add(i);
        }
        java.util.Collections.shuffle(slots, new java.util.Random(r.nextLong()));
        for (int i = 0; i < loot.size() && i < slots.size(); i++) {
            ch.setItem(slots.get(i), loot.get(i));
        }
    }

    // ============================================================ ruinas del mundo
    public static Candidate candidate(ServerLevel ow, int rx, int rz) {
        long seed = ow.getSeed();
        RandomSource r = RandomSource.create(seed ^ (rx * 341873128712L) ^ (rz * 132897987541L) ^ 0x4D41474943L);
        if (r.nextFloat() > 0.7f) {
            return null;
        }
        int x = rx * REGION + 48 + r.nextInt(REGION - 96);
        int z = rz * REGION + 48 + r.nextInt(REGION - 96);
        if (Math.abs(x) < 160 && Math.abs(z) < 160) {
            return null;
        }
        long key = ((long) rx << 32) ^ (rz & 0xffffffffL);
        int th = r.nextInt(2);
        if (r.nextFloat() < 0.34f) {
            th = 2;
        }
        if (r.nextFloat() < 0.22f) {
            th = 3;
        }
        if (r.nextFloat() < 0.18f) {
            th = 4;
        }
        if (r.nextFloat() < 0.2f) {
            th = 5;
        }
        return new Candidate(new BlockPos(x, 0, z), th, key);
    }

    public static final String[] THEME_NAMES = {"§aJardín Corrupto", "§5Catedral de la Noche Larga", "§bCircuito Relámpago", "§dShinjuku", "§cCasino Carmesí", "§9Templo Sumergido"};

    public static Candidate nearestRuin(ServerLevel ow, BlockPos from) {
        return nearestRuin(ow, from, -1);
    }

    /** Ruina más cercana; theme -1 = cualquiera. Con un tema concreto se busca más lejos (hasta ~3000 bloques). */
    public static Candidate nearestRuin(ServerLevel ow, BlockPos from, int theme) {
        DungeonData d = DungeonData.get(ow.getServer());
        Candidate best = null;
        double bd = Double.MAX_VALUE;
        for (DungeonData.Ruin r : d.ruins) {
            if (theme >= 0 && r.theme != theme) {
                continue;
            }
            double dd = r.pos.distSqr(from);
            if (dd < bd) {
                bd = dd;
                best = new Candidate(r.pos, r.theme, 0);
            }
        }
        int span = theme >= 0 ? 8 : 3;
        int rx0 = Math.floorDiv(from.getX(), REGION), rz0 = Math.floorDiv(from.getZ(), REGION);
        for (int rx = rx0 - span; rx <= rx0 + span; rx++) {
            for (int rz = rz0 - span; rz <= rz0 + span; rz++) {
                Candidate c = candidate(ow, rx, rz);
                if (c != null && !d.processedRegions.contains(c.key()) && (theme < 0 || c.theme() == theme)) {
                    double dd = c.pos().distSqr(new BlockPos(from.getX(), 0, from.getZ()));
                    if (dd < bd) {
                        bd = dd;
                        best = c;
                    }
                }
            }
        }
        return best;
    }

    private static void scanRuins(MinecraftServer server, DungeonData d) {
        ServerLevel ow = server.overworld();
        for (ServerPlayer p : ow.players()) {
            int rx0 = Math.floorDiv(p.getBlockX() - 100, REGION), rx1 = Math.floorDiv(p.getBlockX() + 100, REGION);
            int rz0 = Math.floorDiv(p.getBlockZ() - 100, REGION), rz1 = Math.floorDiv(p.getBlockZ() + 100, REGION);
            for (int rx = rx0; rx <= rx1; rx++) {
                for (int rz = rz0; rz <= rz1; rz++) {
                    Candidate c = candidate(ow, rx, rz);
                    if (c == null || d.processedRegions.contains(c.key())) {
                        continue;
                    }
                    double dx = p.getX() - c.pos().getX(), dz = p.getZ() - c.pos().getZ();
                    if (dx * dx + dz * dz > 90 * 90) {
                        continue;
                    }
                    if (ow.getChunkSource().getChunkNow(c.pos().getX() >> 4, c.pos().getZ() >> 4) == null) {
                        continue;
                    }
                    d.processedRegions.add(c.key());
                    RuinBuilder.build(ow, c.pos().getX(), c.pos().getZ(), c.theme());
                    d.setDirty();
                }
            }
        }
    }

    /** Ayuda de depuración. */
    public static String describe(MinecraftServer server) {
        DungeonData d = DungeonData.get(server);
        StringBuilder sb = new StringBuilder("Instancias: " + d.instances.size() + ", ruinas: " + d.ruins.size() + ", construyendo: " + JOBS.size());
        for (DungeonData.Instance in : d.instances) {
            sb.append("\n #").append(in.id).append(" tema ").append(in.theme).append(in.built ? " lista" : " en obra").append(in.bossDead ? " (jefe vencido)" : "");
        }
        return sb.toString();
    }

    public static Vec3 spawnOf(DungeonData.Instance in) {
        return new Vec3(in.spawn.getX() + 0.5, in.spawn.getY(), in.spawn.getZ() + 0.5);
    }

    public static int heightAt(ServerLevel lv, int x, int z) {
        return lv.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
    }
}
