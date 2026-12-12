package net.mehvahdjukaar.vista_aero;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class VideoCableConnectorBlockEntity extends BlockEntity {
    public VideoCableConnectorBlockEntity(BlockPos pos, BlockState state) {
        super(VistaAero.VIDEO_CABLE_CONNECTOR_TILE.get(), pos, state);
    }
}
