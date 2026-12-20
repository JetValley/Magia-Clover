package com.jetvalley.magiaclover.network;

import com.jetvalley.magiaclover.client.ClientHooks;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Servidor a cliente: hacia dónde apunta el lanzador mientras carga el Girasol (lock = se fija el objetivo). */
public class SunflowerAimPacket {
    public final double bx, by, bz, ax, ay, az;
    public final boolean lock;

    public SunflowerAimPacket(double bx, double by, double bz, double ax, double ay, double az, boolean lock) {
        this.bx = bx;
        this.by = by;
        this.bz = bz;
        this.ax = ax;
        this.ay = ay;
        this.az = az;
        this.lock = lock;
    }

    public SunflowerAimPacket(FriendlyByteBuf b) {
        this(b.readDouble(), b.readDouble(), b.readDouble(), b.readDouble(), b.readDouble(), b.readDouble(), b.readBoolean());
    }

    public void encode(FriendlyByteBuf b) {
        b.writeDouble(bx);
        b.writeDouble(by);
        b.writeDouble(bz);
        b.writeDouble(ax);
        b.writeDouble(ay);
        b.writeDouble(az);
        b.writeBoolean(lock);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHooks.sunflowerAim(this));
    }
}
