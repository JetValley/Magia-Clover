package com.jetvalley.magiaclover.magic;

import com.jetvalley.magiaclover.entity.BroomEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * Cosméticos de la escoba: estilos (modelos completos) y estelas. Solo se consiguen en la tienda de la Escobera
 * (nunca como drop). Cada comprador los guarda de forma permanente en su {@link PlayerMagic}.
 */
public final class BroomCosmetics {
    public static final int STYLE = 0;
    public static final int TRAIL = 1;

    public record Entry(String key, String name, String desc, int price, int color) {
    }

    /** Estilos: el 0 es la escoba del grimorio (la de siempre). */
    public static final Entry[] STYLES = {
            new Entry("clasica", "Del grimorio", "La escoba de siempre, con los detalles de tu libro.", 0, 0xC8A06A),
            new Entry("rosa", "Algodón de Azúcar", "Mango rosa con corazones, lazos y paja de nube.", 24, 0xFF8FC4),
            new Entry("moto", "Corcel de Maná", "Escoba motera: chasis, manubrio, aros de maná y escapes.", 32, 0x38E8FF),
            new Entry("osario", "Osario", "Mango de hueso con calaveras y una llama espectral verde.", 28, 0xB6F5C0),
            new Entry("cristal", "Escarcha de Cristal", "Cristales de hielo alrededor de un mango de zafiro.", 30, 0x9BE3FF),
            new Entry("realeza", "Realeza Dorada", "Oro, gemas y una corona de plumas en la punta.", 36, 0xFFD34D)};

    /** Estelas: la 0 son las partículas propias del grimorio. */
    public static final Entry[] TRAILS = {
            new Entry("libro", "Del grimorio", "Las partículas propias de tu libro.", 0, 0xC8A06A),
            new Entry("corazones", "Corazones", "Corazones rosas y destellos dulces.", 14, 0xFF5FA2),
            new Entry("estrellas", "Estrellas", "Una cola de estrellitas doradas.", 16, 0xFFE27A),
            new Entry("almas", "Llama de almas", "Fuego azul de las almas que no descansan.", 18, 0x57E4FF),
            new Entry("arcoiris", "Arcoíris", "Una cinta de colores que cambia con el tiempo.", 20, 0xFF9AE8),
            new Entry("notas", "Notas musicales", "Notas que cantan a tu paso.", 14, 0xB6E36B),
            new Entry("escarcha", "Escarcha", "Copos de nieve y aire helado.", 16, 0xCFF3FF)};

    private BroomCosmetics() {
    }

    public static Entry[] list(int kind) {
        return kind == STYLE ? STYLES : TRAILS;
    }

    public static boolean owns(PlayerMagic m, int kind, int id) {
        if (id <= 0) {
            return id == 0;
        }
        int mask = kind == STYLE ? m.cosStyles : m.cosTrails;
        return (mask & (1 << id)) != 0;
    }

    public static int selected(PlayerMagic m, int kind) {
        return kind == STYLE ? m.broomStyle : m.broomTrail;
    }

    /** Desbloquea un cosmético (lo llama el pergamino). Devuelve false si ya lo tenía. */
    public static boolean unlock(ServerPlayer sp, int kind, int id) {
        PlayerMagic m = MagicCapability.of(sp);
        if (id <= 0 || id >= list(kind).length || owns(m, kind, id)) {
            return false;
        }
        if (kind == STYLE) {
            m.cosStyles |= 1 << id;
        } else {
            m.cosTrails |= 1 << id;
        }
        choose(m, kind, id);
        applyToBroom(sp, m);
        MagicManager.sync(sp);
        return true;
    }

    private static void choose(PlayerMagic m, int kind, int id) {
        if (kind == STYLE) {
            m.broomStyle = id;
        } else {
            m.broomTrail = id;
        }
    }

    /** Elegir lo que lleva la escoba (el cliente lo pide desde el guardarropa). */
    public static void select(ServerPlayer sp, int kind, int id) {
        PlayerMagic m = MagicCapability.of(sp);
        if (id < 0 || id >= list(kind).length || !owns(m, kind, id)) {
            return;
        }
        choose(m, kind, id);
        applyToBroom(sp, m);
        MagicManager.sync(sp);
        sp.displayClientMessage(Component.literal((kind == STYLE ? "Escoba: " : "Estela: ") + list(kind)[id].name()).withStyle(ChatFormatting.LIGHT_PURPLE), true);
    }

    private static void applyToBroom(ServerPlayer sp, PlayerMagic m) {
        if (sp.getVehicle() instanceof BroomEntity b && b.pilot() == sp) {
            b.setStyle(m.broomStyle);
            b.setTrail(m.broomTrail);
        }
    }

}
