package com.jetvalley.magiaclover.magic;

import net.minecraft.network.chat.Component;

public enum BookType {
    PLANTAS(1, "plantas", 0x4CAF50),
    CUERVOS(2, "cuervos", 0x9C6BFF),
    GODSPEED(3, "godspeed", 0x3CC8FF),
    REY_MALDITO(4, "rey_maldito", 0xD62828),
    BARAJA(5, "baraja", 0xE0283C),
    AGUA(6, "agua", 0x2E8BFF),
    /** Evolución permanente del Agua: solo se consigue con el rito de Ilhara, nunca en el altar ni con magos. */
    MAREA(7, "marea", 0x4DE8FF);

    /** Libros que ya se pueden obtener en el altar (el Rey Maldito está en desarrollo: por ahora solo con /magiaclover dar). */
    public boolean atAltar() {
        return this != MAREA;
    }

    public final int id;
    public final String key;
    public final int color;

    BookType(int id, String key, int color) {
        this.id = id;
        this.key = key;
        this.color = color;
    }

    public Component displayName() {
        return Component.translatable("book.magiaclover." + key);
    }

    public static BookType byId(int id) {
        for (BookType type : values()) {
            if (type.id == id) {
                return type;
            }
        }
        return null;
    }
}
