package com.jetvalley.magiaclover.magic.king;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.Tags;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayDeque;
import java.util.IdentityHashMap;
import java.util.Map;

/**
 * Destrucción de bloques del Rey Maldito, repartida en ticks: cada nivel tiene una cola y se procesan como máximo
 * {@link #PER_TICK} bloques por tick (para no congelar el servidor). Respeta la gamerule y no actúa en las mazmorras.
 */
@Mod.EventBusSubscriber(modid = com.jetvalley.magiaclover.MagiaClover.MODID)
public final class BlockDestroyer {
    public static final GameRules.Key<GameRules.BooleanValue> RULE =
            GameRules.register("magiaCloverDestruccion", GameRules.Category.MISC, GameRules.BooleanValue.create(true));

    public enum Mode {
        /** Solo bloques blandos (madera, hojas, tierra, grava, lana...). */
        SOFT,
        /** Todo menos bedrock y obsidiana. */
        ALL_BUT_OBSIDIAN,
        /** Todo menos bedrock, obsidiana y menas. */
        GRID,
        /** Todo menos bedrock. */
        ALL
    }

    private static final int PER_TICK = 2500;
    private static final Map<ServerLevel, ArrayDeque<long[]>> QUEUES = new IdentityHashMap<>();
    /** Datos de la cola: {pos, modo(0..3), magma(0/1)}. */

    public static boolean allowed(ServerLevel level) {
        return level.getGameRules().getBoolean(RULE) && !level.dimension().location().getNamespace().equals("magiaclover");
    }

    public static boolean breakable(BlockState s, Mode mode) {
        if (s.isAir() || s.is(Blocks.BEDROCK) || s.is(Blocks.BARRIER) || s.is(Blocks.END_PORTAL_FRAME) || s.is(Blocks.COMMAND_BLOCK)) {
            return false;
        }
        if (s.is(Blocks.WATER) || s.is(Blocks.LAVA)) {
            return mode != Mode.SOFT;
        }
        return switch (mode) {
            case ALL -> true;
            case ALL_BUT_OBSIDIAN -> !s.is(Blocks.OBSIDIAN) && !s.is(Blocks.CRYING_OBSIDIAN);
            case GRID -> !s.is(Blocks.OBSIDIAN) && !s.is(Blocks.CRYING_OBSIDIAN) && !s.is(Tags.Blocks.ORES);
            case SOFT -> s.is(BlockTags.LEAVES) || s.is(BlockTags.LOGS) || s.is(BlockTags.PLANKS) || s.is(BlockTags.WOOL)
                    || s.is(BlockTags.DIRT) || s.is(BlockTags.SAND) || s.is(Blocks.GRAVEL) || s.is(BlockTags.FLOWERS)
                    || s.is(BlockTags.WOODEN_STAIRS) || s.is(BlockTags.WOODEN_SLABS) || s.is(BlockTags.WOODEN_FENCES)
                    || s.is(Blocks.GRASS_BLOCK) || s.is(Blocks.MOSS_BLOCK) || s.is(Blocks.SNOW_BLOCK) || s.is(Blocks.CLAY)
                    || s.is(BlockTags.REPLACEABLE) || s.is(BlockTags.CROPS) || s.is(BlockTags.WOODEN_DOORS)
                    || (s.getBlock().defaultDestroyTime() >= 0 && s.getBlock().defaultDestroyTime() <= 0.7f);
        };
    }

    /** Pone en cola un bloque para destruir (comprueba la regla al llegar a procesarse). */
    public static void queue(ServerLevel level, BlockPos pos, Mode mode) {
        queue(level, pos, mode, false);
    }

    public static void queue(ServerLevel level, BlockPos pos, Mode mode, boolean magma) {
        queueRaw(level, pos, mode, magma ? 1 : 0);
    }

    /** Pone una llama sobre un bloque sólido (si el aire de encima está libre). */
    public static void queueFire(ServerLevel level, BlockPos airPos) {
        queueRaw(level, airPos, Mode.ALL, 2);
    }

    /** Pone una fuente de agua en un hueco (aire o bloque reemplazable). Se usa al llenar cráteres de la ultimate de Agua. */
    public static void queueWater(ServerLevel level, BlockPos pos) {
        queueRaw(level, pos, Mode.ALL, 3);
    }

    private static void queueRaw(ServerLevel level, BlockPos pos, Mode mode, int what) {
        if (!allowed(level)) {
            return;
        }
        QUEUES.computeIfAbsent(level, l -> new ArrayDeque<>()).add(new long[]{pos.asLong(), mode.ordinal(), what});
    }

    public static int pending(ServerLevel level) {
        ArrayDeque<long[]> q = QUEUES.get(level);
        return q == null ? 0 : q.size();
    }

    @SubscribeEvent
    public static void tick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel lv)) {
            return;
        }
        ArrayDeque<long[]> q = QUEUES.get(lv);
        if (q == null || q.isEmpty()) {
            return;
        }
        Mode[] modes = Mode.values();
        for (int i = 0; i < PER_TICK && !q.isEmpty(); i++) {
            long[] e = q.poll();
            BlockPos pos = BlockPos.of(e[0]);
            if (!lv.isLoaded(pos)) {
                continue;
            }
            BlockState s = lv.getBlockState(pos);
            if (e[2] == 1) {
                if (!s.isAir() && !s.is(Blocks.BEDROCK) && !s.is(Blocks.WATER) && !s.is(Blocks.LAVA)) {
                    lv.setBlock(pos, Blocks.MAGMA_BLOCK.defaultBlockState(), 2 | 16);
                }
                continue;
            }
            if (e[2] == 3) {
                if (s.isAir() || (s.canBeReplaced() && s.getFluidState().isEmpty())) {
                    lv.setBlock(pos, Blocks.WATER.defaultBlockState(), 2 | 16);
                }
                continue;
            }
            if (e[2] == 2) {
                if (s.isAir() && lv.getBlockState(pos.below()).isSolid()) {
                    lv.setBlock(pos, Blocks.FIRE.defaultBlockState(), 2 | 16);
                }
                continue;
            }
            if (breakable(s, modes[(int) e[1]])) {
                lv.setBlock(pos, Blocks.AIR.defaultBlockState(), 2 | 16 | 32);
            }
        }
    }

    private BlockDestroyer() {
    }
}
