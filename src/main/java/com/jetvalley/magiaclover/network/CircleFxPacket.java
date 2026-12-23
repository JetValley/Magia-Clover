package com.jetvalley.magiaclover.network;

import com.jetvalley.magiaclover.client.ClientHooks;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Servidor a cliente: dibuja los círculos mágicos de un hechizo recién lanzado. */
public class CircleFxPacket {
    public static final int FRONT = 0;
    public static final int TUNNEL = 1;
    public static final int GROUND = 2;
    public static final int ULTIMATE = 3;
    /** Círculo breve a la espalda del lanzador (Rey Maldito): anuncia el hechizo. */
    public static final int BEHIND = 4;

    public final int book;
    public final int style;
    public final double x;
    public final double y;
    public final double z;
    public final float eyeHeight;
    public final float lx;
    public final float ly;
    public final float lz;
    public final boolean follow;

    public CircleFxPacket(int book, int style, double x, double y, double z, float eyeHeight, float lx, float ly, float lz) {
        this(book, style, x, y, z, eyeHeight, lx, ly, lz, false);
    }

    public CircleFxPacket(int book, int style, double x, double y, double z, float eyeHeight, float lx, float ly, float lz, boolean follow) {
        this.follow = follow;
        this.book = book;
        this.style = style;
        this.x = x;
        this.y = y;
        this.z = z;
        this.eyeHeight = eyeHeight;
        this.lx = lx;
        this.ly = ly;
        this.lz = lz;
    }

    public CircleFxPacket(FriendlyByteBuf buf) {
        this(buf.readVarInt(), buf.readVarInt(), buf.readDouble(), buf.readDouble(), buf.readDouble(),
                buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readBoolean());
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(book);
        buf.writeVarInt(style);
        buf.writeDouble(x);
        buf.writeDouble(y);
        buf.writeDouble(z);
        buf.writeFloat(eyeHeight);
        buf.writeFloat(lx);
        buf.writeFloat(ly);
        buf.writeFloat(lz);
        buf.writeBoolean(follow);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHooks.circles(this));
    }
}
