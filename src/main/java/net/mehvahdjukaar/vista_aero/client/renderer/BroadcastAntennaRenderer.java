package net.mehvahdjukaar.vista_aero.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.mehvahdjukaar.vista_aero.VistaAeroClient;
import net.mehvahdjukaar.vista_aero.common.antenna.BroadcastAntennaBlock;
import net.mehvahdjukaar.vista_aero.common.antenna.BroadcastAntennaBlockEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.state.BlockState;

public class BroadcastAntennaRenderer implements BlockEntityRenderer<BroadcastAntennaBlockEntity> {

    public BroadcastAntennaRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(BroadcastAntennaBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer, int light, int overlay) {
        BlockState state = be.getBlockState();
        SuperByteBuffer b = CachedBuffers.partialFacingVertical(VistaAeroClient.ANTENNA_BULB, state,
                state.getValue(BroadcastAntennaBlock.FACING));
        renderGlowingBulb(b, be.getWaveTime(partialTicks), ms, buffer);
    }

    public static void renderGlowingBulb(SuperByteBuffer bulb, float time, PoseStack ms, MultiBufferSource buffer) {
        float glow = 0.65f + 0.35f * Mth.cos(time / BroadcastAntennaBlockEntity.WAVE_INTERVAL * Mth.TWO_PI);
        RenderType rt = RenderType.entityTranslucentEmissive(InventoryMenu.BLOCK_ATLAS);
        bulb.light(LightTexture.FULL_BRIGHT)
                .disableDiffuse()
                .color(255, 255, 255, (int) (255 * glow))
                .renderInto(ms, buffer.getBuffer(rt));
    }

}
