package com.jetvalley.magiaclover.magic;

import net.minecraft.network.chat.Component;

public enum BookType {
    PLANTAS(1, "plantas", 0x4CAF50),
    CUERVOS(2, "cuervos", 0x9C6BFF),
    GODSPEED(3, "godspeed", 0x3CC8FF);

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
