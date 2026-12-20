package com.jetvalley.magiaclover.network;

import com.jetvalley.magiaclover.client.ClientHooks;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Servidor a cliente: nace el girasol gigante (base, objetivo y hacia dónde mira el lanzador). */
public class SunflowerFxPacket {
    public final double bx, by, bz, ax, ay, az;
    public final float fx, fz;

    public SunflowerFxPacket(double bx, double by, double bz, double ax, double ay, double az, float fx, float fz) {
        this.bx = bx;
        this.by = by;
        this.bz = bz;
        this.ax = ax;
        this.ay = ay;
        this.az = az;
        this.fx = fx;
        this.fz = fz;
    }

    public SunflowerFxPacket(FriendlyByteBuf b) {
        this(b.readDouble(), b.readDouble(), b.readDouble(), b.readDouble(), b.readDouble(), b.readDouble(),
                b.readFloat(), b.readFloat());
    }

    public void encode(FriendlyByteBuf b) {
        b.writeDouble(bx);
        b.writeDouble(by);
        b.writeDouble(bz);
        b.writeDouble(ax);
        b.writeDouble(ay);
        b.writeDouble(az);
        b.writeFloat(fx);
        b.writeFloat(fz);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHooks.sunflower(this));
    }
}
