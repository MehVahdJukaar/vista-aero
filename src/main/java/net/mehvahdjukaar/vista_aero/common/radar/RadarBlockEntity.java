package net.mehvahdjukaar.vista_aero.common.radar;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import net.mehvahdjukaar.vista_aero.VistaAero;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

public class RadarBlockEntity extends KineticBlockEntity {


    public RadarBlockEntity(BlockPos pos, BlockState state) {
        super(VistaAero.RADAR_TILE.get(), pos, state);
    }
}
