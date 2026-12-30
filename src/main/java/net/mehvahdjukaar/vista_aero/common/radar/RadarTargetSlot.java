package net.mehvahdjukaar.vista_aero.common.radar;

import com.simibubi.create.foundation.blockEntity.behaviour.CenteredSideValueBoxTransform;
import net.createmod.catnip.math.VecHelper;
import net.minecraft.world.phys.Vec3;

public class RadarTargetSlot extends CenteredSideValueBoxTransform {
    public RadarTargetSlot() {
        super((state, dir) -> dir.getAxis().isHorizontal());
    }

    @Override
    protected Vec3 getSouthLocation() {
        return VecHelper.voxelSpace(8, 3, 15.75);
    }

    @Override
    public float getScale() {
        return 0.35f;
    }
}
