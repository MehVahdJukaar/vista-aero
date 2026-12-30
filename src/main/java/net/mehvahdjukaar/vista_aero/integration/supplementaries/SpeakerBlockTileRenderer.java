package net.mehvahdjukaar.vista_aero.integration.supplementaries;


import com.mojang.blaze3d.vertex.PoseStack;
import net.createmod.catnip.render.CachedBuffers;
import net.mehvahdjukaar.supplementaries.common.block.blocks.SpeakerBlock;
import net.mehvahdjukaar.supplementaries.common.block.tiles.SpeakerBlockTile;
import net.mehvahdjukaar.vista_aero.VistaAeroClient;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

public class SpeakerBlockTileRenderer implements BlockEntityRenderer<SpeakerBlockTile> {

    public SpeakerBlockTileRenderer(BlockEntityRendererProvider.Context context) {
    }


    @Override
    public void render(SpeakerBlockTile tile, float partialTicks, PoseStack ms, MultiBufferSource buffer, int light, int overlay) {
        BlockState state = tile.getBlockState();

        Direction facing = state.getValue(SpeakerBlock.FACING);
        SpeakerDiaphragm diaphragm = ((ISpeakerWithDiaphragm) tile).vista_aero$getDiaphragm();
        float push = diaphragm.getPush(partialTicks);

        float pixels = push * 0.7f;
        float scale = 1 + push * 0.08f;
        //light in the block itself is always 0
        int frontLight = LevelRenderer.getLightColor(tile.getLevel(), tile.getBlockPos().relative(facing));

        // model faces north create ones face south
        CachedBuffers.partialFacing(VistaAeroClient.SPEAKER_DIAPHRAGM, state, facing.getOpposite())
                .translate(facing.getStepX() * pixels / 16f, 0, facing.getStepZ() * pixels / 16f)
                .center()
                .scale(facing.getStepX() == 0 ? scale : 1, scale, facing.getStepZ() == 0 ? scale : 1)
                .uncenter()
                .light(frontLight)
                .renderInto(ms, buffer.getBuffer(RenderType.cutout()));
    }
}
