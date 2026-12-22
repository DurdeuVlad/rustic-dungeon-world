package com.dwurdy.dungeonworld;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/** Portal surface. {@code FACING} points at the step; the defaults match portals saved by older versions. */
public final class PortalBlock extends HorizontalDirectionalBlock {
    public static final BooleanProperty CRAFTED = BooleanProperty.create("crafted");
    private static final MapCodec<PortalBlock> CODEC = simpleCodec(PortalBlock::new);

    public PortalBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.SOUTH).setValue(CRAFTED, false));
    }

    @Override
    protected MapCodec<PortalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, CRAFTED);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        boolean inPlane = direction.getAxis() != state.getValue(FACING).getAxis();
        if (state.getValue(CRAFTED) && inPlane && !PortalStructure.partOfCrafted(neighbor)) {
            return Blocks.AIR.defaultBlockState();
        }
        return state;
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (entity instanceof ServerPlayer player) {
            // Moving the player right here would let the game finish this very check at the old
            // coordinates in the dungeon, which generates those chunks on the spot and freezes the server.
            BlockPos portal = pos.immutable();
            player.server.tell(new TickTask(player.server.getTickCount(), () -> {
                if (!player.hasDisconnected() && player.level() == level && level.getBlockState(portal).is(this)) {
                    DungeonWorld.enter(player, portal);
                }
            }));
        }
    }
}
