package com.jetvalley.magiaclover.client.render;

import com.jetvalley.magiaclover.MagiaClover;
import com.jetvalley.magiaclover.entity.CurseEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Dibuja las maldiciones con sus modelos originales; el rango (común/temida/élite) cambia textura y tamaño. */
public class CurseRenderer extends MobRenderer<CurseEntity, CurseModel> {
    private final String species;

    public CurseRenderer(EntityRendererProvider.Context ctx, CurseEntity.Species species) {
        super(ctx, new CurseModel(ctx.bakeLayer(CurseModel.layer(species.name().toLowerCase())), species.name().toLowerCase()), 0.6f);
        this.species = species.name().toLowerCase();
    }

    @Override
    protected void scale(CurseEntity e, PoseStack ps, float partial) {
        float s = e.tier.scale;
        ps.scale(s, s, s);
        this.shadowRadius = 0.6f * s;
    }

    @Override
    public ResourceLocation getTextureLocation(CurseEntity e) {
        return new ResourceLocation(MagiaClover.MODID, "textures/entity/curse/" + species + "_" + e.tier.name().toLowerCase() + ".png");
    }
}
