package com.jetvalley.magiaclover.world.village;

import com.jetvalley.magiaclover.entity.ArcaneMerchantEntity;
import com.jetvalley.magiaclover.registry.ModBlocks;
import com.jetvalley.magiaclover.registry.ModEntities;
import com.jetvalley.magiaclover.registry.ModStructures;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * La Aldea Arcana. Una sola pieza grande: cada trozo de chunk allana el terreno (plano en el centro, con transición
 * suave hacia fuera) y coloca sus bloques, así que funciona igual aunque la aldea cruce varios chunks.
 */
public class ArcaneVillagePiece extends StructurePiece {
    private final BlockPos center;
    private final int groundY;
    private final Rotation rot;
    private final long seed;

    private List<BlockPos> cachePos;
    private List<BlockState> cacheState;
    private Set<Long> paved;

    public ArcaneVillagePiece(BlockPos center, int groundY, Rotation rot, long seed) {
        super(ModStructures.VILLAGE_PIECE.get(), 0, new BoundingBox(center.getX() - ArcaneVillageLayout.R_TOTAL, groundY - 16,
                center.getZ() - ArcaneVillageLayout.R_TOTAL, center.getX() + ArcaneVillageLayout.R_TOTAL, groundY + 30,
                center.getZ() + ArcaneVillageLayout.R_TOTAL));
        this.center = center;
        this.groundY = groundY;
        this.rot = rot;
        this.seed = seed;
    }

    public ArcaneVillagePiece(CompoundTag tag) {
        super(ModStructures.VILLAGE_PIECE.get(), tag);
        this.center = new BlockPos(tag.getInt("CX"), 0, tag.getInt("CZ"));
        this.groundY = tag.getInt("GY");
        this.rot = Rotation.values()[tag.getInt("Rot") & 3];
        this.seed = tag.getLong("Seed");
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
        tag.putInt("CX", center.getX());
        tag.putInt("CZ", center.getZ());
        tag.putInt("GY", groundY);
        tag.putInt("Rot", rot.ordinal());
        tag.putLong("Seed", seed);
    }

    private synchronized void ensureCache() {
        if (cachePos != null) {
            return;
        }
        Map<BlockPos, BlockState> local = ArcaneVillageLayout.build(RandomSource.create(seed));
        List<BlockPos> ps = new ArrayList<>(local.size());
        List<BlockState> ss = new ArrayList<>(local.size());
        Set<Long> pv = new HashSet<>();
        local.forEach((p, s) -> {
            BlockPos q = VillageGrid.rotate(p.getX(), p.getY(), p.getZ(), rot);
            BlockPos w = new BlockPos(center.getX() + q.getX(), groundY + q.getY(), center.getZ() + q.getZ());
            ps.add(w);
            ss.add(VillageGrid.rotateState(s, rot));
            if (p.getY() <= 0) {
                pv.add(BlockPos.asLong(w.getX(), 0, w.getZ()));
            }
        });
        paved = pv;
        cacheState = ss;
        cachePos = ps;
    }

    private static int hash(long seed, int x, int z) {
        long h = seed ^ (x * 341873128712L) ^ (z * 132897987541L);
        h ^= h >>> 33;
        h *= 0xff51afd7ed558ccdL;
        h ^= h >>> 29;
        return (int) (h & 0xFFFFFF);
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager sm, ChunkGenerator gen, RandomSource rnd, BoundingBox box, ChunkPos cp, BlockPos pivot) {
        ensureCache();
        BoundingBox bb = getBoundingBox();
        int minX = Math.max(box.minX(), bb.minX()), maxX = Math.min(box.maxX(), bb.maxX());
        int minZ = Math.max(box.minZ(), bb.minZ()), maxZ = Math.min(box.maxZ(), bb.maxZ());
        if (minX > maxX || minZ > maxZ) {
            return;
        }
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        BlockState grass = Blocks.GRASS_BLOCK.defaultBlockState();
        BlockState dirt = Blocks.DIRT.defaultBlockState();
        BlockState air = Blocks.AIR.defaultBlockState();
        BlockState flower = ModBlocks.MANA_FLOWER.get().defaultBlockState();
        BlockState mush = ModBlocks.GLOW_MUSHROOM.get().defaultBlockState();
        BlockState crystal = ModBlocks.MANA_CRYSTAL.get().defaultBlockState();
        BlockState tall = Blocks.GRASS.defaultBlockState();
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                double dx = x - center.getX(), dz = z - center.getZ();
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d > ArcaneVillageLayout.R_TOTAL) {
                    continue;
                }
                int top = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1;
                int target;
                if (d <= ArcaneVillageLayout.R_FLAT) {
                    target = groundY;
                } else {
                    double t = (d - ArcaneVillageLayout.R_FLAT) / ArcaneVillageLayout.BLEND;
                    target = (int) Math.round(Mth.lerp(t, groundY, top));
                }
                if (top > target) {
                    for (int y = top; y > target; y--) {
                        level.setBlock(p.set(x, y, z), air, 2);
                    }
                    level.setBlock(p.set(x, target, z), grass, 2);
                    for (int y = target - 1; y >= target - 3; y--) {
                        level.setBlock(p.set(x, y, z), dirt, 2);
                    }
                } else if (top < target) {
                    for (int y = top + 1; y < target; y++) {
                        level.setBlock(p.set(x, y, z), dirt, 2);
                    }
                    level.setBlock(p.set(x, target, z), grass, 2);
                }
                // césped con flores de maná, hongos y algún cristal, salvo donde hay pavimento o edificios
                if (d <= ArcaneVillageLayout.R_FLAT - 1 && !paved.contains(BlockPos.asLong(x, 0, z))) {
                    float f = hash(seed, x, z) / (float) 0xFFFFFF;
                    BlockState deco = f < 0.05f ? flower : f < 0.075f ? mush : f < 0.081f ? crystal : f < 0.22f ? tall : null;
                    if (deco != null) {
                        level.setBlock(p.set(x, groundY + 1, z), deco, 2);
                    }
                }
            }
        }
        for (int i = 0; i < cachePos.size(); i++) {
            BlockPos w = cachePos.get(i);
            if (box.isInside(w) && bb.isInside(w)) {
                level.setBlock(w, cacheState.get(i), 2);
            }
        }
        // los vecinos aparecen una sola vez, en el trozo que contiene su puesto
        spawnNpc(level, box, ModEntities.MERCHANT.get(), ArcaneVillageLayout.MERCHANT, net.minecraft.core.Direction.SOUTH, rot, center, groundY);
        spawnNpc(level, box, ModEntities.BROOMWRIGHT.get(), ArcaneVillageLayout.BROOMWRIGHT, net.minecraft.core.Direction.WEST, rot, center, groundY);
    }

    private static void spawnNpc(WorldGenLevel level, BoundingBox box, net.minecraft.world.entity.EntityType<? extends ArcaneMerchantEntity> type,
                                 BlockPos local, net.minecraft.core.Direction face, net.minecraft.world.level.block.Rotation rot, BlockPos center, int groundY) {
        BlockPos mq = VillageGrid.rotate(local.getX(), local.getY(), local.getZ(), rot);
        BlockPos spot = new BlockPos(center.getX() + mq.getX(), groundY + mq.getY(), center.getZ() + mq.getZ());
        if (!box.isInside(spot)) {
            return;
        }
        ServerLevel sl = level.getLevel();
        ArcaneMerchantEntity m = type.create(sl);
        if (m != null) {
            m.moveTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, rot.rotate(face).toYRot(), 0f);
            m.setPersistenceRequired();
            m.setHome(spot);
            m.finalizeSpawn(level, level.getCurrentDifficultyAt(spot), MobSpawnType.STRUCTURE, null, null);
            level.addFreshEntityWithPassengers(m);
        }
    }
}
