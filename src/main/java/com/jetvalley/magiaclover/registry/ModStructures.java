package com.jetvalley.magiaclover.registry;

import com.jetvalley.magiaclover.MagiaClover;
import com.jetvalley.magiaclover.world.village.ArcaneVillagePiece;
import com.jetvalley.magiaclover.world.village.ArcaneVillageStructure;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

/** Registro de la Aldea Arcana (tipo de estructura y tipo de pieza). */
public final class ModStructures {
    public static final DeferredRegister<StructureType<?>> TYPES = DeferredRegister.create(Registries.STRUCTURE_TYPE, MagiaClover.MODID);
    public static final DeferredRegister<StructurePieceType> PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE, MagiaClover.MODID);

    public static final DeferredRegister<net.minecraft.world.level.levelgen.placement.PlacementModifierType<?>> MODIFIERS =
            DeferredRegister.create(Registries.PLACEMENT_MODIFIER_TYPE, MagiaClover.MODID);
    public static final RegistryObject<net.minecraft.world.level.levelgen.placement.PlacementModifierType<com.jetvalley.magiaclover.world.village.NoVillageFilter>> NO_VILLAGE =
            MODIFIERS.register("fuera_de_aldea", ModStructures::noVillage);
    public static final RegistryObject<StructureType<ArcaneVillageStructure>> VILLAGE = TYPES.register("aldea_arcana", ModStructures::villageType);
    public static final RegistryObject<StructurePieceType> VILLAGE_PIECE = PIECES.register("aldea_arcana", ModStructures::villagePiece);

    private static net.minecraft.world.level.levelgen.placement.PlacementModifierType<com.jetvalley.magiaclover.world.village.NoVillageFilter> noVillage() {
        return () -> com.jetvalley.magiaclover.world.village.NoVillageFilter.CODEC;
    }

    private static StructureType<ArcaneVillageStructure> villageType() {
        return () -> ArcaneVillageStructure.CODEC;
    }

    private static StructurePieceType villagePiece() {
        return (StructurePieceType.ContextlessType) ArcaneVillagePiece::new;
    }

    private ModStructures() {
    }
}
