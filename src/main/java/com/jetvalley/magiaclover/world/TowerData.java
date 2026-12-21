package com.jetvalley.magiaclover.world;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/** Guarda si ya se construyó la Torre del Mago de este mundo y dónde. */
public class TowerData extends SavedData {
    public boolean built;
    public BlockPos center = BlockPos.ZERO;
    /** Y del bloque del piso (el altar está encima). */
    public int floorY;
    /** 0 = aún no creado, 1 = vivo, 2 = derrotado. */
    public int guardianState;
    public long guardianDeadTime;
    /** La torre está sellada: puerta cerrada, bloques protegidos y sin teletransportes mientras dura el combate. */
    public boolean sealed;

    public static TowerData get(ServerLevel overworld) {
        return overworld.getDataStorage().computeIfAbsent(TowerData::load, TowerData::new, "magiaclover_tower");
    }

    public static TowerData load(CompoundTag tag) {
        TowerData d = new TowerData();
        d.built = tag.getBoolean("built");
        d.center = new BlockPos(tag.getInt("x"), tag.getInt("y"), tag.getInt("z"));
        d.floorY = tag.getInt("floorY");
        d.guardianState = tag.getInt("gState");
        d.sealed = tag.getBoolean("sealed");
        d.guardianDeadTime = tag.getLong("gDead");
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putBoolean("built", built);
        tag.putInt("x", center.getX());
        tag.putInt("y", center.getY());
        tag.putInt("z", center.getZ());
        tag.putInt("floorY", floorY);
        tag.putInt("gState", guardianState);
        tag.putBoolean("sealed", sealed);
        tag.putLong("gDead", guardianDeadTime);
        return tag;
    }
}
