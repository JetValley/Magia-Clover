package com.jetvalley.magiaclover.magic;

import com.jetvalley.magiaclover.magic.spells.CrowSpells;
import com.jetvalley.magiaclover.magic.spells.GodspeedSpells;
import com.jetvalley.magiaclover.magic.spells.PlantSpells;
import com.jetvalley.magiaclover.magic.spells.UltimateSpells;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class Spells {
    private static final Map<String, SpellDef> ALL = new LinkedHashMap<>();

    private static SpellDef reg(SpellDef def) {
        ALL.put(def.id, def);
        return def;
    }

    static {
        BookType p = BookType.PLANTAS;
        BookType c = BookType.CUERVOS;
        SpellKind n = SpellKind.NORMAL;

        // ---- Libro de Plantas ----
        reg(new SpellDef("canon_flor", p, n, 25, 60, 0, 0, 0).caster(PlantSpells::canon));
        reg(new SpellDef("latigo_vides", p, n, 8, 15, 1, -1, 1, "canon_flor").caster(PlantSpells::latigo));
        reg(new SpellDef("dionea_voraz", p, n, 30, 300, 2, -1, 2, "latigo_vides").caster(PlantSpells::dionea));
        reg(new SpellDef("poste_flores", p, n, 15, 200, 1, 1, 1, "canon_flor").caster(PlantSpells::poste));
        reg(new SpellDef("cortina_flores", p, n, 25, 300, 2, 1, 2, "poste_flores").caster(PlantSpells::cortina));
        reg(new SpellDef("cesta_flores", p, n, 40, 400, 3, 1, 2, "cortina_flores").caster(PlantSpells::cesta));
        reg(new SpellDef("tunica_princesa", p, SpellKind.SECRET, 60, 1200, 3, 0, 0).caster(PlantSpells::tunica));
        reg(new SpellDef("girasol", p, SpellKind.ULTIMATE, 0, 100, 4, 0, 4, "dionea_voraz", "cesta_flores")
                .leaves(4).caster(UltimateSpells::girasol));

        // ---- Libro de Cuervos ----
        reg(new SpellDef("plumas_afiladas", c, n, 6, 8, 0, 0, 0).caster(CrowSpells::plumas));
        reg(new SpellDef("ojo_cuervo", c, n, 10, 20, 1, -1, 1, "plumas_afiladas")
                .caster(CrowSpells::ojo).dynamicCost(CrowSpells::ojoCost));
        reg(new SpellDef("bandada_fugaz", c, n, 20, 80, 2, -1, 2, "ojo_cuervo").caster(CrowSpells::bandada));
        reg(new SpellDef("peste_negra", c, n, 25, 200, 1, 1, 1, "plumas_afiladas").caster(CrowSpells::peste));
        reg(new SpellDef("remedio_doctor", c, n, 30, 300, 2, 1, 2, "peste_negra").caster(CrowSpells::remedio));
        reg(new SpellDef("torbellino_cuervos", c, n, 35, 400, 3, 1, 2, "remedio_doctor").caster(CrowSpells::torbellino));
        reg(new SpellDef("doctor_cuervo", c, SpellKind.SECRET, 60, 1800, 3, 0, 0).caster(CrowSpells::doctor));
        reg(new SpellDef("noche_mil_alas", c, SpellKind.ULTIMATE, 0, 100, 4, 0, 4, "bandada_fugaz", "torbellino_cuervos")
                .leaves(4).caster(UltimateSpells::noche));

        // ---- Libro Godspeed ----
        BookType g = BookType.GODSPEED;
        reg(new SpellDef("estampida_relampago", g, n, 14, 40, 0, 0, 0).caster(GodspeedSpells::estampida)
                .dynamicCost(GodspeedSpells::estampidaCost));
        reg(new SpellDef("rayo_cinetico", g, n, 12, 30, 1, -1, 1, "estampida_relampago").caster(GodspeedSpells::rayo)
                .dynamicCost(GodspeedSpells::rayoCost));
        reg(new SpellDef("mil_golpes", g, n, 28, 160, 2, -1, 2, "rayo_cinetico").caster(GodspeedSpells::milGolpes));
        reg(new SpellDef("camara_lenta", g, n, 25, 260, 1, 1, 1, "estampida_relampago").caster(GodspeedSpells::camaraLenta));
        reg(new SpellDef("estela_electrica", g, n, 22, 240, 2, 1, 2, "camara_lenta").caster(GodspeedSpells::estela));
        reg(new SpellDef("agarre_downslam", g, n, 35, 300, 3, 1, 2, "mil_golpes", "estela_electrica").caster(GodspeedSpells::agarre));
        reg(new SpellDef("fuerza_velocidad", g, SpellKind.SECRET, 60, 1500, 3, 0, 0).caster(GodspeedSpells::fuerza));
        reg(new SpellDef("torbellino_godspeed", g, SpellKind.ULTIMATE, 0, 100, 4, 0, 4, "agarre_downslam", "mil_golpes")
                .leaves(4).caster(com.jetvalley.magiaclover.magic.spells.GodspeedUltimate::torbellino));
        registerRey();
        com.jetvalley.magiaclover.magic.spells.GambitSpells.register(Spells::reg);
        com.jetvalley.magiaclover.magic.spells.WaterSpells.register(Spells::reg);
        com.jetvalley.magiaclover.magic.spells.TideSpells.register(Spells::reg);
    }

    private static void registerRey() {
        BookType r = BookType.REY_MALDITO;
        reg(new SpellDef("forma_heian", r, SpellKind.SECRET, 0, 1800, 3, 0, 0).caster(com.jetvalley.magiaclover.magic.spells.KingSpells::heian));
        com.jetvalley.magiaclover.magic.spells.KingSpells.register(Spells::reg);
        reg(new SpellDef("rey_ultimate", r, SpellKind.ULTIMATE, 0, 200, 4, 0, 4, "rey_rejilla", "rey_inversa")
                .caster(com.jetvalley.magiaclover.magic.spells.KingSpells::ultimate));
    }

    public static SpellDef get(String id) {
        return ALL.get(id);
    }

    public static List<SpellDef> forBook(BookType type) {
        List<SpellDef> list = new ArrayList<>();
        for (SpellDef def : ALL.values()) {
            if (def.book == type) {
                list.add(def);
            }
        }
        return list;
    }

    public static SpellDef starter(BookType type) {
        for (SpellDef def : ALL.values()) {
            if (def.book == type && def.kind == SpellKind.NORMAL && def.pointCost == 0) {
                return def;
            }
        }
        return null;
    }

    public static SpellDef secret(BookType type) {
        for (SpellDef def : ALL.values()) {
            if (def.book == type && def.kind == SpellKind.SECRET) {
                return def;
            }
        }
        return null;
    }

    /** Devuelve null si el hechizo se puede desbloquear ahora, o el motivo por el que no. */
    public static String unlockError(PlayerMagic magic, SpellDef def) {
        if (!magic.hasBook() || magic.book != def.book.id) {
            return "No pertenece a tu libro";
        }
        if (magic.unlocked.contains(def.id)) {
            return "Ya desbloqueado";
        }
        if (def.kind == SpellKind.SECRET) {
            return "Hechizo secreto: cumple su requisito para descubrirlo";
        }
        if (def.kind == SpellKind.ULTIMATE && magic.leaves >= 4 && !magic.evolved) {
            return "Evoluciona tu grimorio en el altar ofreciendo el objeto del jefe de tu mazmorra";
        }
        if (magic.leaves < def.minLeaves) {
            return "Requiere un grimorio de " + def.minLeaves + " hojas";
        }
        for (String parent : def.parents) {
            if (!magic.unlocked.contains(parent)) {
                return "Desbloquea antes el hechizo anterior";
            }
        }
        if (magic.points() < def.pointCost) {
            return "Puntos insuficientes (necesitas " + def.pointCost + ")";
        }
        return null;
    }

    private Spells() {
    }
}
