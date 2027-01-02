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

/** Servidor a cliente: efectos de la Baraja del Bufón (dados, cartas, tragamonedas, tablero, fichas, carpa). */
public class GambitFxPacket {
    public static final int DIE = 0;
    public static final int JACKPOT = 1;
    public static final int DICE = 2;
    public static final int CARD = 3;
    public static final int SLOT = 4;
    public static final int BEAM = 5;
    public static final int BOARD = 6;
    public static final int BOARD_HOT = 7;
    public static final int CHIPS = 8;
    public static final int POOF = 9;
    public static final int FORM = 10;
    public static final int ULT = 11;
    public static final int HOUSE_DIE = 12;
    public static final int DROP_DIE = 13;
    public static final int GLOVES = 14;
    public static final int COINS = 15;
    public static final int TWIST = 16;
    /** La Casa Siempre Gana (arena): círculo que crece, mini título de evento, marcador de ronda, dados gigantes y eventos. */
    public static final int GROW = 17;
    public static final int EVENT = 18;
    public static final int ROUND = 19;
    public static final int GDIE = 20;
    public static final int CARD_DROP = 21;
    public static final int SHELL = 22;
    public static final int WARN = 23;
    public static final int ROLL = 24;
    public static final int TILES = 25;
    public static final int PILLAR = 26;
    public static final int BOMB = 27;
    public static final int SHOCK = 28;
    public static final int SLOT_BIG = 29;
    /** Show de luces antes de revelar un evento: pos = dado en reposo, a = ticks hasta la revelación, extra = cara. */
    public static final int SPOT = 30;
    /** Casino Carmesí: sectores peligrosos de la ruleta del suelo. a = sin uso, b = ticks de aviso, extra = color cantado (1 rojo, 0 negro). */
    public static final int WHEEL = 31;
    /** Dragón de Tormenta Marina (libro de Agua): pos = centro en el suelo, life = duración en ticks. */
    public static final int DRAGON = 32;
    /** Libro de Agua (efectos 3D con corriente). Lanza: pos = origen, dir = vector hasta el destino, life = vuelo. */
    public static final int WATER_LANCE = 33;
    /** Esfera acuática: extra = id de entidad, a = radio. */
    public static final int WATER_SPHERE = 34;
    /** Ola rompiente: pos = inicio en el suelo, dir = avance, a = semiancho, b = velocidad por tick. */
    public static final int WATER_WAVE = 35;
    /** Escudo de rocío: pos = centro en el suelo, a = radio. */
    public static final int WATER_DOME = 36;
    /** Remolino: pos = centro en el suelo, a = radio base, b = altura. */
    public static final int WATER_WHIRL = 37;
    /** Salpicadura: extra 0 = corona, 1 = reaparición en columna de agua. a = radio. */
    public static final int WATER_SPLASH = 38;
    /** Cabeza del dragón de la ultimate, una por tick: extra = id, dir = hacia dónde mira, a = fase, b = escala, life = -1 al terminar. */
    public static final int WATER_HEAD = 39;
    /** Explosión de la ultimate: pos = centro en el suelo, a = radio de la cúpula, life = duración de la lluvia. */
    public static final int WATER_BLAST = 40;
    /** Aura de corrientes alrededor de una entidad: extra = id de entidad. */
    public static final int WATER_AURA = 41;
    /** Marea, Aliento del Dragón: extra = id de entidad (sigue su mirada), life = ticks. Con extra 0 es un rayo fijo: pos = origen, dir = vector hasta el final. */
    public static final int TIDE_BREATH = 42;
    /** Marea, esfera que se mueve: una por tick. extra = id, a = radio, life = -1 al terminar. */
    public static final int TIDE_ORB = 43;
    /** Marea, corona de gotas orbitando: extra = id de entidad, life = ticks. */
    public static final int TIDE_CROWN = 44;
    /** Marea, escamas de cristal alrededor de una entidad: extra = id de entidad, life = ticks. */
    public static final int TIDE_SCALES = 45;
    /** Hidra: cuerpo y lago. pos = centro en el suelo, a = fase, life = -1 al terminar. extra = id. */
    public static final int HYDRA_BODY = 46;
    /** Hidra: una cabeza por tick. extra = (id de hidra << 5) | índice, dir = hacia dónde mira, a = banderas, b = escala, life = -1 la retira. */
    public static final int HYDRA_HEAD = 47;
    /** Hidra: rayo de una cabeza de aliento. extra = id de rayo, pos = origen, dir = vector hasta el final, life = ticks que sigue vivo. */
    public static final int HYDRA_BEAM = 48;
    /** Hidra: muro de agua que se expande en círculo. pos = centro, a = velocidad por tick, b = altura, life = ticks, extra = radio inicial x10. */
    public static final int HYDRA_SHOCK = 49;
    /** Hidra: estallido final. pos = centro, a = radio de la cúpula, b = radio del tsunami, life = duración de la lluvia. */
    public static final int HYDRA_BLAST = 50;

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

    public GambitFxPacket(int kind, Vec3 pos, Vec3 dir, float a, float b, int life, int extra) {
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

    public GambitFxPacket(FriendlyByteBuf buf) {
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
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHooks.gambitFx(this));
    }

    public static void send(ServerLevel level, Vec3 near, GambitFxPacket p) {
        ModNetwork.CHANNEL.send(PacketDistributor.NEAR.with(() ->
                new PacketDistributor.TargetPoint(near.x, near.y, near.z, 160, level.dimension())), p);
    }
}
