package com.jetvalley.magiaclover.client;

import com.jetvalley.magiaclover.item.GrimoireItem;
import com.jetvalley.magiaclover.magic.BookType;
import com.jetvalley.magiaclover.network.PublicBookPacket;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Grimorios visibles de los jugadores que veo (los míos y los de los demás). */
public final class ClientBooks {
    public static final class Entry {
        public final int book;
        public final int leaves;
        public final int state;
        public final ItemStack stack;
        /** Ticks restantes de la animación de guardar el libro (cierra, baja a la cadera y entra en la funda). */
        public int stow;
        /** Ticks desde que cambió de estado (para animar la salida de la funda). */
        public int age;
        /** Apertura del libro (0 a 1) y su valor anterior, para interpolar. */
        public float open;
        public float openPrev;
        /** Hojeo al cambiar de hechizo: ticks restantes y hechizo mostrado antes del cambio. */
        public int flipTicks;
        public String oldSpell;

        Entry(int book, int leaves, int state) {
            this.book = book;
            this.leaves = leaves;
            this.state = state;
            BookType type = BookType.byId(book);
            this.stack = type == null ? ItemStack.EMPTY : GrimoireItem.make(type, leaves);
        }
    }

    private static final Map<UUID, Entry> BOOKS = new HashMap<>();

    public static void set(PublicBookPacket packet) {
        if (packet.state == 0 || packet.book == 0) {
            BOOKS.remove(packet.player);
        } else {
            Entry old = BOOKS.get(packet.player);
            Entry e = new Entry(packet.book, packet.leaves, packet.state);
            if (old != null && old.state == com.jetvalley.magiaclover.magic.BookVisuals.DRAWN
                    && packet.state == com.jetvalley.magiaclover.magic.BookVisuals.SHEATHED && old.book == packet.book) {
                e.stow = STOW_TICKS;
                e.open = old.open;
                e.openPrev = old.open;
            }
            BOOKS.put(packet.player, e);
        }
    }

    public static Entry get(UUID id) {
        return BOOKS.get(id);
    }

    public static void tick() {
        for (Entry e : BOOKS.values()) {
            e.age++;
            if (e.stow > 0) {
                e.stow--;
            }
            e.openPrev = e.open;
            float target = e.state == com.jetvalley.magiaclover.magic.BookVisuals.DRAWN && e.age > 6 ? 1.0f : 0.0f;
            e.open += Math.max(-0.12f, Math.min(0.08f, target - e.open));
            if (e.flipTicks > 0) {
                e.flipTicks--;
            }
        }
    }

    public static final int FLIP_TICKS = 26;
    public static final int STOW_TICKS = 16;

    public static void startFlip(UUID id, String oldSpell) {
        Entry e = BOOKS.get(id);
        if (e != null) {
            e.flipTicks = FLIP_TICKS;
            e.oldSpell = oldSpell;
        }
    }

    public static float openAmount(Entry e, float partial) {
        float o = e.openPrev + (e.open - e.openPrev) * partial;
        return o * o * (3 - 2 * o);
    }

    /** Posición de cada hoja. Las hojas se van pasando en cascada, como si el libro buscara la página solo. */
    public static float[] flipValues(Entry e, float partial) {
        float[] out = new float[com.jetvalley.magiaclover.client.render.GrimoireBookModel.SHEETS];
        if (e.flipTicks <= 0) {
            return out; // todas escondidas en la pila izquierda
        }
        float t = 1.0f - (e.flipTicks - partial) / FLIP_TICKS;
        t = Math.max(0, Math.min(1, t));
        float delay = 0.075f;
        float dur = 1.0f - delay * (com.jetvalley.magiaclover.client.render.GrimoireBookModel.SHEETS - 1);
        for (int i = 0; i < out.length; i++) {
            float p = (t - i * delay) / dur;
            p = Math.max(0, Math.min(1, p));
            // curva suave: arranca lento, pasa rápido, frena al caer
            float eased = p * p * (3 - 2 * p);
            out[i] = 1.0f - eased;
        }
        return out;
    }

    public static boolean showOldSpell(Entry e, float partial) {
        if (e.flipTicks <= 0) {
            return false;
        }
        float t = 1.0f - (e.flipTicks - partial) / FLIP_TICKS;
        return t < 0.5f;
    }

    public static void clear() {
        BOOKS.clear();
    }

    private ClientBooks() {
    }
}
