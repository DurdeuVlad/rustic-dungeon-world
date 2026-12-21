package com.dwurdy.dungeonworld;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/** Frame of a portal built with a portal kit. Breaking any part takes the portal down and gives the kit back. */
public final class PortalFrameBlock extends Block {
    public PortalFrameBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        BlockState result = super.playerWillDestroy(level, pos, state, player);
        if (!level.isClientSide) {
            PortalStructure.collapse(level, pos);
            if (!player.isCreative()) {
                popResource(level, pos, new ItemStack(DungeonWorld.PORTAL_KIT.get()));
            }
        }
        return result;
    }
}
