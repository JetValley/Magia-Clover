package com.jetvalley.magiaclover.registry;

import com.jetvalley.magiaclover.MagiaClover;
import com.jetvalley.magiaclover.block.AcidBlock;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import net.minecraftforge.common.SoundActions;
import net.minecraftforge.fluids.FluidType;
import net.minecraftforge.fluids.ForgeFlowingFluid;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.function.Consumer;

/** Ácido verde brillante que deja la Noche de Mil Alas. */
public final class ModFluids {
    public static final DeferredRegister<FluidType> FLUID_TYPES = DeferredRegister.create(ForgeRegistries.Keys.FLUID_TYPES, MagiaClover.MODID);
    public static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(ForgeRegistries.FLUIDS, MagiaClover.MODID);

    private static final ResourceLocation STILL = new ResourceLocation(MagiaClover.MODID, "block/acid_still");
    private static final ResourceLocation FLOW = new ResourceLocation(MagiaClover.MODID, "block/acid_flow");

    public static final RegistryObject<FluidType> ACID_TYPE = FLUID_TYPES.register("acido", () -> new FluidType(
            FluidType.Properties.create().lightLevel(13).density(1400).viscosity(2500).temperature(500)
                    .canSwim(true).canDrown(false).canConvertToSource(false).canExtinguish(false).fallDistanceModifier(0.0f)
                    .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL_LAVA)
                    .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY_LAVA)) {
        @Override
        public void initializeClient(Consumer<IClientFluidTypeExtensions> consumer) {
            consumer.accept(new IClientFluidTypeExtensions() {
                @Override
                public ResourceLocation getStillTexture() {
                    return STILL;
                }

                @Override
                public ResourceLocation getFlowingTexture() {
                    return FLOW;
                }

                @Override
                public ResourceLocation getOverlayTexture() {
                    return STILL;
                }

                @Override
                public ResourceLocation getRenderOverlayTexture(net.minecraft.client.Minecraft mc) {
                    return new ResourceLocation(MagiaClover.MODID, "textures/block/acid_still.png");
                }

                @Override
                public org.joml.Vector3f modifyFogColor(net.minecraft.client.Camera camera, float partialTick,
                                                        net.minecraft.client.multiplayer.ClientLevel level, int renderDistance,
                                                        float darkenWorldAmount, org.joml.Vector3f fluidFogColor) {
                    return new org.joml.Vector3f(0.25f, 0.9f, 0.15f);
                }

                @Override
                public void modifyFogRender(net.minecraft.client.Camera camera, net.minecraft.client.renderer.FogRenderer.FogMode mode,
                                            float renderDistance, float partialTick, float nearDistance, float farDistance,
                                            com.mojang.blaze3d.shaders.FogShape shape) {
                    com.mojang.blaze3d.systems.RenderSystem.setShaderFogStart(0.0f);
                    com.mojang.blaze3d.systems.RenderSystem.setShaderFogEnd(4.0f);
                }
            });
        }
    });

    public static final RegistryObject<FlowingFluid> ACID = FLUIDS.register("acido", () -> new ForgeFlowingFluid.Source(props()));
    public static final RegistryObject<FlowingFluid> ACID_FLOWING = FLUIDS.register("acido_fluyendo", () -> new ForgeFlowingFluid.Flowing(props()));

    public static final RegistryObject<AcidBlock> ACID_BLOCK = ModBlocks.BLOCKS.register("acido",
            () -> new AcidBlock(ACID, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_GREEN).replaceable().noCollission()
                    .strength(100.0f).pushReaction(PushReaction.DESTROY).noLootTable().liquid().lightLevel(s -> 13)));

    private static ForgeFlowingFluid.Properties props() {
        return new ForgeFlowingFluid.Properties(ACID_TYPE, ACID, ACID_FLOWING).block(ACID_BLOCK)
                .slopeFindDistance(2).levelDecreasePerBlock(2).tickRate(30);
    }

    public static void init() {
    }

    private ModFluids() {
    }
}
