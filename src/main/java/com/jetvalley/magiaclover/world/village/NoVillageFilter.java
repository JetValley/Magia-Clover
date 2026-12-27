package com.jetvalley.magiaclover.world.village;

import com.jetvalley.magiaclover.registry.ModStructures;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementFilter;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;
import net.minecraft.world.level.levelgen.structure.Structure;

/** Filtro de colocación: impide que árboles y flores crezcan encima de la Aldea Arcana. */
public class NoVillageFilter extends PlacementFilter {
    public static final NoVillageFilter INSTANCE = new NoVillageFilter();
    public static final Codec<NoVillageFilter> CODEC = Codec.unit(() -> INSTANCE);
    private static final ResourceKey<Structure> KEY = ResourceKey.create(Registries.STRUCTURE, new ResourceLocation("magiaclover", "aldea_arcana"));

    @Override
    protected boolean shouldPlace(PlacementContext ctx, RandomSource rnd, BlockPos pos) {
        if (ctx.getLevel() instanceof WorldGenRegion region) {
            StructureManager sm = region.getLevel().structureManager().forWorldGenRegion(region);
            return !sm.getStructureWithPieceAt(pos, KEY).isValid();
        }
        return true;
    }

    @Override
    public PlacementModifierType<?> type() {
        return ModStructures.NO_VILLAGE.get();
    }
}
