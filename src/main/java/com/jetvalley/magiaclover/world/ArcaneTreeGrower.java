package com.jetvalley.magiaclover.world;

import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.grower.AbstractTreeGrower;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;

/** El retoño arcano crece en cualquiera de los tres árboles del bosque (alto, curvo o bifurcado). */
public class ArcaneTreeGrower extends AbstractTreeGrower {
    @Override
    protected ResourceKey<ConfiguredFeature<?, ?>> getConfiguredFeature(RandomSource random, boolean flowers) {
        return ArcaneForest.TREES;
    }
}
