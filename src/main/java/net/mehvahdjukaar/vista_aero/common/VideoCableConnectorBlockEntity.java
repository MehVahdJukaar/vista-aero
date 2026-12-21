package net.mehvahdjukaar.vista_aero.common;

import net.mehvahdjukaar.vista_aero.VistaAero;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public class VideoCableConnectorBlockEntity extends CablePlugBlockEntity {

    public VideoCableConnectorBlockEntity(BlockPos pos, BlockState state) {
        super(VistaAero.VIDEO_CABLE_CONNECTOR_TILE.get(), pos, state, 2);
    }

    @Override
    public Vec3 getPlugDir(int plug) {
        Direction dir = VideoCableConnectorBlock.getPlugDir(this.getBlockState());
        if (plug == 1) dir = dir.getOpposite();
        return Vec3.atLowerCornerOf(dir.getNormal());
    }

    @Override
    public Vec3 getNormal() {
        return Vec3.atLowerCornerOf(this.getBlockState().getValue(VideoCableConnectorBlock.FACING).getNormal());
    }

    @Override
    public Vec3 getAttachmentPoint(int plug) {
        return Vec3.atCenterOf(worldPosition)
                .add(this.getNormal().scale(-0.28125))
                .add(this.getPlugDir(plug).scale(0.125));
    }
}
