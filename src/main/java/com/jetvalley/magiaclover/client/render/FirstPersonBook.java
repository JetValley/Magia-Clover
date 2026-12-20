package com.jetvalley.magiaclover.client.render;

import com.jetvalley.magiaclover.client.ClientBooks;
import com.jetvalley.magiaclover.magic.BookVisuals;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.jetvalley.magiaclover.magic.ClientMagic;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraftforge.client.event.RenderHandEvent;

/** En primera persona no se ve el cuerpo, así que el grimorio desenfundado flota en el costado de la pantalla. */
public final class FirstPersonBook {
    static float BOOK_YAW = -90.0f;
    public static void render(RenderHandEvent event) {
        if (event.getHand() != InteractionHand.MAIN_HAND) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !mc.options.getCameraType().isFirstPerson()) {
            return;
        }
        ClientBooks.Entry entry = ClientBooks.get(mc.player.getUUID());
        if (entry == null || (entry.state != BookVisuals.DRAWN && entry.stow <= 0) || entry.stack.isEmpty()) {
            return;
        }
        float time = mc.player.tickCount + event.getPartialTick();
        float rise = entry.stow > 0 ? Mth.clamp((entry.stow - event.getPartialTick()) / ClientBooks.STOW_TICKS, 0.0f, 1.0f)
                : Mth.clamp((entry.age + event.getPartialTick()) / 10.0f, 0.0f, 1.0f);
        rise = rise * rise * (3.0f - 2.0f * rise);
        PoseStack ps = event.getPoseStack();
        ps.pushPose();
        float[] T = com.jetvalley.magiaclover.magic.DebugTune.V;
        ps.translate(Mth.lerp(rise, T[1] + 0.32f, T[1]), Mth.lerp(rise, T[2] - 0.45f, T[2]) + Mth.sin(time * 0.08f) * 0.02f, T[3]);
        ps.mulPose(Axis.XP.rotationDegrees(T[7]));
        ps.mulPose(Axis.ZP.rotationDegrees(T[8]));
        ps.mulPose(Axis.YP.rotationDegrees(T[0] + Mth.sin(time * 0.05f) * 3.0f));
        ps.scale(T[4], T[4], T[4]);
        float pt = event.getPartialTick();
        float[] fl = ClientBooks.flipValues(entry, pt);
        com.jetvalley.magiaclover.magic.SpellDef spell = ClientMagic.selected();
        if (ClientBooks.showOldSpell(entry, pt) && entry.oldSpell != null) {
            com.jetvalley.magiaclover.magic.SpellDef old = com.jetvalley.magiaclover.magic.Spells.get(entry.oldSpell);
            if (old != null) {
                spell = old;
            }
        }
        BookRenderer.render(ps, event.getMultiBufferSource(), LightTexture.FULL_BRIGHT, entry.book, entry.leaves,
                ClientBooks.openAmount(entry, pt), fl, time, spell);
        ps.popPose();
    }

    private FirstPersonBook() {
    }
}
