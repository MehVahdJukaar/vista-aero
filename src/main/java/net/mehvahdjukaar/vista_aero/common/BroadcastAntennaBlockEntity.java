package net.mehvahdjukaar.vista_aero.common;

import dev.ryanhcode.sable.Sable;
import net.mehvahdjukaar.vista.common.cable.CableNetwork;
import net.mehvahdjukaar.vista_aero.VistaAero;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.*;

public class BroadcastAntennaBlockEntity extends BlockEntity {

    private static final float PARTICLE_SPEED = 0.08f;
    private static final double RANGE = 64;

    private static final Map<Level, Set<BlockPos>> LOADED = new WeakHashMap<>();

    public BroadcastAntennaBlockEntity(BlockPos pos, BlockState state) {
        super(VistaAero.BROADCAST_ANTENNA_TILE.get(), pos, state);
    }

    public static List<BlockPos> getAntennasInRange(Level level, BlockPos pos) {
        List<BlockPos> found = new ArrayList<>();
        for (BlockPos other : LOADED.getOrDefault(level, Set.of())) {
            double distSq = Sable.HELPER.distanceSquaredWithSubLevels(level, Vec3.atCenterOf(pos), Vec3.atCenterOf(other));
            //    if (other.equals(pos)) continue;
            if (distSq <= RANGE * RANGE) found.add(other);
        }
        return found;
    }

    @Override
    public void setLevel(Level level) {
        super.setLevel(level);
        if (level.isClientSide) return;
        LOADED.computeIfAbsent(level, l -> new HashSet<>()).add(worldPosition);
        markLinkedChanged();
    }

    //also runs on chunk unload
    @Override
    public void setRemoved() {
        super.setRemoved();
        if (level == null || level.isClientSide) return;
        Set<BlockPos> loaded = LOADED.get(level);
        if (loaded != null) loaded.remove(worldPosition);

        markLinkedChanged();
    }

    private void markLinkedChanged() {
        CableNetwork.markChanged(level, worldPosition);
        for (BlockPos p : getAntennasInRange(level, worldPosition)) {
            CableNetwork.markChanged(level, p);
        }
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
