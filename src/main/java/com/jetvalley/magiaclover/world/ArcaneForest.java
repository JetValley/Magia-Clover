package com.jetvalley.magiaclover.world;

import com.jetvalley.magiaclover.MagiaClover;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;

/** Constantes del Bosque Arcano (el bioma mágico). */
public final class ArcaneForest {
    public static final ResourceKey<Biome> BIOME = ResourceKey.create(Registries.BIOME, new ResourceLocation(MagiaClover.MODID, "bosque_arcano"));
    public static final ResourceKey<ConfiguredFeature<?, ?>> TREES = ResourceKey.create(Registries.CONFIGURED_FEATURE, new ResourceLocation(MagiaClover.MODID, "arboles_arcanos"));

    private ArcaneForest() {
    }
}
