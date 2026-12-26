package com.jetvalley.magiaclover.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

import java.util.function.Supplier;

/**
 * Servidor a cliente: estado de una mesa del casino (blackjack, ruleta, tragamonedas) para la pantalla del jugador.
 * open = true abre la pantalla; false solo la actualiza.
 */
public class CasinoStatePacket {
    public final boolean open;
    public final int game, dealer, phase, chips, goal, zone, bet, minBet, maxBet, flags, delta, result;
    public final int[] a, b;
    public final String msg;

    public CasinoStatePacket(boolean open, int game, int dealer, int phase, int chips, int goal, int zone, int bet, int minBet, int maxBet, int flags,
                             int[] a, int[] b, String msg, int delta, int result) {
        this.open = open;
        this.game = game;
        this.dealer = dealer;
        this.phase = phase;
        this.chips = chips;
        this.goal = goal;
        this.zone = zone;
        this.bet = bet;
        this.minBet = minBet;
        this.maxBet = maxBet;
        this.flags = flags;
        this.a = a;
        this.b = b;
        this.msg = msg;
        this.delta = delta;
        this.result = result;
    }

    public CasinoStatePacket(FriendlyByteBuf buf) {
        open = buf.readBoolean();
        game = buf.readByte();
        dealer = buf.readVarInt();
        phase = buf.readByte();
        chips = buf.readVarInt();
        goal = buf.readVarInt();
        zone = buf.readByte();
        bet = buf.readVarInt();
        minBet = buf.readVarInt();
        maxBet = buf.readVarInt();
        flags = buf.readVarInt();
        a = buf.readVarIntArray();
        b = buf.readVarIntArray();
        msg = buf.readUtf(200);
        delta = buf.readInt();
        result = buf.readByte();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeBoolean(open);
        buf.writeByte(game);
        buf.writeVarInt(dealer);
        buf.writeByte(phase);
        buf.writeVarInt(chips);
        buf.writeVarInt(goal);
        buf.writeByte(zone);
        buf.writeVarInt(bet);
        buf.writeVarInt(minBet);
        buf.writeVarInt(maxBet);
        buf.writeVarInt(flags);
        buf.writeVarIntArray(a);
        buf.writeVarIntArray(b);
        buf.writeUtf(msg, 200);
        buf.writeInt(delta);
        buf.writeByte(result);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.jetvalley.magiaclover.client.ClientHooks.casinoState(this));
    }

    public void sendTo(ServerPlayer sp) {
        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp), this);
    }
}
