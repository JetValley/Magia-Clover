package com.jetvalley.magiaclover.network;

import com.jetvalley.magiaclover.client.ClientHooks;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

import java.util.function.Supplier;

/** Servidor a cliente: efectos de los jefes de Shinjuku (orbes, rayo, meteorito, destello, amanecer, anillos). */
public class ShinFxPacket {
    public static final int ORB = 0, BEAM = 1, METEOR = 2, FLASH = 3, DAWN = 4, DAWN_END = 5, RING = 6, AIMLINE = 7, ORBS = 8, CRESCENT = 9, AURA = 10, BURST = 11,
            CINE = 12, HSLASH = 13, SHAKE = 14;

    public final int kind;
    public final double x;
    public final double y;
    public final double z;
    public final float dx;
    public final float dy;
    public final float dz;
    public final float a;
    public final float b;
    public final int life;
    public final int extra;

    public ShinFxPacket(int kind, Vec3 pos, Vec3 dir, float a, float b, int life, int extra) {
        this.kind = kind;
        this.x = pos.x;
        this.y = pos.y;
        this.z = pos.z;
        this.dx = (float) dir.x;
        this.dy = (float) dir.y;
        this.dz = (float) dir.z;
        this.a = a;
        this.b = b;
        this.life = life;
        this.extra = extra;
    }

    public ShinFxPacket(FriendlyByteBuf buf) {
        this.kind = buf.readByte();
        this.x = buf.readDouble();
        this.y = buf.readDouble();
        this.z = buf.readDouble();
        this.dx = buf.readFloat();
        this.dy = buf.readFloat();
        this.dz = buf.readFloat();
        this.a = buf.readFloat();
        this.b = buf.readFloat();
        this.life = buf.readVarInt();
        this.extra = buf.readInt();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeByte(kind);
        buf.writeDouble(x);
        buf.writeDouble(y);
        buf.writeDouble(z);
        buf.writeFloat(dx);
        buf.writeFloat(dy);
        buf.writeFloat(dz);
        buf.writeFloat(a);
        buf.writeFloat(b);
        buf.writeVarInt(life);
        buf.writeInt(extra);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHooks.shinFx(this));
    }

    public static void send(ServerLevel level, Vec3 near, ShinFxPacket p) {
        ModNetwork.CHANNEL.send(PacketDistributor.NEAR.with(() ->
                new PacketDistributor.TargetPoint(near.x, near.y, near.z, 160, level.dimension())), p);
    }
}
