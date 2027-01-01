package com.jetvalley.magiaclover.magic.spells;

import com.jetvalley.magiaclover.magic.MagicManager;
import com.jetvalley.magiaclover.magic.MagicUtil;
import com.jetvalley.magiaclover.magic.PlayerMagic;
import com.jetvalley.magiaclover.magic.SpellDef;
import com.jetvalley.magiaclover.magic.SunflowerPath;
import com.jetvalley.magiaclover.magic.ZoneManager;
import com.jetvalley.magiaclover.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Ultimates de los grimorios de 4 hojas. Se cargan con daño, curación y derrotas. */
public final class UltimateSpells {
    private static final DustParticleOptions STEM = MagicUtil.dust(0.2f, 0.65f, 0.2f, 2.8f);
    private static final DustParticleOptions LEAF = MagicUtil.dust(0.3f, 0.85f, 0.25f, 2.4f);
    private static final DustParticleOptions YELLOW = MagicUtil.dust(1.0f, 0.85f, 0.1f, 2.4f);
    private static final DustParticleOptions ORANGE = MagicUtil.dust(1.0f, 0.55f, 0.05f, 2.2f);
    private static final DustParticleOptions BROWN = MagicUtil.dust(0.35f, 0.2f, 0.08f, 1.9f);
    private static final DustParticleOptions BLACK = MagicUtil.dust(0.08f, 0.05f, 0.12f, 2.2f);
    private static final DustParticleOptions PURPLE = MagicUtil.dust(0.45f, 0.15f, 0.8f, 1.8f);

    /** Altura del girasol en bloques. */
    private static final double SUNFLOWER_HEIGHT = 28.0;
    /** Radio del cráter del rayo (se respeta la regla mobGriefing). */
    private static final int CRATER_RADIUS = 6;

    private static Vec3 groundOf(ServerLevel level, Vec3 pos) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(Mth.floor(pos.x), Mth.floor(pos.y), Mth.floor(pos.z));
        int min = level.getMinBuildHeight();
        for (int i = 0; i < 200 && p.getY() > min; i++) {
            BlockState state = level.getBlockState(p);
            if (!state.isAir() && state.blocksMotion()) {
                return new Vec3(pos.x, p.getY() + 1, pos.z);
            }
            p.move(0, -1, 0);
        }
        return pos;
    }

    private static void crater(ServerLevel level, Vec3 center, int radius) {
        if (com.jetvalley.magiaclover.world.DungeonManager.isDungeonDim(level.dimension())) {
            return; // en las mazmorras las ultimates no modifican el mapa
        }
        if (!level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) {
            return;
        }
        BlockPos c = BlockPos.containing(center);
        int r2 = radius * radius;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dy = -radius; dy <= radius; dy++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (dx * dx + dy * dy + dz * dz > r2) {
                        continue;
                    }
                    pos.set(c.getX() + dx, c.getY() + dy, c.getZ() + dz);
                    BlockState state = level.getBlockState(pos);
                    if (state.isAir() || !state.getFluidState().isEmpty()) {
                        continue;
                    }
                    if (state.getDestroySpeed(level, pos) < 0 || level.getBlockEntity(pos) != null) {
                        continue;
                    }
                    level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
                }
            }
        }
    }

    /** Arrasa el terreno en un disco: limpia lo que hay encima (árboles, construcciones), excava y deja el suelo chamuscado. */
    /** Arranca la vegetación (pasto, flores, arbustos, nieve) que queda sobre la superficie. */
    private static void clearPlants(ServerLevel level, int x, int top, int z, BlockPos.MutableBlockPos pos) {
        for (int y = top + 1; y <= top + 4; y++) {
            pos.set(x, y, z);
            BlockState st = level.getBlockState(pos);
            if (!st.isAir() && st.getFluidState().isEmpty() && st.getDestroySpeed(level, pos) == 0.0f && level.getBlockEntity(pos) == null) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2 | 16);
            }
        }
    }

    private static void devastate(ServerLevel level, Vec3 center, int radius, int depthMax) {
        if (com.jetvalley.magiaclover.world.DungeonManager.isDungeonDim(level.dimension())) {
            return; // en las mazmorras las ultimates no modifican el mapa
        }
        if (!level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) {
            return;
        }
        int cx = Mth.floor(center.x);
        int cz = Mth.floor(center.z);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int r2 = radius * radius;
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                int d2 = dx * dx + dz * dz;
                if (d2 > r2) {
                    continue;
                }
                float f = 1.0f - d2 / (float) r2;
                int x = cx + dx;
                int z = cz + dz;
                int top = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, x, z) - 1;
                clearPlants(level, x, top, z, pos);
                int depth = Math.round(depthMax * f * f);
                int bottom = top - depth;
                for (int y = top; y > bottom; y--) {
                    pos.set(x, y, z);
                    BlockState st = level.getBlockState(pos);
                    if (st.isAir() || !st.getFluidState().isEmpty() || st.getDestroySpeed(level, pos) < 0 || level.getBlockEntity(pos) != null) {
                        continue;
                    }
                    level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2 | 16);
                }
                if (f > 0.12f) {
                    pos.set(x, bottom, z);
                    BlockState st = level.getBlockState(pos);
                    if (!st.isAir() && st.getFluidState().isEmpty() && st.getDestroySpeed(level, pos) >= 0 && level.getBlockEntity(pos) == null) {
                        float rnd = level.random.nextFloat();
                        level.setBlock(pos, rnd < 0.08f && f > 0.5f ? Blocks.MAGMA_BLOCK.defaultBlockState()
                                : rnd < 0.55f ? Blocks.BLACKSTONE.defaultBlockState() : Blocks.COARSE_DIRT.defaultBlockState(), 2 | 16);
                    }
                }
            }
        }
    }

    /**
     * Girasol: un girasol colosal brota a tus espaldas, carga luz del cielo y barre el terreno con un rayo
     * continuo de 5 segundos (ver SunflowerPath para la línea de tiempo). Después llueven pétalos curativos.
     */
    public static int girasol(ServerPlayer player, PlayerMagic magic, SpellDef def) {
        ServerLevel level = player.serverLevel();
        Vec3 look = player.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0, look.z);
        flat = flat.lengthSqr() < 1.0E-4 ? new Vec3(0, 0, 1) : flat.normalize();
        final Vec3 forward = flat;

        final Vec3 base = groundOf(level, player.position().subtract(forward.scale(26.0)));
        final Vec3 head = base.add(0, SunflowerPath.HEIGHT, 0);
        final Vec3[] aimLive = {groundOf(level, MagicUtil.trace(player, look, 80).end())};
        final Vec3[] lock = {null};

        level.playSound(null, base.x, base.y + 10, base.z, ModSounds.GIRASOL_GROW.get(), SoundSource.PLAYERS, 8.0f, 1.0f);
        level.playSound(null, base.x, base.y, base.z, SoundEvents.BIG_DRIPLEAF_PLACE, SoundSource.PLAYERS, 4.0f, 0.5f);
        level.playSound(null, base.x, base.y, base.z, SoundEvents.ROOTED_DIRT_BREAK, SoundSource.PLAYERS, 4.0f, 0.4f);
        com.jetvalley.magiaclover.network.ModNetwork.CHANNEL.send(
                net.minecraftforge.network.PacketDistributor.NEAR.with(() -> new net.minecraftforge.network.PacketDistributor.TargetPoint(
                        base.x, base.y, base.z, 220, level.dimension())),
                new com.jetvalley.magiaclover.network.SunflowerFxPacket(base.x, base.y, base.z, aimLive[0].x, aimLive[0].y, aimLive[0].z,
                        (float) forward.x, (float) forward.z));

        ZoneManager.add(level, () -> base, SunflowerPath.LIFE, (lv, pos, age) -> {
            // Crecimiento: raíces que crujen, hojas que se abren
            if (age < SunflowerPath.GROW && age % 5 == 0) {
                double h = base.y + SunflowerPath.HEIGHT * Math.min(1.0, age / (double) SunflowerPath.GROW);
                lv.playSound(null, base.x, h, base.z, age % 10 == 0 ? SoundEvents.AZALEA_LEAVES_BREAK : SoundEvents.MOSS_BREAK,
                        SoundSource.PLAYERS, 5.0f, 0.5f + age / 220.0f);
                if (age % 10 == 0) {
                    lv.playSound(null, base.x, base.y, base.z, SoundEvents.ROOTED_DIRT_BREAK, SoundSource.PLAYERS, 5.0f, 0.5f);
                }
            }

            // El objetivo sigue tu mirada mientras cargas; al final se fija
            if (age >= 20 && age < SunflowerPath.BEAM0 && age % 2 == 0 && player.isAlive()) {
                aimLive[0] = groundOf(lv, MagicUtil.trace(player, player.getLookAngle(), 80).end());
                boolean last = age >= SunflowerPath.BEAM0 - 2;
                if (last) {
                    lock[0] = aimLive[0];
                }
                com.jetvalley.magiaclover.network.ModNetwork.CHANNEL.send(
                        net.minecraftforge.network.PacketDistributor.NEAR.with(() -> new net.minecraftforge.network.PacketDistributor.TargetPoint(
                                base.x, base.y, base.z, 220, lv.dimension())),
                        new com.jetvalley.magiaclover.network.SunflowerAimPacket(base.x, base.y, base.z,
                                aimLive[0].x, aimLive[0].y, aimLive[0].z, last));
            }
            if (lock[0] == null && age >= SunflowerPath.BEAM0 - 1) {
                lock[0] = aimLive[0];
            }

            // Carga: luz absorbida por la flor
            if (age >= SunflowerPath.CHARGE0 && age < SunflowerPath.BEAM0) {
                double p = (age - SunflowerPath.CHARGE0) / (double) (SunflowerPath.BEAM0 - SunflowerPath.CHARGE0);
                double radius = 22.0 * (1.0 - p) + 1.5;
                for (int i = 0; i < 26; i++) {
                    Vec3 dir = new Vec3(lv.random.nextGaussian(), lv.random.nextGaussian(), lv.random.nextGaussian());
                    if (dir.lengthSqr() < 1.0E-4) {
                        continue;
                    }
                    Vec3 q = head.add(dir.normalize().scale(radius));
                    lv.sendParticles(ParticleTypes.END_ROD, q.x, q.y, q.z, 1, 0.0, 0.0, 0.0, 0.0);
                }
                if (age == SunflowerPath.CHARGE0) {
                    lv.playSound(null, head.x, head.y, head.z, ModSounds.GIRASOL_CHARGE.get(), SoundSource.PLAYERS, 12.0f, 1.0f);
                }
                if (age % 8 == 0) {
                    lv.playSound(null, head.x, head.y, head.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 10.0f, (float) (0.5 + 1.5 * p));
                    lv.playSound(null, head.x, head.y, head.z, SoundEvents.BEACON_AMBIENT, SoundSource.PLAYERS, 10.0f, (float) (0.5 + 1.2 * p));
                }
            }

            // Rayo continuo que barre el terreno
            if (age >= SunflowerPath.BEAM0 && age < SunflowerPath.BEAM1 && lock[0] != null) {
                Vec3 imp = groundOf(lv, SunflowerPath.sweep(lock[0], forward.x, forward.z, age).add(0, 40, 0));
                if (age == SunflowerPath.BEAM0) {
                    lv.playSound(null, imp.x, imp.y, imp.z, ModSounds.GIRASOL_BEAM.get(), SoundSource.PLAYERS, 14.0f, 1.0f);
                    lv.playSound(null, head.x, head.y, head.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 12.0f, 0.5f);
                    lv.sendParticles(ParticleTypes.FLASH, head.x, head.y, head.z, 1, 0.0, 0.0, 0.0, 0.0);
                }
                if (age % 4 == 0) {
                    lv.playSound(null, imp.x, imp.y, imp.z, SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 12.0f, 0.5f);
                    lv.playSound(null, head.x, head.y, head.z, SoundEvents.BEACON_AMBIENT, SoundSource.PLAYERS, 12.0f, 2.0f);
                }
                if (age % 6 == 0) {
                    lv.playSound(null, imp.x, imp.y, imp.z, SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 10.0f, 0.6f);
                    lv.playSound(null, imp.x, imp.y, imp.z, SoundEvents.GENERIC_BURN, SoundSource.PLAYERS, 10.0f, 0.5f);
                }
                if (age % 2 == 0) {
                    devastate(lv, imp, 11, 5);
                }
                if (age % 4 == 0) {
                    for (LivingEntity e : lv.getEntitiesOfClass(LivingEntity.class, new AABB(imp, imp).inflate(14.0, 18.0, 14.0),
                            x -> MagicUtil.canHurt(x, player))) {
                        e.invulnerableTime = 0;
                        MagicManager.hurtNoCharge(e, lv.damageSources().indirectMagic(player, player), 120.0f);
                        e.push(0.0, 0.9, 0.0);
                        e.hurtMarked = true;
                        e.setSecondsOnFire(6);
                    }
                }
                if (age % 10 == 0) {
                    // cerca del impacto el resplandor ciega a todos
                    for (Player victim : lv.getEntitiesOfClass(Player.class, new AABB(imp, imp).inflate(16.0, 20.0, 16.0),
                            v -> !com.jetvalley.magiaclover.magic.Party.friendly(v, player))) {
                        victim.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0, false, false));
                    }
                }
                lv.sendParticles(ParticleTypes.EXPLOSION, imp.x, imp.y + 1.0, imp.z, 3, 4.0, 1.0, 4.0, 0.0);
                if (age % 6 == 0) {
                    lv.sendParticles(ParticleTypes.EXPLOSION_EMITTER, imp.x, imp.y + 1.0, imp.z, 1, 0.0, 0.0, 0.0, 0.0);
                }
                lv.sendParticles(ParticleTypes.LAVA, imp.x, imp.y + 1.0, imp.z, 8, 4.0, 1.0, 4.0, 0.0);
                lv.sendParticles(ParticleTypes.END_ROD, imp.x, imp.y + 2.0, imp.z, 20, 4.0, 3.0, 4.0, 0.4);
                if (age == SunflowerPath.BEAM1 - 15) {
                    lv.playSound(null, imp.x, imp.y, imp.z, ModSounds.GIRASOL_POWERDOWN.get(), SoundSource.PLAYERS, 14.0f, 1.0f);
                    lv.playSound(null, head.x, head.y, head.z, SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), SoundSource.PLAYERS, 12.0f, 0.5f);
                }
            }

            // Renacer: la tierra herida florece y el bioma cambia a bosque de flores
            if (age >= SunflowerPath.BEAM1 + 8 && age < SunflowerPath.BEAM1 + 68 && age % 3 == 0) {
                int rr = 4 + (age - SunflowerPath.BEAM1 - 8) / 2;
                regrow(lv, pos, Math.min(rr, 34));
                if (age == SunflowerPath.BEAM1 + 8) {
                    lv.playSound(null, pos.x, pos.y, pos.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 10.0f, 0.6f);
                    lv.playSound(null, pos.x, pos.y, pos.z, SoundEvents.BONE_MEAL_USE, SoundSource.PLAYERS, 10.0f, 0.7f);
                    changeBiome(lv, pos, 40, net.minecraft.world.level.biome.Biomes.FLOWER_FOREST);
                }
            }

            // Pétalos curativos
            if (age >= SunflowerPath.BEAM1 + 5) {
                for (int i = 0; i < 12; i++) {
                    double ox = (lv.random.nextDouble() - 0.5) * 60.0;
                    double oz = (lv.random.nextDouble() - 0.5) * 60.0;
                    lv.sendParticles(ParticleTypes.CHERRY_LEAVES, pos.x + ox, pos.y + 6.0 + lv.random.nextDouble() * 30.0,
                            pos.z + oz, 1, 0.0, 0.0, 0.0, 0.0);
                }
                if (age % 20 == 0) {
                    for (Player ally : lv.getEntitiesOfClass(Player.class, new AABB(pos, pos).inflate(30.0, 20.0, 30.0), p -> com.jetvalley.magiaclover.magic.Party.friendly(p, player))) {
                        MagicManager.healAlly(player, ally, 3.0f, false);
                        ally.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 0));
                        lv.sendParticles(ParticleTypes.HEART, ally.getX(), ally.getY() + 1.8, ally.getZ(), 3, 0.3, 0.2, 0.3, 0.0);
                    }
                }
            }
        });
        return def.cooldown;
    }

    /** Cubre de hierba y flores el terreno quemado cerca del centro, en un anillo del radio indicado. */
    private static void regrow(ServerLevel level, Vec3 center, int radius) {
        if (com.jetvalley.magiaclover.world.DungeonManager.isDungeonDim(level.dimension())) {
            return; // en las mazmorras las ultimates no modifican el mapa
        }
        if (!level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) {
            return;
        }
        int cx = Mth.floor(center.x);
        int cz = Mth.floor(center.z);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        Block[] flowers = {Blocks.DANDELION, Blocks.POPPY, Blocks.PINK_TULIP, Blocks.OXEYE_DAISY, Blocks.CORNFLOWER, Blocks.ALLIUM, Blocks.AZURE_BLUET};
        for (int i = 0; i < radius * 14; i++) {
            double a = level.random.nextDouble() * Math.PI * 2;
            double d = Math.sqrt(level.random.nextDouble()) * radius;
            int x = cx + (int) (Math.cos(a) * d);
            int z = cz + (int) (Math.sin(a) * d);
            int y = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1;
            pos.set(x, y, z);
            BlockState st = level.getBlockState(pos);
            if (st.is(Blocks.BLACKSTONE) || st.is(Blocks.MAGMA_BLOCK) || st.is(Blocks.COARSE_DIRT) || st.is(Blocks.COAL_BLOCK)
                    || st.is(Blocks.BLACK_CONCRETE) || st.is(Blocks.GRAY_CONCRETE) || st.is(Blocks.DEEPSLATE) || st.is(Blocks.DIRT)
                    || st.is(Blocks.SAND) || st.is(Blocks.GRAVEL) || st.is(Blocks.SNOW_BLOCK) || st.is(Blocks.STONE)) {
                level.setBlock(pos, Blocks.GRASS_BLOCK.defaultBlockState(), 3);
                pos.set(x, y + 1, z);
                if (level.getBlockState(pos).isAir() && level.random.nextInt(3) == 0) {
                    level.setBlock(pos, flowers[level.random.nextInt(flowers.length)].defaultBlockState(), 3);
                }
                level.sendParticles(ParticleTypes.HAPPY_VILLAGER, x + 0.5, y + 1.2, z + 0.5, 2, 0.3, 0.3, 0.3, 0.0);
            }
        }
    }

    /** Cambia el bioma de una zona circular (columna completa) y lo reenvía a los clientes. */
    private static void changeBiome(ServerLevel level, Vec3 center, int radius, net.minecraft.resources.ResourceKey<net.minecraft.world.level.biome.Biome> key) {
        if (com.jetvalley.magiaclover.world.DungeonManager.isDungeonDim(level.dimension())) {
            return; // en las mazmorras las ultimates no modifican el mapa
        }
        var holder = level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.BIOME).getHolderOrThrow(key);
        int cx = Mth.floor(center.x);
        int cz = Mth.floor(center.z);
        java.util.Set<net.minecraft.world.level.chunk.ChunkAccess> chunks = new java.util.HashSet<>();
        for (int x = cx - radius; x <= cx + radius; x += 4) {
            for (int z = cz - radius; z <= cz + radius; z += 4) {
                if ((x - cx) * (x - cx) + (z - cz) * (z - cz) > radius * radius) {
                    continue;
                }
                var chunk = level.getChunk(x >> 4, z >> 4);
                for (int y = level.getMinBuildHeight(); y < level.getMaxBuildHeight(); y += 4) {
                    @SuppressWarnings("unchecked")
                    var biomes = (net.minecraft.world.level.chunk.PalettedContainer<net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome>>)
                            chunk.getSection(chunk.getSectionIndex(y)).getBiomes();
                    biomes.set((x & 15) >> 2, (y >> 2) & 3, (z & 15) >> 2, holder);
                }
                chunk.setUnsaved(true);
                chunks.add(chunk);
            }
        }
        level.getChunkSource().chunkMap.resendBiomesForChunks(new java.util.ArrayList<>(chunks));
    }

    /** Cráter corrosivo: profundidades alternas 3,4,1,2, más hondo al centro, suelo ennegrecido y sin rastro de construcciones. */
    private static void corrode(ServerLevel level, Vec3 center, int radius) {
        if (com.jetvalley.magiaclover.world.DungeonManager.isDungeonDim(level.dimension())) {
            return; // en las mazmorras las ultimates no modifican el mapa
        }
        if (!level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) {
            return;
        }
        int cx = Mth.floor(center.x);
        int cz = Mth.floor(center.z);
        int r2 = radius * radius;
        int[] pattern = {3, 4, 1, 2};
        Block[] dark = {Blocks.COAL_BLOCK, Blocks.BLACK_CONCRETE, Blocks.DEEPSLATE, Blocks.GRAY_CONCRETE, Blocks.BLACKSTONE};
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        final int wide = radius + 14;
        for (int dx = -wide; dx <= wide; dx++) {
            for (int dz = -wide; dz <= wide; dz++) {
                int d2 = dx * dx + dz * dz;
                if (d2 > wide * wide) {
                    continue;
                }
                int x = cx + dx;
                int z = cz + dz;
                int top = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, x, z) - 1;
                clearPlants(level, x, top, z, pos);
                if (d2 > r2) {
                    continue;
                }
                float f = 1.0f - d2 / (float) r2;
                int ring = Math.floorMod((int) Math.floor(Math.sqrt(d2) / 2.0), 4);
                int depth = Math.round(pattern[ring] * (float) Math.sqrt(f) * (0.4f + 0.6f * f));
                int bottom = top - depth;
                for (int y = top; y > bottom; y--) {
                    pos.set(x, y, z);
                    BlockState st = level.getBlockState(pos);
                    if (st.isAir() || st.getDestroySpeed(level, pos) < 0 || level.getBlockEntity(pos) != null) {
                        continue;
                    }
                    level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2 | 16);
                }
                pos.set(x, bottom, z);
                BlockState st = level.getBlockState(pos);
                if (f > 0.05f && !st.isAir() && st.getDestroySpeed(level, pos) >= 0 && level.getBlockEntity(pos) == null) {
                    level.setBlock(pos, dark[level.random.nextInt(dark.length)].defaultBlockState(), 2 | 16);
                }
            }
        }
    }


    /**
     * Cráter de la Noche de Mil Alas: un pozo enorme (radio 30, hasta 34 de profundidad) que se abre en ondas desde el centro,
     * lleno de ácido, con grietas que se arrastran hacia afuera, escombros volando y rayos por todas partes.
     */
    private static void grantAcidImmunity(ServerPlayer owner) {
        java.util.Set<ServerPlayer> who = new java.util.LinkedHashSet<>();
        who.add(owner);
        who.addAll(com.jetvalley.magiaclover.magic.Party.onlineMembers(owner));
        for (ServerPlayer p : who) {
            com.jetvalley.magiaclover.block.AcidBlock.grantImmunity(p);
            p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE, com.jetvalley.magiaclover.block.AcidBlock.IMMUNITY_TICKS, 0, false, false, true));
            p.displayClientMessage(net.minecraft.network.chat.Component.literal("\u00a7a\u2698 Inmune al \u00e1cido durante 1 minuto"), true);
        }
    }

    private static void acidPit(ServerLevel level, Vec3 center, ServerPlayer owner) {
        if (com.jetvalley.magiaclover.world.DungeonManager.isDungeonDim(level.dimension())) {
            return; // en las mazmorras las ultimates no modifican el mapa
        }
        if (!level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) {
            return;
        }
        final int R = 30;
        final int DEPTH = 34;
        final int cx = Mth.floor(center.x);
        final int cz = Mth.floor(center.z);
        final int ground = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, cx, cz) - 1;
        final int fillY = ground - 6;
        final Block[] lining = {Blocks.BLACKSTONE, Blocks.MAGMA_BLOCK, Blocks.COAL_BLOCK, Blocks.DEEPSLATE, Blocks.CRYING_OBSIDIAN};
        final BlockState acid = com.jetvalley.magiaclover.registry.ModFluids.ACID_BLOCK.get().defaultBlockState();
        final double[] crackAng = new double[9];
        final int[] crackLen = new int[9];
        for (int i = 0; i < 9; i++) {
            crackAng[i] = (i + level.random.nextDouble() * 0.8) * Math.PI * 2.0 / 9.0;
            crackLen[i] = 40 + level.random.nextInt(30);
        }
        // escombros que salen disparados
        for (int i = 0; i < 46; i++) {
            double a = level.random.nextDouble() * Math.PI * 2.0;
            double r = 6 + level.random.nextDouble() * 18;
            BlockPos from = new BlockPos(cx + (int) (Math.cos(a) * r), ground + 2, cz + (int) (Math.sin(a) * r));
            if (level.getBlockState(from).isAir()) {
                net.minecraft.world.entity.item.FallingBlockEntity fb = net.minecraft.world.entity.item.FallingBlockEntity.fall(level, from,
                        i % 3 == 0 ? Blocks.MAGMA_BLOCK.defaultBlockState() : Blocks.BLACKSTONE.defaultBlockState());
                fb.setDeltaMovement(Math.cos(a) * 0.5, 1.3 + level.random.nextDouble() * 1.2, Math.sin(a) * 0.5);
                fb.dropItem = false;
                fb.time = 1;
            }
        }
        ZoneManager.add(level, () -> center, 90, (lv, pos, age) -> {
            BlockPos.MutableBlockPos bp = new BlockPos.MutableBlockPos();
            // 1) el pozo se abre en ondas hacia afuera (40 ticks)
            if (age < 40) {
                double r0 = age * (double) R / 40.0;
                double r1 = (age + 1) * (double) R / 40.0;
                int ri = (int) Math.ceil(r1);
                for (int dx = -ri; dx <= ri; dx++) {
                    for (int dz = -ri; dz <= ri; dz++) {
                        double d = Math.sqrt(dx * dx + dz * dz);
                        if (d < r0 || d >= r1 || d > R) {
                            continue;
                        }
                        int x = cx + dx;
                        int z = cz + dz;
                        int top = lv.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, x, z) - 1;
                        clearPlants(lv, x, top, z, bp);
                        double f = 1.0 - (d / R) * (d / R);
                        int depth = (int) Math.round(DEPTH * Math.pow(f, 1.25)) + lv.random.nextInt(3) - 1;
                        if (depth < 1) {
                            continue;
                        }
                        int bottom = Math.max(lv.getMinBuildHeight() + 2, top - depth);
                        for (int y = top; y > bottom; y--) {
                            bp.set(x, y, z);
                            BlockState st = lv.getBlockState(bp);
                            if (st.getDestroySpeed(lv, bp) < 0 || lv.getBlockEntity(bp) != null) {
                                continue;
                            }
                            lv.setBlock(bp, y <= fillY ? acid : Blocks.AIR.defaultBlockState(), 2 | 16);
                        }
                        bp.set(x, bottom, z);
                        BlockState st = lv.getBlockState(bp);
                        if (st.getDestroySpeed(lv, bp) >= 0 && lv.getBlockEntity(bp) == null) {
                            lv.setBlock(bp, lining[lv.random.nextInt(lining.length)].defaultBlockState(), 2 | 16);
                        }
                    }
                }
                if (age % 3 == 0) {
                    lv.playSound(null, pos.x, pos.y, pos.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 12.0f, 0.5f + 0.01f * age);
                    lv.sendParticles(ParticleTypes.LARGE_SMOKE, pos.x + Math.cos(age) * r0, pos.y + 2, pos.z + Math.sin(age) * r0, 18, 2.0, 1.0, 2.0, 0.1);
                    lv.sendParticles(ParticleTypes.LAVA, pos.x, pos.y + 4, pos.z, 6, r0 * 0.6, 2.0, r0 * 0.6, 0.0);
                }
            }
            // 2) grietas que corren hacia afuera, escupen magma y se quedan abiertas
            if (age >= 8 && age < 48) {
                int d = (age - 8) * 2 + 24;
                for (int i = 0; i < crackAng.length; i++) {
                    if (d > crackLen[i]) {
                        continue;
                    }
                    for (int step = d; step < d + 2; step++) {
                        int x = cx + (int) Math.round(Math.cos(crackAng[i] + 0.04 * Math.sin(step * 0.3)) * step);
                        int z = cz + (int) Math.round(Math.sin(crackAng[i] + 0.04 * Math.sin(step * 0.3)) * step);
                        int top = lv.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, x, z) - 1;
                        clearPlants(lv, x, top, z, bp);
                        for (int w = -1; w <= 0; w++) {
                            for (int y = top; y > top - 4; y--) {
                                bp.set(x + w, y, z);
                                BlockState st = lv.getBlockState(bp);
                                if (st.getDestroySpeed(lv, bp) >= 0 && lv.getBlockEntity(bp) == null) {
                                    lv.setBlock(bp, y == top - 3 ? Blocks.MAGMA_BLOCK.defaultBlockState() : Blocks.AIR.defaultBlockState(), 2 | 16);
                                }
                            }
                        }
                        if (step % 4 == 0) {
                            lv.sendParticles(ParticleTypes.LAVA, x, top + 1, z, 3, 0.4, 0.3, 0.4, 0.0);
                            lv.sendParticles(ParticleTypes.LARGE_SMOKE, x, top + 1, z, 2, 0.4, 0.3, 0.4, 0.02);
                        }
                    }
                }
            }
            // 3) rayos y burbujas de ácido
            if (age % 4 == 0 && age < 80) {
                double a = lv.random.nextDouble() * Math.PI * 2.0;
                double r = 6 + lv.random.nextDouble() * 55;
                int x = cx + (int) (Math.cos(a) * r);
                int z = cz + (int) (Math.sin(a) * r);
                net.minecraft.world.entity.LightningBolt bolt = net.minecraft.world.entity.EntityType.LIGHTNING_BOLT.create(lv);
                if (bolt != null) {
                    double by = lv.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, x, z);
                    bolt.moveTo(x + 0.5, by, z + 0.5);
                    // solo visual: el daño lo aplicamos nosotros para no herir a los aliados del grupo
                    bolt.setVisualOnly(true);
                    lv.addFreshEntity(bolt);
                    for (LivingEntity hitE : lv.getEntitiesOfClass(LivingEntity.class, new AABB(x + 0.5, by, z + 0.5, x + 0.5, by, z + 0.5).inflate(3.0, 6.0, 3.0),
                            q -> MagicUtil.canHurt(q, owner))) {
                        hitE.hurt(lv.damageSources().indirectMagic(owner, owner), 8.0f);
                        hitE.setSecondsOnFire(3);
                    }
                }
            }
            if (age >= 30 && age % 2 == 0) {
                for (int i = 0; i < 12; i++) {
                    double a = lv.random.nextDouble() * Math.PI * 2.0;
                    double r = Math.sqrt(lv.random.nextDouble()) * (R - 3);
                    lv.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.x + Math.cos(a) * r, fillY + 1.2, pos.z + Math.sin(a) * r, 1, 0.2, 0.3, 0.2, 0.0);
                    lv.sendParticles(ParticleTypes.SPORE_BLOSSOM_AIR, pos.x + Math.cos(a) * r, fillY + 1.5, pos.z + Math.sin(a) * r, 1, 0.3, 0.6, 0.3, 0.0);
                }
            }
        });
    }

    /**
     * Noche de Mil Alas: cae la noche sobre un área enorme, miles de cuervos la recorren, un círculo se abre en el cielo
     * y un cuervo colosal de pura magia se lanza contra el suelo, dejando un cráter corrosivo.
     */
    public static int noche(ServerPlayer player, PlayerMagic magic, SpellDef def) {
        ServerLevel level = player.serverLevel();
        final double radius = 90.0;
        final int duration = 320;
        final int DIVE = 200;
        final int IMPACT = 228;
        final Vec3 origin = player.position();
        final long savedTime = level.getDayTime();
        com.jetvalley.magiaclover.network.SpellFxPacket.send(level, "noche_mil_alas", origin, origin, duration);

        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, duration, 2));
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, duration, 1));
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, duration, 4));
        player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, duration, 0));
        level.playSound(null, player.blockPosition(), ModSounds.NOCHE_WINGS.get(), SoundSource.PLAYERS, 10.0f, 1.0f);
        level.playSound(null, player.blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.PLAYERS, 6.0f, 0.5f);
        level.playSound(null, player.blockPosition(), ModSounds.CROW_FLOCK.get(), SoundSource.PLAYERS, 6.0f, 0.7f);

        ZoneManager.add(level, () -> origin, duration, (lv, pos, age) -> {
            AABB area = new AABB(pos, pos).inflate(radius, 40.0, radius);
            // Cae la noche (sin oscurecer del todo)
            if (age % 20 == 0) {
                lv.setDayTime(age < duration - 20 ? 13500 : savedTime + duration);
            }
            // Cuervos por toda el área
            for (int i = 0; i < 14; i++) {
                double ang = lv.random.nextDouble() * Math.PI * 2.0;
                double r = Math.sqrt(lv.random.nextDouble()) * radius;
                lv.sendParticles(i % 3 == 0 ? PURPLE : BLACK, pos.x + Math.cos(ang) * r, pos.y + 2 + lv.random.nextDouble() * 24.0,
                        pos.z + Math.sin(ang) * r, 1, 0.0, 0.0, 0.0, 0.0);
            }
            if (age % 10 == 0 && age < IMPACT + 2) {
                for (LivingEntity e : lv.getEntitiesOfClass(LivingEntity.class, area, x -> MagicUtil.canHurt(x, player))) {
                    if (e.position().subtract(pos).horizontalDistanceSqr() < radius * radius) {
                        // aturdimiento: nadie puede huir de la noche (inmóvil, sin saltar, brillando)
                        e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 9, false, true));
                        e.addEffect(new MobEffectInstance(MobEffects.JUMP, 30, 128, false, false));
                        e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 30, 0, false, false));
                        e.setDeltaMovement(0.0, Math.min(0.0, e.getDeltaMovement().y), 0.0);
                        e.hurtMarked = true;
                        if (e instanceof net.minecraft.world.entity.Mob mob) {
                            mob.getNavigation().stop();
                        }
                        if (age % 20 == 0 && age < DIVE) {
                            MagicManager.hurtNoCharge(e, lv.damageSources().indirectMagic(player, player), 2.5f);
                            e.invulnerableTime = 0;
                        }
                    }
                }
            }
            if (age % 40 == 5 && age < DIVE) {
                lv.playSound(null, player.blockPosition(), ModSounds.CROW_FLOCK.get(), SoundSource.PLAYERS, 8.0f, 0.8f);
            }
            if (age == 90) {
                lv.playSound(null, player.blockPosition(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.PLAYERS, 8.0f, 0.5f);
            }
            // Un croar larguísimo y grave mientras el cuervo gigante se lanza
            if (age >= DIVE && age < IMPACT && age % 7 == 0) {
                lv.playSound(null, pos.x, pos.y + 20, pos.z, ModSounds.CROW_CAW.get(), SoundSource.PLAYERS, 12.0f, 0.3f);
                lv.playSound(null, pos.x, pos.y + 20, pos.z, SoundEvents.ENDER_DRAGON_GROWL, SoundSource.PLAYERS, 12.0f, 0.4f);
            }
            if (age == IMPACT) {
                grantAcidImmunity(player);
                acidPit(lv, pos, player);
                changeBiome(lv, pos, 36, net.minecraft.world.level.biome.Biomes.BASALT_DELTAS);
                lv.playSound(null, pos.x, pos.y, pos.z, ModSounds.NOCHE_IMPACT.get(), SoundSource.PLAYERS, 16.0f, 1.0f);
                lv.playSound(null, pos.x, pos.y, pos.z, SoundEvents.WITHER_DEATH, SoundSource.PLAYERS, 14.0f, 0.5f);
                lv.playSound(null, pos.x, pos.y, pos.z, ModSounds.CROW_OMEN.get(), SoundSource.PLAYERS, 14.0f, 0.4f);
                lv.sendParticles(ParticleTypes.EXPLOSION_EMITTER, pos.x, pos.y + 1.0, pos.z, 6, 5.0, 1.0, 5.0, 0.0);
                for (int i = 0; i < 160; i++) {
                    double a = i * Math.PI * 2.0 / 160.0;
                    for (double r = 4.0; r <= 30.0; r += 6.0) {
                        lv.sendParticles(i % 2 == 0 ? BLACK : PURPLE, pos.x + Math.cos(a) * r, pos.y + 1.0,
                                pos.z + Math.sin(a) * r, 1, 0.0, 0.4, 0.0, 0.05);
                    }
                }
                for (LivingEntity e : lv.getEntitiesOfClass(LivingEntity.class, new AABB(pos, pos).inflate(radius, 30.0, radius),
                        x -> MagicUtil.canHurt(x, player))) {
                    e.invulnerableTime = 0;
                    double dist = Math.sqrt((e.getX() - pos.x) * (e.getX() - pos.x) + (e.getZ() - pos.z) * (e.getZ() - pos.z));
                    // devastador en el centro (300) y aún enorme en el borde de la noche (80)
                    float dmg = (float) Math.max(80.0, Math.min(300.0, 300.0 - (dist - 22.0) * 6.5));
                    MagicManager.hurtNoCharge(e, lv.damageSources().indirectMagic(player, player), dmg);
                    e.addEffect(new MobEffectInstance(MobEffects.WITHER, 160, 1));
                    e.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 200, 0));
                    Vec3 push = e.position().subtract(pos).multiply(1, 0, 1);
                    if (push.lengthSqr() > 1.0E-4) {
                        push = push.normalize().scale(1.2);
                    }
                    e.push(push.x, 0.8, push.z);
                    e.hurtMarked = true;
                }
            }
        });
        return def.cooldown;
    }

    private UltimateSpells() {
    }
}
