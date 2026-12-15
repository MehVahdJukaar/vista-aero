package net.mehvahdjukaar.vista_aero.common;

import net.mehvahdjukaar.vista_aero.VistaAero;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public class BroadcastAntennaBlockEntity extends BlockEntity {

    private static final float PARTICLE_SPEED = 0.08f;

    public BroadcastAntennaBlockEntity(BlockPos pos, BlockState state) {
        super(VistaAero.BROADCAST_ANTENNA_TILE.get(), pos, state);
    }

    private void spawnWaves() {
        Direction facing = getBlockState().getValue(BroadcastAntennaBlock.FACING);
        float height = 0.4f;
        Vec3 pos = Vec3.atCenterOf(worldPosition).relative(facing, 0.3);
        level.addParticle(VistaAero.ANTENNA_WAVE.get(), pos.x, pos.y, pos.z,
                height, PARTICLE_SPEED, facing.get3DDataValue());
    }

    public static void tick(Level level, BlockPos pos, BlockState state, BroadcastAntennaBlockEntity tile) {
        if (level.getGameTime() % 12 == 0) tile.spawnWaves();
    }
}
