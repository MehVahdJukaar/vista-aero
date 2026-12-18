package net.mehvahdjukaar.vista_aero.common;

import net.mehvahdjukaar.vista_aero.VistaAero;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.phys.Vec3;

public class VideoCableConnectorBlockEntity extends CablePlugBlockEntity {

    public VideoCableConnectorBlockEntity(BlockPos pos, BlockState state) {
        super(VistaAero.VIDEO_CABLE_CONNECTOR_TILE.get(), pos, state, 2);
    }

    @Override
    public Vec3 getPlugDir(int plug) {
        BlockState state = this.getBlockState();
        Direction dir = state.getValue(VideoCableConnectorBlock.FACE) == AttachFace.WALL ?
                Direction.DOWN : state.getValue(VideoCableConnectorBlock.FACING);
        if (plug == 1) dir = dir.getOpposite();
        return Vec3.atLowerCornerOf(dir.getNormal());
    }

    @Override
    public Vec3 getNormal() {
        return Vec3.atLowerCornerOf(VideoCableConnectorBlock.getFacing(this.getBlockState()).getNormal());
    }

    @Override
    public Vec3 getAttachmentPoint(int plug) {
        return Vec3.atCenterOf(worldPosition)
                .add(this.getNormal().scale(-0.28125))
                .add(this.getPlugDir(plug).scale(0.125));
    }
}
