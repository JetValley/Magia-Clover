package com.jetvalley.magiaclover.magic;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;

import java.util.LinkedHashSet;
import java.util.Set;

public class PlayerMagic {
    /** Grimorio sacado y abierto (no se guarda: al entrar vuelve a la funda). */
    public boolean drawn;
    /** Carga mantenida de R en este lanzamiento (0..1), no se guarda. */
    public float charge;
    public int book;
    public int leaves;
    public int level = 1;
    public int xp;
    public float mana;
    public float secretProgress;
    public float ultCharge;
    public final Set<String> unlocked = new LinkedHashSet<>();

    public boolean hasBook() {
        return book != 0;
    }

    public BookType bookType() {
        return BookType.byId(book);
    }

    public int maxMana() {
        return 100 + 10 * (level - 1);
    }

    public int xpNeeded() {
        return 20 * level;
    }

    public int spentPoints() {
        int spent = 0;
        for (String id : unlocked) {
            SpellDef def = Spells.get(id);
            if (def != null) {
                spent += def.pointCost;
            }
        }
        return spent;
    }

    public int points() {
        return level - spentPoints();
    }

    public void reset() {
        book = 0;
        leaves = 0;
        level = 1;
        xp = 0;
        mana = 0;
        secretProgress = 0;
        ultCharge = 0;
        unlocked.clear();
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("book", book);
        tag.putInt("leaves", leaves);
        tag.putInt("level", level);
        tag.putInt("xp", xp);
        tag.putFloat("mana", mana);
        tag.putFloat("secret", secretProgress);
        tag.putFloat("ult", ultCharge);
        ListTag list = new ListTag();
        for (String id : unlocked) {
            list.add(StringTag.valueOf(id));
        }
        tag.put("unlocked", list);
        return tag;
    }

    public void load(CompoundTag tag) {
        book = tag.getInt("book");
        leaves = tag.getInt("leaves");
        level = Math.max(1, tag.getInt("level"));
        xp = tag.getInt("xp");
        mana = tag.getFloat("mana");
        secretProgress = tag.getFloat("secret");
        ultCharge = tag.getFloat("ult");
        unlocked.clear();
        ListTag list = tag.getList("unlocked", Tag.TAG_STRING);
        for (int i = 0; i < list.size(); i++) {
            unlocked.add(list.getString(i));
        }
    }

    public void copyFrom(PlayerMagic other) {
        load(other.save());
    }
}
