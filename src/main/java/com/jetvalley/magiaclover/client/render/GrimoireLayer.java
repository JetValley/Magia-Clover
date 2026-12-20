package com.jetvalley.magiaclover.client.render;

import com.jetvalley.magiaclover.client.ClientBooks;
import com.jetvalley.magiaclover.magic.BookVisuals;
import com.jetvalley.magiaclover.registry.ModItems;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Dibuja el grimorio junto al jugador: en su funda en la cadera, o flotando a su lado cuando lo usa. */
public class GrimoireLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private static ItemStack holster;

    public GrimoireLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    private static ItemStack holsterStack() {
        if (holster == null) {
            holster = new ItemStack(ModItems.HOLSTER.get());
        }
        return holster;
    }

    @Override
    public void render(PoseStack ps, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                       float netHeadYaw, float headPitch) {
        ClientBooks.Entry entry = ClientBooks.get(player.getUUID());
        if (entry == null || entry.state == BookVisuals.NONE || player.isInvisible() || entry.stack.isEmpty()) {
            return;
        }
        ItemRenderer items = Minecraft.getInstance().getItemRenderer();
        ps.pushPose();
        this.getParentModel().body.translateAndRotate(ps);

        if (entry.state == BookVisuals.DRAWN || entry.stow > 0) {
            float bob = Mth.sin(ageInTicks * 0.08f) * 0.035f;
            float sway = Mth.sin(ageInTicks * 0.05f) * 4.0f;
            // Sale de la cadera hacia arriba durante medio segundo
            float rise = entry.stow > 0 ? Mth.clamp((entry.stow - partialTick) / ClientBooks.STOW_TICKS, 0.0f, 1.0f)
                    : Mth.clamp((entry.age + partialTick) / 10.0f, 0.0f, 1.0f);
            rise = rise * rise * (3.0f - 2.0f * rise);
            float x = Mth.lerp(rise, -0.34f, -0.72f);
            float y = Mth.lerp(rise, 0.66f, 0.30f) + bob;
            ps.translate(x, y, -0.6f);
            ps.scale(-1.0f, -1.0f, 1.0f);
            float[] T = com.jetvalley.magiaclover.magic.DebugTune.V;
            ps.mulPose(Axis.YP.rotationDegrees(T[10] + sway));
            ps.mulPose(Axis.XP.rotationDegrees(T[11]));
            ps.scale(T[12], T[12], T[12]);
            float[] fl = ClientBooks.flipValues(entry, partialTick);
            com.jetvalley.magiaclover.magic.SpellDef spell = null;
            if (player == Minecraft.getInstance().player) {
                spell = com.jetvalley.magiaclover.magic.ClientMagic.selected();
                if (ClientBooks.showOldSpell(entry, partialTick) && entry.oldSpell != null) {
                    spell = com.jetvalley.magiaclover.magic.Spells.get(entry.oldSpell);
                }
            }
            BookRenderer.render(ps, buffers, LightTexture.FULL_BRIGHT, entry.book, entry.leaves,
                    ClientBooks.openAmount(entry, partialTick), fl, ageInTicks, spell);
            if (entry.stow > 0) {
                // la funda sigue en su sitio, vacía, mientras el libro baja hacia ella
                ps.popPose();
                ps.pushPose();
                this.getParentModel().body.translateAndRotate(ps);
                ps.translate(-0.33f, 0.68f, 0.02f);
                ps.mulPose(Axis.YP.rotationDegrees(-90.0f));
                ps.mulPose(Axis.ZP.rotationDegrees(180.0f));
                ps.scale(0.5f, 0.5f, 0.5f);
                items.renderStatic(holsterStack(), ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY,
                        ps, buffers, player.level(), player.getId());
            }
        } else {
            ps.translate(-0.33f, 0.68f, 0.02f);
            ps.mulPose(Axis.YP.rotationDegrees(-90.0f));
            ps.mulPose(Axis.ZP.rotationDegrees(180.0f));
            ps.scale(0.5f, 0.5f, 0.5f);
            // libro dentro de la funda: se asoma por arriba
            ps.pushPose();
            ps.translate(0.0f, -0.02f, 0.0f);
            ps.scale(0.82f, 0.82f, 0.82f);
            items.renderStatic(entry.stack, ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY,
                    ps, buffers, player.level(), player.getId());
            ps.popPose();
            items.renderStatic(holsterStack(), ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY,
                    ps, buffers, player.level(), player.getId());
        }
        ps.popPose();
    }
}
