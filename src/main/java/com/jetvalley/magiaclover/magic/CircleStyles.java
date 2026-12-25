package com.jetvalley.magiaclover.magic;

import com.jetvalley.magiaclover.network.CircleFxPacket;
import com.jetvalley.magiaclover.network.ModNetwork;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;

import java.util.Map;

/** Qué círculos mágicos dibuja cada hechizo al lanzarse. */
public final class CircleStyles {
    private static final Map<String, Integer> STYLE = Map.ofEntries(
            Map.entry("canon_flor", CircleFxPacket.TUNNEL),
            Map.entry("latigo_vides", CircleFxPacket.FRONT),
            Map.entry("dionea_voraz", CircleFxPacket.GROUND),
            Map.entry("poste_flores", CircleFxPacket.GROUND),
            Map.entry("cortina_flores", CircleFxPacket.GROUND),
            Map.entry("cesta_flores", CircleFxPacket.GROUND),
            Map.entry("tunica_princesa", CircleFxPacket.GROUND),
            Map.entry("plumas_afiladas", CircleFxPacket.TUNNEL),
            Map.entry("ojo_cuervo", CircleFxPacket.FRONT),
            Map.entry("bandada_fugaz", CircleFxPacket.TUNNEL),
            Map.entry("peste_negra", CircleFxPacket.GROUND),
            Map.entry("remedio_doctor", CircleFxPacket.GROUND),
            Map.entry("torbellino_cuervos", CircleFxPacket.GROUND),
            Map.entry("doctor_cuervo", CircleFxPacket.GROUND),
            Map.entry("estampida_relampago", CircleFxPacket.TUNNEL),
            Map.entry("rayo_cinetico", CircleFxPacket.FRONT),
            Map.entry("mil_golpes", CircleFxPacket.FRONT),
            Map.entry("camara_lenta", CircleFxPacket.GROUND),
            Map.entry("estela_electrica", CircleFxPacket.GROUND),
            Map.entry("agarre_downslam", CircleFxPacket.FRONT),
            Map.entry("fuerza_velocidad", CircleFxPacket.GROUND),
            Map.entry("baraja_dados", CircleFxPacket.FRONT),
            Map.entry("baraja_poker", CircleFxPacket.GROUND),
            Map.entry("baraja_slot", CircleFxPacket.FRONT),
            Map.entry("baraja_ruleta", CircleFxPacket.GROUND),
            Map.entry("baraja_truco", CircleFxPacket.FRONT),
            Map.entry("baraja_doble", CircleFxPacket.GROUND),
            Map.entry("forma_comodin", CircleFxPacket.GROUND));

    private static final java.util.Set<String> FOLLOW = java.util.Set.of("torbellino_cuervos", "remedio_doctor",
            "tunica_princesa", "doctor_cuervo", "cortina_flores", "poste_flores", "camara_lenta", "estela_electrica", "fuerza_velocidad", "baraja_doble", "forma_comodin");

    public static void send(ServerPlayer player, SpellDef def) {
        int style = def.book == BookType.REY_MALDITO ? CircleFxPacket.BEHIND
                : def.kind == SpellKind.ULTIMATE ? CircleFxPacket.ULTIMATE
                : STYLE.getOrDefault(def.id, CircleFxPacket.FRONT);
        Vec3 look = player.getLookAngle();
        ModNetwork.CHANNEL.send(PacketDistributor.NEAR.with(() -> new PacketDistributor.TargetPoint(
                        player.getX(), player.getY(), player.getZ(), 80, player.level().dimension())),
                new CircleFxPacket(def.book.id, style, player.getX(), player.getY(), player.getZ(),
                        player.getEyeHeight(), (float) look.x, (float) look.y, (float) look.z, FOLLOW.contains(def.id)));
    }

    private CircleStyles() {
    }
}
