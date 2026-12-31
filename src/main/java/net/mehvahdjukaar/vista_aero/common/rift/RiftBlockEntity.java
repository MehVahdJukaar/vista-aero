package net.mehvahdjukaar.vista_aero.common.rift;

import net.mehvahdjukaar.vista_aero.VistaAero;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.UUID;

public class RiftBlockEntity extends BlockEntity {

    private final UUID id = UUID.randomUUID();

    public RiftBlockEntity(BlockPos pos, BlockState state) {
        super(VistaAero.RIFT_TILE.get(), pos, state);
    }

    public UUID getId() {
        return id;
    }
}
