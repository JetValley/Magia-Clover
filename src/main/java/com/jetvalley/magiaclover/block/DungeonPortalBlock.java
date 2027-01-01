package com.jetvalley.magiaclover.block;

import com.jetvalley.magiaclover.world.DungeonManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Portal translúcido y animado. theme 0 = Plantas (verde), 1 = Cuervos (violeta). */
public class DungeonPortalBlock extends Block {
    public static final IntegerProperty THEME = IntegerProperty.create("theme", 0, 5);

    public DungeonPortalBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(THEME, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(THEME);
    }

    @Override
    public VoxelShape getShape(BlockState s, BlockGetter g, BlockPos p, CollisionContext c) {
        return Shapes.block();
    }

    @Override
    public VoxelShape getVisualShape(BlockState s, BlockGetter g, BlockPos p, CollisionContext c) {
        return Shapes.empty();
    }

    @Override
    public RenderShape getRenderShape(BlockState s) {
        return RenderShape.MODEL;
    }

    @Override
    public float getShadeBrightness(BlockState s, BlockGetter g, BlockPos p) {
        return 1.0f;
    }

    @Override
    public boolean propagatesSkylightDown(BlockState s, BlockGetter g, BlockPos p) {
        return true;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (level.isClientSide || !(entity instanceof ServerPlayer sp) || sp.isSpectator()) {
            return;
        }
        long now = level.getGameTime();
        long cd = sp.getPersistentData().getLong("magia_portal_cd");
        if (now < cd) {
            return;
        }
        if (!DungeonManager.isDungeonDim(sp.level().dimension()) && DungeonManager.portalBanned(sp)) {
            return;
        }
        sp.getPersistentData().putLong("magia_portal_cd", now + 60);
        DungeonManager.usePortal(sp, pos, state.getValue(THEME));
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource r) {
        boolean crows = state.getValue(THEME) == 1;
        boolean bolt = state.getValue(THEME) == 2;
        boolean shin = state.getValue(THEME) == 3;
        boolean casino = state.getValue(THEME) == 4;
        boolean sea = state.getValue(THEME) == 5;
        for (int i = 0; i < 2; i++) {
            level.addParticle(sea ? ParticleTypes.BUBBLE : casino ? ParticleTypes.CRIMSON_SPORE : shin ? ParticleTypes.CRIMSON_SPORE : bolt ? ParticleTypes.ELECTRIC_SPARK : crows ? ParticleTypes.PORTAL : ParticleTypes.SPORE_BLOSSOM_AIR, pos.getX() + r.nextDouble(), pos.getY() + r.nextDouble(), pos.getZ() + r.nextDouble(),
                    (r.nextDouble() - 0.5) * 0.2, 0.1 + r.nextDouble() * 0.2, (r.nextDouble() - 0.5) * 0.2);
        }
        if (r.nextInt(8) == 0) {
            level.addParticle(sea ? ParticleTypes.GLOW : casino ? ParticleTypes.WAX_ON : shin ? ParticleTypes.FLAME : bolt ? ParticleTypes.END_ROD : crows ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.HAPPY_VILLAGER, pos.getX() + r.nextDouble(), pos.getY() + r.nextDouble(), pos.getZ() + r.nextDouble(), 0, 0.05, 0);
        }
    }
}
