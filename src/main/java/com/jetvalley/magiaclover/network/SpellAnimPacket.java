package com.jetvalley.magiaclover.network;

import com.jetvalley.magiaclover.client.ClientHooks;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

import java.util.function.Supplier;

/** Servidor a cliente: animación corporal del jugador al lanzar un hechizo. */
public class SpellAnimPacket {
    public final int entityId;
    public final String anim;

    public SpellAnimPacket(int entityId, String anim) {
        this.entityId = entityId;
        this.anim = anim;
    }

    public SpellAnimPacket(FriendlyByteBuf buf) {
        this(buf.readVarInt(), buf.readUtf(32));
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(entityId);
        buf.writeUtf(anim, 32);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHooks.anim(this));
    }

    public static void send(ServerPlayer player, String anim) {
        ModNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player), new SpellAnimPacket(player.getId(), anim));
    }
}
