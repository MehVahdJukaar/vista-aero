package net.mehvahdjukaar.vista_aero.client.rift;

import net.mehvahdjukaar.vista.api.client.VistaPass;
import net.mehvahdjukaar.vista.client.textures.perspective.OffAxisViewTexture;
import net.mehvahdjukaar.vista_aero.common.rift.RiftBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.UUID;

public class RiftViewTexture extends OffAxisViewTexture<RiftBlockEntity> {

    public RiftViewTexture(ResourceLocation resourceLocation, int width, int height,
                           UUID id, int recursionDepth, List<UUID> parentChain) {
        super(resourceLocation, width, height, id, recursionDepth, parentChain);
    }

    @Override
    public VistaPass.Kind getPassKind() {
        return VistaPass.Kind.RIFT;
    }

    @Override
    protected ViewPlane getViewPlane(RiftBlockEntity rift, Vec3 eye) {
        Vec3 center = Vec3.atCenterOf(rift.getBlockPos());
        Vec3 look = center.subtract(eye).multiply(1, 0, 1).normalize();
        return new ViewPlane(center, 0.5, 0.5, look, eye, center);
    }

    @Override
    protected Integer getRenderDistanceOverride() {
        if (getRecursionDepth() > 0) return super.getRenderDistanceOverride();
        //has to to match main view or fog wont line up
        return (int) Minecraft.getInstance().gameRenderer.getRenderDistance();
    }
}
