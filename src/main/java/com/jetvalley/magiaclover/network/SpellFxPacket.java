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

/** Servidor a cliente: efecto visual 3D de un hechizo normal (id, punto A, punto B, duración). */
public class SpellFxPacket {
    public final String id;
    public final double ax, ay, az, bx, by, bz;
    public final int life;
    public final int followId;

    public SpellFxPacket(String id, Vec3 a, Vec3 b, int life) {
        this(id, a, b, life, -1);
    }

    public SpellFxPacket(String id, Vec3 a, Vec3 b, int life, int followId) {
        this.followId = followId;
        this.id = id;
        this.ax = a.x;
        this.ay = a.y;
        this.az = a.z;
        this.bx = b.x;
        this.by = b.y;
        this.bz = b.z;
        this.life = life;
    }

    public SpellFxPacket(FriendlyByteBuf buf) {
        this.id = buf.readUtf(32);
        this.ax = buf.readDouble();
        this.ay = buf.readDouble();
        this.az = buf.readDouble();
        this.bx = buf.readDouble();
        this.by = buf.readDouble();
        this.bz = buf.readDouble();
        this.life = buf.readVarInt();
        this.followId = buf.readVarInt();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUtf(id, 32);
        buf.writeDouble(ax);
        buf.writeDouble(ay);
        buf.writeDouble(az);
        buf.writeDouble(bx);
        buf.writeDouble(by);
        buf.writeDouble(bz);
        buf.writeVarInt(life);
        buf.writeVarInt(followId);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHooks.spellFx(this));
    }

    /** Igual, pero el efecto sigue a una entidad (por ejemplo un enemigo marcado). */
    public static void sendFollow(ServerLevel level, String id, Vec3 a, Vec3 b, int life, int entityId) {
        ModNetwork.CHANNEL.send(PacketDistributor.NEAR.with(() -> new PacketDistributor.TargetPoint(
                a.x, a.y, a.z, 96, level.dimension())), new SpellFxPacket(id, a, b, life, entityId));
    }

    /** Envía el efecto a todos los jugadores cercanos. */
    public static void send(ServerLevel level, String id, Vec3 a, Vec3 b, int life) {
        ModNetwork.CHANNEL.send(PacketDistributor.NEAR.with(() -> new PacketDistributor.TargetPoint(
                a.x, a.y, a.z, 96, level.dimension())), new SpellFxPacket(id, a, b, life));
    }
}
