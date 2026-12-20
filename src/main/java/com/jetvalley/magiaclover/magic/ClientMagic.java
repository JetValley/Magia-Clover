package com.jetvalley.magiaclover.magic;

import java.util.ArrayList;
import java.util.List;

/** Copia local (en el cliente) de los datos del jugador. Solo datos, sin clases de cliente. */
public final class ClientMagic {
    public static final PlayerMagic DATA = new PlayerMagic();
    public static int selectedIndex = 0;

    public static List<SpellDef> castable() {
        List<SpellDef> result = new ArrayList<>();
        if (!DATA.hasBook()) {
            return result;
        }
        for (SpellDef def : Spells.forBook(DATA.bookType())) {
            if (DATA.unlocked.contains(def.id) && def.implemented()) {
                result.add(def);
            }
        }
        return result;
    }

    public static SpellDef selected() {
        List<SpellDef> list = castable();
        if (list.isEmpty()) {
            return null;
        }
        selectedIndex = Math.floorMod(selectedIndex, list.size());
        return list.get(selectedIndex);
    }

    private ClientMagic() {
    }
}
