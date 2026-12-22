package com.dwurdy.dungeonworld.mixin;

import com.dwurdy.dungeonworld.DungeonWorld;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * A vault or chest at a chunk border looks for comparators in the next chunk, and the game waits for
 * that chunk if it is still generating. With this many structures that froze the server for seconds
 * while players explored, and a chunk that is not generated yet has no comparator to update.
 */
@Mixin(Level.class)
public abstract class ComparatorUpdateMixin {
    @WrapOperation(
        method = "updateNeighbourForOutputSignal",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"),
        require = 0)
    private BlockState dungeonworld$skipUnfinishedChunks(Level level, BlockPos pos, Operation<BlockState> original) {
        if (level instanceof ServerLevel server && DungeonWorld.dungeon(server)
            && server.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4) == null) {
            return Blocks.AIR.defaultBlockState();
        }
        return original.call(level, pos);
    }
}
