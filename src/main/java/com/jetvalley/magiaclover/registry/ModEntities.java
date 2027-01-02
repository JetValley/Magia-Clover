package com.jetvalley.magiaclover.registry;

import com.jetvalley.magiaclover.MagiaClover;
import com.jetvalley.magiaclover.entity.BroomEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;
import net.minecraftforge.registries.ForgeRegistries;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, MagiaClover.MODID);

    public static final RegistryObject<EntityType<BroomEntity>> BROOM = ENTITIES.register("escoba",
            () -> EntityType.Builder.<BroomEntity>of(BroomEntity::new, MobCategory.MISC)
                    .sized(1.0f, 0.35f).clientTrackingRange(10).updateInterval(1).fireImmune()
                    .build("escoba"));

    public static final RegistryObject<EntityType<com.jetvalley.magiaclover.entity.CardSoldierEntity>> CARD_SOLDIER = ENTITIES.register("naipe",
            () -> EntityType.Builder.<com.jetvalley.magiaclover.entity.CardSoldierEntity>of(com.jetvalley.magiaclover.entity.CardSoldierEntity::new, MobCategory.MISC)
                    .sized(0.7f, 1.5f).clientTrackingRange(10).updateInterval(2).fireImmune().build("naipe"));

    public static final RegistryObject<EntityType<com.jetvalley.magiaclover.entity.GuardianEntity>> GUARDIAN = ENTITIES.register("guardian_torre",
            () -> EntityType.Builder.<com.jetvalley.magiaclover.entity.GuardianEntity>of(
                            com.jetvalley.magiaclover.entity.GuardianEntity::new, MobCategory.MONSTER)
                    .sized(2.4f, 4.0f).clientTrackingRange(16).fireImmune()
                    .build("guardian_torre"));

    public static final RegistryObject<EntityType<com.jetvalley.magiaclover.entity.BookPortalEntity>> BOOK_PORTAL = ENTITIES.register("portal_libro",
            () -> EntityType.Builder.<com.jetvalley.magiaclover.entity.BookPortalEntity>of(
                            com.jetvalley.magiaclover.entity.BookPortalEntity::new, MobCategory.MISC)
                    .sized(2.6f, 3.0f).clientTrackingRange(16).updateInterval(20).fireImmune()
                    .build("portal_libro"));

    private static <T extends com.jetvalley.magiaclover.entity.DungeonMobEntity> RegistryObject<EntityType<com.jetvalley.magiaclover.entity.DungeonMobEntity>> mob(
            String name, com.jetvalley.magiaclover.entity.DungeonMobEntity.Kind kind, float w, float h) {
        return ENTITIES.register(name, () -> EntityType.Builder.<com.jetvalley.magiaclover.entity.DungeonMobEntity>of(
                        (t, l) -> new com.jetvalley.magiaclover.entity.DungeonMobEntity(t, l, kind), MobCategory.MONSTER)
                .sized(w, h).clientTrackingRange(10).build(name));
    }

    public static final RegistryObject<EntityType<com.jetvalley.magiaclover.entity.DungeonMobEntity>> BROTE = mob("brote_espinoso", com.jetvalley.magiaclover.entity.DungeonMobEntity.Kind.BROTE, 0.7f, 1.6f);
    public static final RegistryObject<EntityType<com.jetvalley.magiaclover.entity.DungeonMobEntity>> ESPORA = mob("espora_flotante", com.jetvalley.magiaclover.entity.DungeonMobEntity.Kind.ESPORA, 0.8f, 1.5f);
    public static final RegistryObject<EntityType<com.jetvalley.magiaclover.entity.DungeonMobEntity>> ENT_MENOR = mob("guardian_savia", com.jetvalley.magiaclover.entity.DungeonMobEntity.Kind.ENT_MENOR, 1.6f, 4.6f);
    public static final RegistryObject<EntityType<com.jetvalley.magiaclover.entity.DungeonMobEntity>> CUERVO = mob("cuervo_sombrio", com.jetvalley.magiaclover.entity.DungeonMobEntity.Kind.CUERVO, 0.7f, 0.7f);
    public static final RegistryObject<EntityType<com.jetvalley.magiaclover.entity.DungeonMobEntity>> CULTISTA = mob("cultista_corvino", com.jetvalley.magiaclover.entity.DungeonMobEntity.Kind.CULTISTA, 0.7f, 2.1f);
    public static final RegistryObject<EntityType<com.jetvalley.magiaclover.entity.DungeonMobEntity>> CABALLERO = mob("caballero_cuervo", com.jetvalley.magiaclover.entity.DungeonMobEntity.Kind.CABALLERO, 1.0f, 3.9f);

    public static final RegistryObject<EntityType<com.jetvalley.magiaclover.entity.DungeonMobEntity>> CHISPA = mob("chispa_veloz", com.jetvalley.magiaclover.entity.DungeonMobEntity.Kind.CHISPA, 0.7f, 1.6f);
    public static final RegistryObject<EntityType<com.jetvalley.magiaclover.entity.DungeonMobEntity>> CORREDOR = mob("corredor_electrico", com.jetvalley.magiaclover.entity.DungeonMobEntity.Kind.CORREDOR, 0.7f, 2.1f);
    public static final RegistryObject<EntityType<com.jetvalley.magiaclover.entity.DungeonMobEntity>> CENTINELA = mob("centinela_trueno", com.jetvalley.magiaclover.entity.DungeonMobEntity.Kind.CENTINELA, 1.0f, 3.9f);
    public static final RegistryObject<EntityType<com.jetvalley.magiaclover.entity.DungeonMobEntity>> CANGREJO = mob("cangrejo_coralino", com.jetvalley.magiaclover.entity.DungeonMobEntity.Kind.CANGREJO, 1.0f, 0.9f);
    public static final RegistryObject<EntityType<com.jetvalley.magiaclover.entity.DungeonMobEntity>> MEDUSA = mob("medusa_brillante", com.jetvalley.magiaclover.entity.DungeonMobEntity.Kind.MEDUSA, 0.9f, 1.4f);
    public static final RegistryObject<EntityType<com.jetvalley.magiaclover.entity.DungeonMobEntity>> TRITON = mob("triton_centinela", com.jetvalley.magiaclover.entity.DungeonMobEntity.Kind.TRITON, 1.0f, 3.9f);
    public static final RegistryObject<EntityType<com.jetvalley.magiaclover.entity.LeviatanEntity>> LEVIATAN = ENTITIES.register("leviatan",
            () -> EntityType.Builder.<com.jetvalley.magiaclover.entity.LeviatanEntity>of(com.jetvalley.magiaclover.entity.LeviatanEntity::new, MobCategory.MONSTER)
                    .sized(5.2f, 11.5f).clientTrackingRange(32).updateInterval(1).fireImmune().build("leviatan"));
    public static final RegistryObject<EntityType<com.jetvalley.magiaclover.entity.WaterCloneEntity>> WATER_CLONE = ENTITIES.register("clon_agua",
            () -> EntityType.Builder.<com.jetvalley.magiaclover.entity.WaterCloneEntity>of(com.jetvalley.magiaclover.entity.WaterCloneEntity::new, MobCategory.MISC)
                    .sized(0.6f, 1.8f).clientTrackingRange(10).updateInterval(2).fireImmune().build("clon_agua"));
    public static final RegistryObject<EntityType<com.jetvalley.magiaclover.entity.DragonEntity>> DRAGON_MAREA = ENTITIES.register("dragon_marea",
            () -> EntityType.Builder.<com.jetvalley.magiaclover.entity.DragonEntity>of(com.jetvalley.magiaclover.entity.DragonEntity::new, MobCategory.MONSTER)
                    .sized(8.5f, 11.0f).clientTrackingRange(32).updateInterval(1).fireImmune().build("dragon_marea"));
    public static final RegistryObject<EntityType<com.jetvalley.magiaclover.entity.KairosEntity>> KAIROS = ENTITIES.register("kairos",
            () -> EntityType.Builder.<com.jetvalley.magiaclover.entity.KairosEntity>of(com.jetvalley.magiaclover.entity.KairosEntity::new, MobCategory.MONSTER)
                    .sized(3.0f, 7.0f).clientTrackingRange(32).updateInterval(1).fireImmune().build("kairos"));

    public static final RegistryObject<EntityType<com.jetvalley.magiaclover.entity.YggraEntity>> YGGRA = ENTITIES.register("yggra",
            () -> EntityType.Builder.<com.jetvalley.magiaclover.entity.YggraEntity>of(com.jetvalley.magiaclover.entity.YggraEntity::new, MobCategory.MONSTER)
                    .sized(5.4f, 12.5f).clientTrackingRange(32).updateInterval(1).fireImmune().build("yggra"));
    public static final RegistryObject<EntityType<com.jetvalley.magiaclover.entity.MorvathEntity>> MORVATH = ENTITIES.register("morvath",
            () -> EntityType.Builder.<com.jetvalley.magiaclover.entity.MorvathEntity>of(com.jetvalley.magiaclover.entity.MorvathEntity::new, MobCategory.MONSTER)
                    .sized(4.6f, 12.0f).clientTrackingRange(32).updateInterval(1).fireImmune().build("morvath"));

    // ---- Maldiciones (3 especies x 3 rangos) ----
    public static final java.util.Map<String, RegistryObject<EntityType<com.jetvalley.magiaclover.entity.CurseEntity>>> CURSES = new java.util.LinkedHashMap<>();

    public static String curseName(com.jetvalley.magiaclover.entity.CurseEntity.Species s, com.jetvalley.magiaclover.entity.CurseEntity.Tier t) {
        return "maldicion_" + s.name().toLowerCase() + "_" + t.name().toLowerCase();
    }

    static {
        for (var s : com.jetvalley.magiaclover.entity.CurseEntity.Species.values()) {
            for (var t : com.jetvalley.magiaclover.entity.CurseEntity.Tier.values()) {
                String name = curseName(s, t);
                float[] sz = com.jetvalley.magiaclover.entity.CurseEntity.size(s, t);
                CURSES.put(name, ENTITIES.register(name, () -> EntityType.Builder.<com.jetvalley.magiaclover.entity.CurseEntity>of(
                                (ty, l) -> new com.jetvalley.magiaclover.entity.CurseEntity(ty, l, s, t), MobCategory.MONSTER)
                        .sized(sz[0], sz[1]).clientTrackingRange(10).build(name)));
            }
        }
    }

    public static final RegistryObject<EntityType<com.jetvalley.magiaclover.entity.IlharaEntity>> ILHARA = ENTITIES.register("ilhara",
            () -> EntityType.Builder.<com.jetvalley.magiaclover.entity.IlharaEntity>of(com.jetvalley.magiaclover.entity.IlharaEntity::new, MobCategory.MISC)
                    .sized(2.4f, 3.9f).clientTrackingRange(16).fireImmune().build("ilhara"));
    public static final RegistryObject<EntityType<com.jetvalley.magiaclover.entity.ArcaneMerchantEntity>> MERCHANT = ENTITIES.register("mercader",
            () -> EntityType.Builder.<com.jetvalley.magiaclover.entity.ArcaneMerchantEntity>of(com.jetvalley.magiaclover.entity.ArcaneMerchantEntity::new, MobCategory.MISC)
                    .sized(0.6f, 1.95f).clientTrackingRange(10).build("mercader"));
    public static final RegistryObject<EntityType<com.jetvalley.magiaclover.entity.BroomwrightEntity>> BROOMWRIGHT = ENTITIES.register("escobera",
            () -> EntityType.Builder.<com.jetvalley.magiaclover.entity.BroomwrightEntity>of(com.jetvalley.magiaclover.entity.BroomwrightEntity::new, MobCategory.MISC)
                    .sized(0.6f, 1.95f).clientTrackingRange(10).build("escobera"));
    public static final RegistryObject<EntityType<com.jetvalley.magiaclover.entity.MageEntity>> MAGE = ENTITIES.register("mago",
            () -> EntityType.Builder.<com.jetvalley.magiaclover.entity.MageEntity>of(com.jetvalley.magiaclover.entity.MageEntity::new, MobCategory.MONSTER)
                    .sized(0.6f, 1.95f).clientTrackingRange(10).updateInterval(2).build("mago"));
    public static final RegistryObject<EntityType<com.jetvalley.magiaclover.entity.CroupierEntity>> CROUPIER = ENTITIES.register("croupier",
            () -> EntityType.Builder.<com.jetvalley.magiaclover.entity.CroupierEntity>of(com.jetvalley.magiaclover.entity.CroupierEntity::new, MobCategory.MISC)
                    .sized(0.9f, 2.5f).clientTrackingRange(12).updateInterval(2).fireImmune().build("croupier"));
    // ---- Jefes de Shinjuku ----
    public static final java.util.Map<com.jetvalley.magiaclover.entity.ShinBossEntity.Kind, RegistryObject<EntityType<com.jetvalley.magiaclover.entity.ShinBossEntity>>> SHIN = new java.util.LinkedHashMap<>();

    static {
        for (var k : com.jetvalley.magiaclover.entity.ShinBossEntity.Kind.values()) {
            String name = k.name().toLowerCase();
            float[] sz = com.jetvalley.magiaclover.entity.ShinBossEntity.size(k);
            SHIN.put(k, ENTITIES.register(name, () -> EntityType.Builder.<com.jetvalley.magiaclover.entity.ShinBossEntity>of(
                            (ty, l) -> new com.jetvalley.magiaclover.entity.ShinBossEntity(ty, l, k), MobCategory.MONSTER)
                    .sized(sz[0], sz[1]).clientTrackingRange(16).updateInterval(1).fireImmune().build(name)));
        }
    }

    public static final RegistryObject<EntityType<com.jetvalley.magiaclover.entity.CasinoBossEntity>> MAMMON = ENTITIES.register("mammon",
            () -> EntityType.Builder.<com.jetvalley.magiaclover.entity.CasinoBossEntity>of(com.jetvalley.magiaclover.entity.CasinoBossEntity::new, MobCategory.MONSTER)
                    .sized(com.jetvalley.magiaclover.entity.CasinoBossEntity.W, com.jetvalley.magiaclover.entity.CasinoBossEntity.H)
                    .clientTrackingRange(16).updateInterval(1).fireImmune().build("mammon"));

    private ModEntities() {
    }
}
