package com.jetvalley.magiaclover.client.render;

import com.jetvalley.magiaclover.MagiaClover;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/** Renderizador genérico: modelo GeckoLib por nombre, escala y capa de brillo (ojos, runas, corazones). */
public class GeoMobRenderer<T extends LivingEntity & GeoEntity> extends GeoEntityRenderer<T> {
    public GeoMobRenderer(EntityRendererProvider.Context ctx, String id, float scale, float shadow) {
        super(ctx, new DefaultedEntityGeoModel<>(new ResourceLocation(MagiaClover.MODID, id)));
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
        withScale(scale);
        this.shadowRadius = shadow;
    }

    @Override
    protected float getDeathMaxRotation(T animatable) {
        return 0f;
    }
}
