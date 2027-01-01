package com.jetvalley.magiaclover.network;

import com.jetvalley.magiaclover.MagiaClover;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

public final class ModNetwork {
    private static final String PROTOCOL = "15";

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(MagiaClover.MODID, "main"),
            () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    public static void register() {
        int id = 0;
        CHANNEL.messageBuilder(SyncPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .decoder(buf -> new SyncPacket(buf))
                .encoder((msg, buf) -> msg.encode(buf))
                .consumerMainThread((msg, ctx) -> msg.handle(ctx))
                .add();
        CHANNEL.messageBuilder(CastPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .decoder(buf -> new CastPacket(buf))
                .encoder((msg, buf) -> msg.encode(buf))
                .consumerMainThread((msg, ctx) -> msg.handle(ctx))
                .add();
        CHANNEL.messageBuilder(DrawPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .decoder(buf -> new DrawPacket(buf))
                .encoder((msg, buf) -> msg.encode(buf))
                .consumerMainThread((msg, ctx) -> msg.handle(ctx))
                .add();
        CHANNEL.messageBuilder(UnlockPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .decoder(buf -> new UnlockPacket(buf))
                .encoder((msg, buf) -> msg.encode(buf))
                .consumerMainThread((msg, ctx) -> msg.handle(ctx))
                .add();
        CHANNEL.messageBuilder(AltarAnimPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .decoder(buf -> new AltarAnimPacket(buf))
                .encoder((msg, buf) -> msg.encode(buf))
                .consumerMainThread((msg, ctx) -> msg.handle(ctx))
                .add();
        CHANNEL.messageBuilder(PublicBookPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .decoder(buf -> new PublicBookPacket(buf))
                .encoder((msg, buf) -> msg.encode(buf))
                .consumerMainThread((msg, ctx) -> msg.handle(ctx))
                .add();
        CHANNEL.messageBuilder(CircleFxPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .decoder(buf -> new CircleFxPacket(buf))
                .encoder((msg, buf) -> msg.encode(buf))
                .consumerMainThread((msg, ctx) -> msg.handle(ctx))
                .add();
        CHANNEL.messageBuilder(SunflowerFxPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .decoder(buf -> new SunflowerFxPacket(buf))
                .encoder((msg, buf) -> msg.encode(buf))
                .consumerMainThread((msg, ctx) -> msg.handle(ctx))
                .add();
        CHANNEL.messageBuilder(SunflowerAimPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .decoder(buf -> new SunflowerAimPacket(buf))
                .encoder((msg, buf) -> msg.encode(buf))
                .consumerMainThread((msg, ctx) -> msg.handle(ctx))
                .add();
        CHANNEL.messageBuilder(SpellAnimPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .decoder(buf -> new SpellAnimPacket(buf))
                .encoder((msg, buf) -> msg.encode(buf))
                .consumerMainThread((msg, ctx) -> msg.handle(ctx))
                .add();
        CHANNEL.messageBuilder(SpellFxPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .decoder(buf -> new SpellFxPacket(buf))
                .encoder((msg, buf) -> msg.encode(buf))
                .consumerMainThread((msg, ctx) -> msg.handle(ctx))
                .add();
        CHANNEL.messageBuilder(PartySyncPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .decoder(buf -> new PartySyncPacket(buf))
                .encoder((msg, buf) -> msg.encode(buf))
                .consumerMainThread((msg, ctx) -> msg.handle(ctx))
                .add();
        CHANNEL.messageBuilder(TowerSyncPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .decoder(buf -> new TowerSyncPacket(buf))
                .encoder((msg, buf) -> msg.encode(buf))
                .consumerMainThread((msg, ctx) -> msg.handle(ctx))
                .add();
        CHANNEL.messageBuilder(HoldPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .decoder(buf -> new HoldPacket(buf))
                .encoder((msg, buf) -> msg.encode(buf))
                .consumerMainThread((msg, ctx) -> msg.handle(ctx))
                .add();
        CHANNEL.messageBuilder(BroomActionPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .decoder(buf -> new BroomActionPacket(buf))
                .encoder((msg, buf) -> msg.encode(buf))
                .consumerMainThread((msg, ctx) -> msg.handle(ctx))
                .add();
        CHANNEL.messageBuilder(KingFxPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .decoder(buf -> new KingFxPacket(buf))
                .encoder((msg, buf) -> msg.encode(buf))
                .consumerMainThread((msg, ctx) -> msg.handle(ctx))
                .add();
        CHANNEL.messageBuilder(GambitFxPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .decoder(buf -> new GambitFxPacket(buf))
                .encoder((msg, buf) -> msg.encode(buf))
                .consumerMainThread((msg, ctx) -> msg.handle(ctx))
                .add();
        CHANNEL.messageBuilder(ShinFxPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .decoder(buf -> new ShinFxPacket(buf))
                .encoder((msg, buf) -> msg.encode(buf))
                .consumerMainThread((msg, ctx) -> msg.handle(ctx))
                .add();
        CHANNEL.messageBuilder(KingFormPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .decoder(buf -> new KingFormPacket(buf))
                .encoder((msg, buf) -> msg.encode(buf))
                .consumerMainThread((msg, ctx) -> msg.handle(ctx))
                .add();
        CHANNEL.messageBuilder(CompassPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .decoder(buf -> new CompassPacket(buf))
                .encoder((msg, buf) -> msg.encode(buf))
                .consumerMainThread((msg, ctx) -> msg.handle(ctx))
                .add();
        CHANNEL.messageBuilder(CasinoStatePacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .decoder(buf -> new CasinoStatePacket(buf))
                .encoder((msg, buf) -> msg.encode(buf))
                .consumerMainThread((msg, ctx) -> msg.handle(ctx))
                .add();
        CHANNEL.messageBuilder(CasinoHudPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .decoder(buf -> new CasinoHudPacket(buf))
                .encoder((msg, buf) -> msg.encode(buf))
                .consumerMainThread((msg, ctx) -> msg.handle(ctx))
                .add();
        CHANNEL.messageBuilder(CasinoActionPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .decoder(buf -> new CasinoActionPacket(buf))
                .encoder((msg, buf) -> msg.encode(buf))
                .consumerMainThread((msg, ctx) -> msg.handle(ctx))
                .add();
        CHANNEL.messageBuilder(DialoguePacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .decoder(buf -> new DialoguePacket(buf))
                .encoder((msg, buf) -> msg.encode(buf))
                .consumerMainThread((msg, ctx) -> msg.handle(ctx))
                .add();
        CHANNEL.messageBuilder(CameraPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .decoder(buf -> new CameraPacket(buf))
                .encoder((msg, buf) -> msg.encode(buf))
                .consumerMainThread((msg, ctx) -> msg.handle(ctx))
                .add();
        CHANNEL.messageBuilder(DialogueDonePacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .decoder(buf -> new DialogueDonePacket(buf))
                .encoder((msg, buf) -> msg.encode(buf))
                .consumerMainThread((msg, ctx) -> msg.handle(ctx))
                .add();
    }

    private ModNetwork() {
    }
}
