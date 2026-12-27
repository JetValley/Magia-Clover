package com.jetvalley.magiaclover.world.village;

import com.jetvalley.magiaclover.registry.ModStructures;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/** Estructura de la Aldea Arcana: busca un claro lo bastante llano, seco y por encima del mar. */
public class ArcaneVillageStructure extends Structure {
    public static final Codec<ArcaneVillageStructure> CODEC = simpleCodec(ArcaneVillageStructure::new);

    public ArcaneVillageStructure(Structure.StructureSettings settings) {
        super(settings);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        int cx = ctx.chunkPos().getMiddleBlockX();
        int cz = ctx.chunkPos().getMiddleBlockZ();
        ChunkGenerator gen = ctx.chunkGenerator();
        LevelHeightAccessor h = ctx.heightAccessor();
        RandomState rs = ctx.randomState();
        List<Integer> ys = new ArrayList<>();
        for (int dx = -18; dx <= 18; dx += 9) {
            for (int dz = -18; dz <= 18; dz += 9) {
                if (dx * dx + dz * dz > 22 * 22) {
                    continue;
                }
                int top = gen.getBaseHeight(cx + dx, cz + dz, Heightmap.Types.WORLD_SURFACE_WG, h, rs);
                int floor = gen.getBaseHeight(cx + dx, cz + dz, Heightmap.Types.OCEAN_FLOOR_WG, h, rs);
                if (top != floor || top < 66) {
                    return Optional.empty();
                }
                ys.add(top - 1);
            }
        }
        Collections.sort(ys);
        if (ys.get(ys.size() - 1) - ys.get(0) > 13) {
            return Optional.empty();
        }
        int ground = ys.get(ys.size() / 2);
        BlockPos center = new BlockPos(cx, ground, cz);
        Rotation rot = Rotation.getRandom(ctx.random());
        long seed = ctx.random().nextLong();
        return Optional.of(new GenerationStub(center, builder -> builder.addPiece(new ArcaneVillagePiece(center, ground, rot, seed))));
    }

    @Override
    public StructureType<?> type() {
        return ModStructures.VILLAGE.get();
    }
}
