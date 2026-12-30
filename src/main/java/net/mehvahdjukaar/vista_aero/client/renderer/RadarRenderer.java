package net.mehvahdjukaar.vista_aero.client.renderer;

import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.mehvahdjukaar.vista_aero.VistaAeroClient;
import net.mehvahdjukaar.vista_aero.common.radar.RadarBlockEntity;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.block.state.BlockState;

public class RadarRenderer extends KineticBlockEntityRenderer<RadarBlockEntity> {

    public RadarRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    protected SuperByteBuffer getRotatedModel(RadarBlockEntity be, BlockState state) {
        return CachedBuffers.partial(VistaAeroClient.RADAR_DISH, state);
    }

    @Override
    protected RenderType getRenderType(RadarBlockEntity be, BlockState state) {
        return RenderType.translucent();
    }
}