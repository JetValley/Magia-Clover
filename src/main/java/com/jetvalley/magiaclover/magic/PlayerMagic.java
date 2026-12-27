package com.jetvalley.magiaclover.magic;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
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
    /** Dedos del Rey Maldito comidos (no se borra al cambiar de libro). */
    public int fingers;
    /** El grimorio ya evolucionó en el altar (ofrenda del jefe de su mazmorra): requisito para la ultimate. */
    public boolean evolved;
    public float ultCharge;
    /** Baraja del Bufón: fichas, racha de buenas tiradas y última tirada (para el dado sobre la mano). */
    public int chips;
    public int streak;
    public int lastDie;
    public int dieSeq;
    /** Misión de ascenso: 0 sin misión, 1 en curso, 2 lista para el altar, 3 completada. */
    public int questStage;
    public int questA;
    public int questB;
    /** Puntos de hechizos conservados al ascender (para no perder el árbol). */
    public int keptPoints;
    /** Escoba: aprendida, puntos de vuelo, distancia acumulada, mejoras (bits) y pose preferida. */
    public boolean broomLearned;
    public int flightPoints;
    public float flightDist;
    public int broomUpg;
    public int broomPose;
    /** Cosméticos de la escoba (solo de tienda): bits de lo comprado y lo elegido. No dependen del libro ni se pierden. */
    public int cosStyles;
    public int cosTrails;
    public int broomStyle;
    public int broomTrail;
    public final Set<String> unlocked = new LinkedHashSet<>();
    /** Libros dormidos en el altar (id de libro -> estado completo), se despiertan con la Tinta del Olvido. */
    public final Map<Integer, CompoundTag> dormant = new LinkedHashMap<>();
    /** Tick de juego hasta el que no se puede volver a cambiar de libro. */
    public long swapUntil;

    public boolean hasBook() {
        return book != 0;
    }

    public BookType bookType() {
        return BookType.byId(book);
    }

    public int maxMana() {
        return 100 + 10 * (level - 1) + (questStage >= 3 ? 20 : 0);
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
        return level + keptPoints - spentPoints();
    }

    public void reset() {
        book = 0;
        leaves = 0;
        level = 1;
        xp = 0;
        mana = 0;
        secretProgress = 0;
        ultCharge = 0;
        evolved = false;
        questStage = 0;
        questA = 0;
        questB = 0;
        keptPoints = 0;
        broomLearned = false;
        flightPoints = 0;
        flightDist = 0;
        broomUpg = 0;
        broomPose = 0;
        unlocked.clear();
    }

    /** Estado del libro actual (sin los libros dormidos), listo para guardarlo dormido. */
    public CompoundTag sleepSnapshot() {
        CompoundTag t = save();
        t.remove("dormant");
        t.remove("swapUntil");
        return t;
    }

    /** Duerme el libro actual y despierta el estado indicado, conservando lo que no depende del libro. */
    public void swapToDormant(int bookId) {
        CompoundTag state = dormant.remove(bookId);
        if (state == null) {
            return;
        }
        if (hasBook()) {
            dormant.put(book, sleepSnapshot());
        }
        int keepFingers = fingers;
        int keepCosS = cosStyles;
        int keepCosT = cosTrails;
        int keepStyle = broomStyle;
        int keepTrail = broomTrail;
        load(state);
        fingers = keepFingers;
        cosStyles = keepCosS;
        cosTrails = keepCosT;
        broomStyle = keepStyle;
        broomTrail = keepTrail;
        mana = maxMana();
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("book", book);
        tag.putInt("leaves", leaves);
        tag.putInt("level", level);
        tag.putInt("xp", xp);
        tag.putFloat("mana", mana);
        tag.putFloat("secret", secretProgress);
        tag.putInt("fingers", fingers);
        tag.putBoolean("evolved", evolved);
        tag.putFloat("ult", ultCharge);
        tag.putInt("chips", chips);
        tag.putInt("streak", streak);
        tag.putInt("lastDie", lastDie);
        tag.putInt("dieSeq", dieSeq);
        tag.putInt("qs", questStage);
        tag.putInt("qa", questA);
        tag.putInt("qb", questB);
        tag.putInt("kept", keptPoints);
        tag.putBoolean("broom", broomLearned);
        tag.putInt("fpts", flightPoints);
        tag.putFloat("fdist", flightDist);
        tag.putInt("bupg", broomUpg);
        tag.putInt("bpose", broomPose);
        tag.putInt("cosS", cosStyles);
        tag.putInt("cosT", cosTrails);
        tag.putInt("bstyle", broomStyle);
        tag.putInt("btrail", broomTrail);
        ListTag list = new ListTag();
        for (String id : unlocked) {
            list.add(StringTag.valueOf(id));
        }
        tag.put("unlocked", list);
        tag.putLong("swapUntil", swapUntil);
        CompoundTag dm = new CompoundTag();
        for (Map.Entry<Integer, CompoundTag> e : dormant.entrySet()) {
            dm.put(String.valueOf(e.getKey()), e.getValue().copy());
        }
        tag.put("dormant", dm);
        return tag;
    }

    public void load(CompoundTag tag) {
        book = tag.getInt("book");
        leaves = tag.getInt("leaves");
        level = Math.max(1, tag.getInt("level"));
        xp = tag.getInt("xp");
        mana = tag.getFloat("mana");
        secretProgress = tag.getFloat("secret");
        fingers = tag.getInt("fingers");
        evolved = tag.getBoolean("evolved");
        ultCharge = tag.getFloat("ult");
        chips = tag.getInt("chips");
        streak = tag.getInt("streak");
        lastDie = tag.getInt("lastDie");
        dieSeq = tag.getInt("dieSeq");
        questStage = tag.getInt("qs");
        questA = tag.getInt("qa");
        questB = tag.getInt("qb");
        keptPoints = tag.getInt("kept");
        broomLearned = tag.getBoolean("broom");
        flightPoints = tag.getInt("fpts");
        flightDist = tag.getFloat("fdist");
        broomUpg = tag.getInt("bupg");
        broomPose = tag.getInt("bpose");
        cosStyles = tag.getInt("cosS");
        cosTrails = tag.getInt("cosT");
        broomStyle = tag.getInt("bstyle");
        broomTrail = tag.getInt("btrail");
        unlocked.clear();
        ListTag list = tag.getList("unlocked", Tag.TAG_STRING);
        for (int i = 0; i < list.size(); i++) {
            unlocked.add(list.getString(i));
        }
        if (tag.contains("swapUntil")) {
            swapUntil = tag.getLong("swapUntil");
        }
        if (tag.contains("dormant", Tag.TAG_COMPOUND)) {
            dormant.clear();
            CompoundTag dm = tag.getCompound("dormant");
            for (String k : dm.getAllKeys()) {
                try {
                    dormant.put(Integer.parseInt(k), dm.getCompound(k).copy());
                } catch (NumberFormatException ignored) {
                }
            }
        }
    }

    public void copyFrom(PlayerMagic other) {
        load(other.save());
    }
}
