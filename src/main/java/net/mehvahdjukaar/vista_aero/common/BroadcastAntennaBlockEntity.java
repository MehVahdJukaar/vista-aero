package net.mehvahdjukaar.vista_aero.common;

import dev.ryanhcode.sable.Sable;
import net.mehvahdjukaar.vista.common.cable.CableNetwork;
import net.mehvahdjukaar.vista_aero.VistaAero;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RodBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.*;

public class BroadcastAntennaBlockEntity extends BlockEntity {

    private static final float PARTICLE_SPEED = 0.08f;
    private static final int BASE_RANGE = 64;
    private static final int RANGE_PER_ROD = 32;
    private static final int MAX_RODS = 8;
    //TODO:make configurable

    private static final Map<Level, Set<BroadcastAntennaBlockEntity>> LOADED = new WeakHashMap<>();

    private int range = BASE_RANGE;

    public BroadcastAntennaBlockEntity(BlockPos pos, BlockState state) {
        super(VistaAero.BROADCAST_ANTENNA_TILE.get(), pos, state);
    }

    public static List<BlockPos> getAntennasInRange(Level level, BlockPos pos) {
        int ownRange = BASE_RANGE;
        if (level.getBlockEntity(pos) instanceof BroadcastAntennaBlockEntity t) {
            ownRange = t.range;
        }
        return getAntennasInRange(level, pos, ownRange);
    }

    //TODO: bind like create with items
    private static List<BlockPos> getAntennasInRange(Level level, BlockPos pos, int ownRange) {
        List<BlockPos> found = new ArrayList<>();
        for (BroadcastAntennaBlockEntity other : LOADED.getOrDefault(level, Set.of())) {
            double distSq = Sable.HELPER.distanceSquaredWithSubLevels(level, Vec3.atCenterOf(pos), Vec3.atCenterOf(other.worldPosition));
            //    if (other.equals(pos)) continue;
            double maxDist = Math.max(ownRange, other.range);
            if (distSq <= maxDist * maxDist) {
                found.add(other.worldPosition);
            }
        }
        return found;
    }

    private int countRods() {
        Direction facing = getBlockState().getValue(BroadcastAntennaBlock.FACING);
        int rods = 0;
        while (rods < MAX_RODS) {
            BlockState above = level.getBlockState(worldPosition.relative(facing, rods + 1));
            if (!(above.getBlock() instanceof RodBlock) || above.getValue(RodBlock.FACING).getAxis() != facing.getAxis()) {
                break;
            }
            rods++;
        }
        return rods;
    }

    private void updateRange() {
        int newRange = BASE_RANGE + RANGE_PER_ROD * countRods();
        if (newRange == range) {
            return;
        }

        markLinkedChanged();
        range = newRange;
        markLinkedChanged();
    }

    @Override
    public void setLevel(Level level) {
        super.setLevel(level);
        if (level.isClientSide) return;
        LOADED.computeIfAbsent(level, l -> new HashSet<>()).add(this);
        markLinkedChanged();
    }

    //also runs on chunk unload
    @Override
    public void setRemoved() {
        super.setRemoved();
        if (level == null || level.isClientSide) return;
        Set<BroadcastAntennaBlockEntity> l = LOADED.get(level);
        if (l != null) {
            l.remove(this);
        }

        markLinkedChanged();
    }

    private void markLinkedChanged() {
        CableNetwork.markChanged(level, worldPosition);
        for (BlockPos p : getAntennasInRange(level, worldPosition, range)) {
            CableNetwork.markChanged(level, p);
        }
    }

    private void spawnWaves() {
        Direction facing = getBlockState().getValue(BroadcastAntennaBlock.FACING);
        float height = countRods() + 0.4f;
        Vec3 pos = Vec3.atCenterOf(worldPosition).relative(facing, 0.3);
        level.addParticle(VistaAero.ANTENNA_WAVE.get(), pos.x, pos.y, pos.z,
                height, PARTICLE_SPEED, facing.get3DDataValue());
    }

    public static void tick(Level level, BlockPos pos, BlockState state, BroadcastAntennaBlockEntity tile) {
        if (level.isClientSide) {
            if (level.getGameTime() % 12 == 0) tile.spawnWaves();
        } else if (level.getGameTime() % 10 == 0) {
            tile.updateRange();
        }
    }
}
