package com.jetvalley.magiaclover.world;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Todo lo persistente de las mazmorras: instancias (una por entrada), salas, trampas y ruinas del mundo. */
public class DungeonData extends SavedData {
    public static final int T_ENTRY = 0, T_CORR = 1, T_COMBAT = 2, T_PIT = 3, T_MINI = 4, T_GAUNT = 5, T_ANTE = 6, T_BOSSCORR = 7, T_BOSS = 8;
    public static final int TR_DART = 0, TR_SPIKES = 1, TR_FLAME = 2, TR_CRUSH = 3, TR_CRUMBLE = 4, TR_BOOST = 5, TR_SWEEP = 6, TR_AMBUSH = 7, TR_LEVER = 8, TR_CHECK = 9;

    public int nextSlot;
    public final List<Instance> instances = new ArrayList<>();
    public final List<Ruin> ruins = new ArrayList<>();
    public final Set<Long> processedRegions = new HashSet<>();

    public static final class Room {
        public int type;
        public int x1, y1, z1, x2, y2, z2;
        public boolean cleared, active;
        public int wave;
        public int sy;
        public final List<int[]> gates = new ArrayList<>();
        public BlockPos chest;
        // transitorios
        public int idle, delay;
    }

    public static final class Trap {
        public int type, x, y, z, dx, dz, a, b, phase;
        public String block = "";
        public int timer;
    }

    public static final class Instance {
        public int id, theme;
        public BlockPos origin = BlockPos.ZERO;
        public BlockPos spawn = BlockPos.ZERO;
        public BlockPos returnPos = BlockPos.ZERO;
        public BlockPos rest = BlockPos.ZERO;
        /** Segundo punto de descanso (p. ej. el piso de descanso del Gran Árbol). */
        public BlockPos rest2 = BlockPos.ZERO;
        public BlockPos arenaCenter = BlockPos.ZERO;
        public int arenaR, floorY;
        public boolean built, bossDead;
        /** Etapa del recorrido (mazmorra Shinjuku). */
        public int stage;
        public long created, finished;
        public final List<Room> rooms = new ArrayList<>();
        public final List<Trap> traps = new ArrayList<>();
        public final List<int[]> bossGate = new ArrayList<>();
        public boolean bossSealed;
        /** Acertijo de las mareas (tema 5): {0,x,y,z,color} fuente, {1,x1,y1,z1,x2,y2,z2} sello, {2,c0,c1,c2,abierto}, {3,x,y,z} Ilhara. */
        public final List<int[]> tide = new ArrayList<>();
        public transient int tideProgress;
        /** Casino Carmesí: fichas compartidas del grupo, fichas con las que se empezó y la zona más lejana desbloqueada. */
        public int chips, chipBase;
        // transitorio
        public final Set<java.util.UUID> waiting = new HashSet<>();
    }

    public static final class Ruin {
        public BlockPos pos = BlockPos.ZERO;
        public int theme;
        public int instance = -1;
    }

    public static DungeonData get(MinecraftServer server) {
        ServerLevel ow = server.overworld();
        return ow.getDataStorage().computeIfAbsent(DungeonData::load, DungeonData::new, "magiaclover_dungeons");
    }

    public Instance byId(int id) {
        for (Instance i : instances) {
            if (i.id == id) {
                return i;
            }
        }
        return null;
    }

    private static BlockPos pos(CompoundTag t, String k) {
        int[] a = t.getIntArray(k);
        return a.length == 3 ? new BlockPos(a[0], a[1], a[2]) : BlockPos.ZERO;
    }

    private static void putPos(CompoundTag t, String k, BlockPos p) {
        t.putIntArray(k, new int[]{p.getX(), p.getY(), p.getZ()});
    }

    public static DungeonData load(CompoundTag tag) {
        DungeonData d = new DungeonData();
        d.nextSlot = tag.getInt("nextSlot");
        for (long l : tag.getLongArray("regions")) {
            d.processedRegions.add(l);
        }
        for (Tag t : tag.getList("ruins", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            Ruin r = new Ruin();
            r.pos = pos(c, "pos");
            r.theme = c.getInt("theme");
            r.instance = c.getInt("instance");
            d.ruins.add(r);
        }
        for (Tag t : tag.getList("instances", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            Instance i = new Instance();
            i.id = c.getInt("id");
            i.theme = c.getInt("theme");
            i.origin = pos(c, "origin");
            i.spawn = pos(c, "spawn");
            i.returnPos = pos(c, "ret");
            i.rest = pos(c, "rest");
            i.rest2 = c.contains("rest2") ? pos(c, "rest2") : BlockPos.ZERO;
            i.arenaCenter = pos(c, "arena");
            i.arenaR = c.getInt("arenaR");
            i.floorY = c.getInt("floorY");
            i.built = c.getBoolean("built");
            i.bossDead = c.getBoolean("bossDead");
            i.created = c.getLong("created");
            i.finished = c.getLong("finished");
            i.bossSealed = c.getBoolean("bossSealed");
            i.stage = c.getInt("stage");
            i.chips = c.getInt("chips");
            i.chipBase = c.getInt("chipBase");
            for (Tag rt : c.getList("rooms", Tag.TAG_COMPOUND)) {
                CompoundTag rc = (CompoundTag) rt;
                Room r = new Room();
                int[] b = rc.getIntArray("b");
                r.type = rc.getInt("type");
                r.x1 = b[0];
                r.y1 = b[1];
                r.z1 = b[2];
                r.x2 = b[3];
                r.y2 = b[4];
                r.z2 = b[5];
                r.cleared = rc.getBoolean("cleared");
                r.active = rc.getBoolean("active");
                r.wave = rc.getInt("wave");
                r.sy = rc.contains("sy") ? rc.getInt("sy") : r.y1;
                if (rc.contains("chest")) {
                    r.chest = pos(rc, "chest");
                }
                for (Tag gt : rc.getList("gates", Tag.TAG_INT_ARRAY)) {
                    r.gates.add(((net.minecraft.nbt.IntArrayTag) gt).getAsIntArray());
                }
                i.rooms.add(r);
            }
            for (Tag tt : c.getList("traps", Tag.TAG_INT_ARRAY)) {
                int[] a = ((net.minecraft.nbt.IntArrayTag) tt).getAsIntArray();
                Trap tr = new Trap();
                tr.type = a[0];
                tr.x = a[1];
                tr.y = a[2];
                tr.z = a[3];
                tr.dx = a[4];
                tr.dz = a[5];
                tr.a = a[6];
                tr.b = a[7];
                tr.phase = a[8];
                i.traps.add(tr);
            }
            for (Tag tt : c.getList("tide", Tag.TAG_INT_ARRAY)) {
                i.tide.add(((net.minecraft.nbt.IntArrayTag) tt).getAsIntArray());
            }
            for (Tag gt : c.getList("bossGate", Tag.TAG_INT_ARRAY)) {
                i.bossGate.add(((net.minecraft.nbt.IntArrayTag) gt).getAsIntArray());
            }
            d.instances.add(i);
        }
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putInt("nextSlot", nextSlot);
        tag.putLongArray("regions", processedRegions.stream().mapToLong(Long::longValue).toArray());
        ListTag rl = new ListTag();
        for (Ruin r : ruins) {
            CompoundTag c = new CompoundTag();
            putPos(c, "pos", r.pos);
            c.putInt("theme", r.theme);
            c.putInt("instance", r.instance);
            rl.add(c);
        }
        tag.put("ruins", rl);
        ListTag il = new ListTag();
        for (Instance i : instances) {
            CompoundTag c = new CompoundTag();
            c.putInt("id", i.id);
            c.putInt("theme", i.theme);
            putPos(c, "origin", i.origin);
            putPos(c, "spawn", i.spawn);
            putPos(c, "ret", i.returnPos);
            putPos(c, "rest", i.rest);
            putPos(c, "rest2", i.rest2);
            putPos(c, "arena", i.arenaCenter);
            c.putInt("arenaR", i.arenaR);
            c.putInt("floorY", i.floorY);
            c.putBoolean("built", i.built);
            c.putBoolean("bossDead", i.bossDead);
            c.putLong("created", i.created);
            c.putLong("finished", i.finished);
            c.putBoolean("bossSealed", i.bossSealed);
            c.putInt("stage", i.stage);
            c.putInt("chips", i.chips);
            c.putInt("chipBase", i.chipBase);
            ListTag rooms = new ListTag();
            for (Room r : i.rooms) {
                CompoundTag rc = new CompoundTag();
                rc.putInt("type", r.type);
                rc.putIntArray("b", new int[]{r.x1, r.y1, r.z1, r.x2, r.y2, r.z2});
                rc.putBoolean("cleared", r.cleared);
                rc.putBoolean("active", r.active);
                rc.putInt("wave", r.wave);
                rc.putInt("sy", r.sy);
                if (r.chest != null) {
                    putPos(rc, "chest", r.chest);
                }
                ListTag gl = new ListTag();
                for (int[] g : r.gates) {
                    gl.add(new net.minecraft.nbt.IntArrayTag(g));
                }
                rc.put("gates", gl);
                rooms.add(rc);
            }
            c.put("rooms", rooms);
            ListTag trs = new ListTag();
            for (Trap tr : i.traps) {
                trs.add(new net.minecraft.nbt.IntArrayTag(new int[]{tr.type, tr.x, tr.y, tr.z, tr.dx, tr.dz, tr.a, tr.b, tr.phase}));
            }
            c.put("traps", trs);
            ListTag bg = new ListTag();
            for (int[] g : i.bossGate) {
                bg.add(new net.minecraft.nbt.IntArrayTag(g));
            }
            c.put("bossGate", bg);
            ListTag td = new ListTag();
            for (int[] g : i.tide) {
                td.add(new net.minecraft.nbt.IntArrayTag(g));
            }
            c.put("tide", td);
            il.add(c);
        }
        tag.put("instances", il);
        return tag;
    }
}
