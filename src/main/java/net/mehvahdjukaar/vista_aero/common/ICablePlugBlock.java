package net.mehvahdjukaar.vista_aero.common;

import dev.ryanhcode.sable.api.block.BlockSubLevelAssemblyListener;
import net.mehvahdjukaar.vista.common.cable.ICableNode;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.state.BlockState;

public interface ICablePlugBlock extends EntityBlock, ICableNode, BlockSubLevelAssemblyListener {
    @Override
    default void beforeMove(ServerLevel originLevel, ServerLevel newLevel, BlockState newState, BlockPos oldPos, BlockPos newPos) {
        if (newLevel.getBlockEntity(oldPos) instanceof CablePlugBlockEntity be) {
            be.beforeMove();
        }
    }

    @Override
    default void afterMove(ServerLevel oldLevel, ServerLevel newLevel, BlockState state, BlockPos oldPos, BlockPos newPos) {
        if (newLevel.getBlockEntity(newPos) instanceof CablePlugBlockEntity be) {
            be.onMoved(oldPos);
        }
    }
}
