package net.mehvahdjukaar.vista_aero.client.rift;

import net.mehvahdjukaar.vista.api.client.VistaPass;
import net.mehvahdjukaar.vista.client.textures.perspective.OffAxisViewTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.UUID;

public class RiftViewTexture extends OffAxisViewTexture<BlockEntity> {

    public RiftViewTexture(ResourceLocation resourceLocation, int width, int height,
                           UUID id, int recursionDepth, List<UUID> parentChain) {
        super(resourceLocation, width, height, id, recursionDepth, parentChain);
    }

    @Override
    public VistaPass.Kind getPassKind() {
        return VistaPass.Kind.RIFT;
    }

    @Override
    protected ViewPlane getViewPlane(BlockEntity rift, Vec3 eye) {
        //TODO
        return null;
    }
}
