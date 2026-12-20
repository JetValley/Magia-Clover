package com.jetvalley.magiaclover.client.render;

import com.jetvalley.magiaclover.entity.BroomEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLivingEvent;

/** Pose del jugador sobre la escoba: sentado, de lado (Vanessa) o de pie (Yuno); inclina con la escoba. */
public final class BroomRider {
    private static boolean active;
    private static float savedBody;
    private static float savedBodyO;

    public static void pre(RenderLivingEvent.Pre<?, ?> event, AbstractClientPlayer pl, BroomEntity b) {
        float partial = event.getPartialTick();
        int idx = b.getPassengers().indexOf(pl);
        if (b.isCrow() && idx == 0 && b.mountAge(pl) >= 6) {
            event.setCanceled(true);
            return;
        }
        int mode = b.getPoseMode();
        if (idx == 1 && mode == BroomEntity.POSE_SIDE) {
            mode = BroomEntity.POSE_SIT;
        }
        float broomYaw = Mth.rotLerp(partial, b.yRotO, b.getYRot());
        float off = mode == BroomEntity.POSE_SIT ? 0f : 90f;
        if (b.isCrow()) {
            off = 0f;
        }
        savedBody = pl.yBodyRot;
        savedBodyO = pl.yBodyRotO;
        pl.yBodyRot = broomYaw + off;
        pl.yBodyRotO = broomYaw + off;
        active = true;

        PoseStack ps = event.getPoseStack();
        Vec3 rel = b.getPosition(partial).subtract(pl.getPosition(partial));
        float pitch = Mth.lerp(partial, b.xRotO, b.getXRot());
        ps.pushPose();
        ps.translate(rel.x, rel.y, rel.z);
        ps.mulPose(Axis.YP.rotationDegrees(-broomYaw));
        ps.mulPose(Axis.XP.rotationDegrees(pitch));
        ps.mulPose(Axis.YP.rotationDegrees(broomYaw));
        ps.translate(-rel.x, -rel.y, -rel.z);
    }

    public static void post(RenderLivingEvent.Post<?, ?> event) {
        if (!active || !(event.getEntity() instanceof AbstractClientPlayer pl)) {
            return;
        }
        pl.yBodyRot = savedBody;
        pl.yBodyRotO = savedBodyO;
        event.getPoseStack().popPose();
        active = false;
    }

    private BroomRider() {
    }
}
