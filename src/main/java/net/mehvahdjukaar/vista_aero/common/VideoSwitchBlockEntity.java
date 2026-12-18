package net.mehvahdjukaar.vista_aero.common;

import net.mehvahdjukaar.vista_aero.VistaAero;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public class VideoSwitchBlockEntity extends CablePlugBlockEntity {

    public VideoSwitchBlockEntity(BlockPos pos, BlockState state) {
        super(VistaAero.VIDEO_SWITCH_TILE.get(), pos, state, 3);
    }

    public Direction getPlugSide(int plug) {
        Direction front = this.getBlockState().getValue(VideoSwitchBlock.FACING).getOpposite();
        return switch (plug) {
            case 1 -> front.getCounterClockWise();
            case 2 -> front.getClockWise();
            default -> front;
        };
    }

    @Override
    public boolean canUsePlug(int plug, Direction side) {
        return this.getPlugSide(plug) == side;
    }

    @Override
    public Vec3 getPreviewPoint(Direction side) {
        return Vec3.atCenterOf(worldPosition)
                .add(Vec3.atLowerCornerOf(side.getNormal()).scale(0.375));
    }

    @Override
    public Vec3 getPlugDir(int plug) {
        return Vec3.atLowerCornerOf(this.getPlugSide(plug).getNormal());
    }

    @Override
    public Vec3 getNormal() {
        return new Vec3(0, 1, 0);
    }

    @Override
    public Vec3 getAttachmentPoint(int plug) {
        return Vec3.atCenterOf(worldPosition)
                .add(0, -0.28125, 0)
                .add(this.getPlugDir(plug).scale(0.375));
    }
}
