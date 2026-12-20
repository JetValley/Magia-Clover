package com.jetvalley.magiaclover.magic;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.function.ToIntBiFunction;

public class SpellDef {
    /** Lanza el hechizo. Devuelve los ticks de recarga, o -1 si no se pudo lanzar (no se cobra maná). */
    public interface Caster {
        int cast(ServerPlayer player, PlayerMagic magic, SpellDef def);
    }

    public final String id;
    public final BookType book;
    public final SpellKind kind;
    public final int cost;
    public final int cooldown;
    public final int x;
    public final int y;
    public final int pointCost;
    public final String[] parents;

    public int minLeaves = 3;
    public Caster caster;
    public ToIntBiFunction<ServerPlayer, PlayerMagic> costFn;

    public SpellDef(String id, BookType book, SpellKind kind, int cost, int cooldown,
                    int x, int y, int pointCost, String... parents) {
        this.id = id;
        this.book = book;
        this.kind = kind;
        this.cost = cost;
        this.cooldown = cooldown;
        this.x = x;
        this.y = y;
        this.pointCost = pointCost;
        this.parents = parents;
    }

    public SpellDef caster(Caster caster) {
        this.caster = caster;
        return this;
    }

    public SpellDef leaves(int minLeaves) {
        this.minLeaves = minLeaves;
        return this;
    }

    public SpellDef dynamicCost(ToIntBiFunction<ServerPlayer, PlayerMagic> costFn) {
        this.costFn = costFn;
        return this;
    }

    public int costFor(ServerPlayer player, PlayerMagic magic) {
        return costFn != null ? costFn.applyAsInt(player, magic) : cost;
    }

    public boolean implemented() {
        return caster != null;
    }

    public Component name() {
        return Component.translatable("spell.magiaclover." + id + ".name");
    }

    public Component description() {
        return Component.translatable("spell.magiaclover." + id + ".desc");
    }
}
