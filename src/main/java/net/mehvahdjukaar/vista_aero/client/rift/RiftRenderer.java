package net.mehvahdjukaar.vista_aero.client.rift;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.mehvahdjukaar.moonlight.api.util.math.Vec2i;
import net.mehvahdjukaar.vista.api.client.VistaPass;
import net.mehvahdjukaar.vista.client.renderer.VistaLevelRenderer;
import net.mehvahdjukaar.vista.client.textures.perspective.MirrorTextureManager;
import net.mehvahdjukaar.vista.configs.ClientConfigs;
import net.mehvahdjukaar.vista_aero.common.rift.RiftBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public class RiftRenderer implements BlockEntityRenderer<RiftBlockEntity> {

    public RiftRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public int getViewDistance() {
        return ClientConfigs.MIRROR_RENDER_DISTANCE.get();
    }

    @Override
    public void render(RiftBlockEntity tile, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int light, int overlay) {
        if (VistaLevelRenderer.isRenderingShadows()) return;
        //would cover its own view
        VistaPass pass = VistaLevelRenderer.getCurrentPass();
        if (pass != null && pass.viewOwner() == tile) return;

        Vec3 center = Vec3.atCenterOf(tile.getBlockPos());
        Vec3 eye = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        if (VistaLevelRenderer.getChildMirrorDepth() == 0) {
            eye = eye.add(VistaLevelRenderer.getMainBobEyeOffset());
        }

        RiftViewTexture text = MirrorTextureManager.resolveTexture(tile, tile.getId(), new Vec2i(16, 16), eye, RiftViewTexture::new);
        if (text == null) return;

        poseStack.pushPose();
        poseStack.translate(0.5, 0.5, 0.5);
        poseStack.mulPose(Axis.YP.rotation((float) Mth.atan2(eye.x - center.x, eye.z - center.z)));

        VertexConsumer vc = buffer.getBuffer(RiftRenderTypes.RIFT_VIEW.apply(text.getTextureLocation()));
        PoseStack.Pose pose = poseStack.last();
        int color = FastColor.ARGB32.colorFromFloat(text.getFadeProgress(), 1, 1, 1);
        vc.addVertex(pose, -0.5f, -0.5f, 0).setUv(0, 0).setColor(color);
        vc.addVertex(pose, 0.5f, -0.5f, 0).setUv(1, 0).setColor(color);
        vc.addVertex(pose, 0.5f, 0.5f, 0).setUv(1, 1).setColor(color);
        vc.addVertex(pose, -0.5f, 0.5f, 0).setUv(0, 1).setColor(color);

        poseStack.popPose();
    }
}