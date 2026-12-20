package com.jetvalley.magiaclover.client;

import com.jetvalley.magiaclover.entity.BroomEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.world.entity.LivingEntity;

/** Lee las teclas del piloto de la escoba en el cliente. */
public final class BroomClient {
    public static void control(BroomEntity broom, LivingEntity pilot) {
        Options o = Minecraft.getInstance().options;
        float fwd = (o.keyUp.isDown() ? 1f : 0f) - (o.keyDown.isDown() ? 1f : 0f);
        float side = (o.keyLeft.isDown() ? 1f : 0f) - (o.keyRight.isDown() ? 1f : 0f);
        broom.drive(pilot, fwd, side, o.keyJump.isDown(), o.keySprint.isDown());
    }

    private BroomClient() {
    }
}
