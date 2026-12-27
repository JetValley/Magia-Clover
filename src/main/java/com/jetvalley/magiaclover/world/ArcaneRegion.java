package com.jetvalley.magiaclover.world;

import com.jetvalley.magiaclover.MagiaClover;
import com.mojang.datafixers.util.Pair;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.Climate;
import terrablender.api.Region;
import terrablender.api.RegionType;

import java.util.function.Consumer;

/** Región de TerraBlender: dentro de ella, los bosques normales se sustituyen por el Bosque Arcano. */
public class ArcaneRegion extends Region {
    public ArcaneRegion(int weight) {
        super(new ResourceLocation(MagiaClover.MODID, "overworld"), RegionType.OVERWORLD, weight);
    }

    @Override
    public void addBiomes(Registry<Biome> registry, Consumer<Pair<Climate.ParameterPoint, ResourceKey<Biome>>> mapper) {
        this.addModifiedVanillaOverworldBiomes(mapper, builder -> builder.replaceBiome(Biomes.FOREST, ArcaneForest.BIOME));
    }
}
