package net.mehvahdjukaar.vista_aero.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.simibubi.create.content.redstone.nixieTube.NixieTubeRenderer;
import com.simibubi.create.foundation.item.render.CustomRenderedItemModel;
import com.simibubi.create.foundation.item.render.CustomRenderedItemModelRenderer;
import com.simibubi.create.foundation.item.render.PartialItemModelRenderer;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import dev.engine_room.flywheel.lib.transform.TransformStack;
import net.createmod.catnip.animation.AnimationTickHolder;
import net.createmod.catnip.render.CachedBuffers;
import net.mehvahdjukaar.moonlight.api.util.math.Vec2i;
import net.mehvahdjukaar.vista.api.client.IVideoSource;
import net.mehvahdjukaar.vista.api.client.TvScreenContext;
import net.mehvahdjukaar.vista.client.renderer.TvBlockEntityRenderer;
import net.mehvahdjukaar.vista.client.renderer.VistaLevelRenderer;
import net.mehvahdjukaar.vista.client.textures.TvScreenVertexConsumers;
import net.mehvahdjukaar.vista_aero.VistaAero;
import net.mehvahdjukaar.vista_aero.client.TabletClientHandler;
import net.mehvahdjukaar.vista_aero.client.TabletScreen;
import net.mehvahdjukaar.vista_aero.common.tablet.TabletItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.block.model.ItemTransform;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

//stuff from LinkedControllerItemRenderer
public class TabletItemRenderer extends CustomRenderedItemModelRenderer {
    protected static final PartialModel KNOB = PartialModel.of(VistaAero.res("item/handheld_monitor/knob"));
    protected static final PartialModel GLASS = PartialModel.of(VistaAero.res("item/handheld_monitor/glass"));
    protected static final PartialModel BULB = PartialModel.of(VistaAero.res("item/handheld_monitor/bulb"));
    private static final RandomSource RANDOM = RandomSource.create();

    @Override
    protected void render(ItemStack stack, CustomRenderedItemModel model, PartialItemModelRenderer renderer,
                          ItemDisplayContext transformType, PoseStack ms, MultiBufferSource buffer, int light,
                          int overlay) {
        float pt = AnimationTickHolder.getPartialTicks();

        ms.pushPose();

        Minecraft mc = Minecraft.getInstance();
        boolean rightHanded = mc.options.mainHand().get() == HumanoidArm.RIGHT;
        ItemDisplayContext mainHand =
                rightHanded ? ItemDisplayContext.FIRST_PERSON_RIGHT_HAND : ItemDisplayContext.FIRST_PERSON_LEFT_HAND;
        ItemDisplayContext offHand =
                rightHanded ? ItemDisplayContext.FIRST_PERSON_LEFT_HAND : ItemDisplayContext.FIRST_PERSON_RIGHT_HAND;

        float dial = TabletClientHandler.getDialTarget(stack);
        boolean noControllerInMain = !mc.player.getMainHandItem().is(VistaAero.HANDHELD_MONITOR.get());

        if (transformType == mainHand || (transformType == offHand && noControllerInMain)) {
            float equip = TabletClientHandler.getEquipProgress(pt);
            dial = TabletClientHandler.getDialAngle(pt);
            int handModifier = transformType == ItemDisplayContext.FIRST_PERSON_LEFT_HAND ? -1 : 1;
            moveToScreenCenter(ms, model.getTransforms().getTransform(transformType), equip, handModifier);
            if (equip > 0.01f && !mc.player.isInvisible()) {
                boolean bothHands = transformType == mainHand && mc.player.getOffhandItem().isEmpty();
                drawHands(mc.player, ms, buffer, light, equip, handModifier == 1 ? HumanoidArm.RIGHT : HumanoidArm.LEFT, bothHands);
            }
        }

        drawFrequency(stack, ms, buffer);
        renderer.renderSolid(model.getOriginalModel(), light);
        renderer.render(GLASS.get(), light);

        if (TabletItem.isOn(stack)) {
            drawGlowingBulb(ms, buffer);
            if (transformType.firstPerson()) {
                drawScreen(stack, ms, buffer, pt, light);
            }
        }

        TransformStack.of(ms)
                .translate(-2 / 16f, 0, -3.5f / 16f)
                .rotateYDegrees(dial)
                .translate(2 / 16f, 0, 3.5f / 16f);
        renderer.renderSolid(KNOB.get(), light);
        ms.popPose();
    }

    // undoes the hand transform as it goes up
    private static void moveToScreenCenter(PoseStack ms, ItemTransform hand, float equip, int handModifier) {
        var msr = TransformStack.of(ms);
        msr.rotateZDegrees(-hand.rotation.z * handModifier * equip);
        msr.rotateYDegrees(-hand.rotation.y * handModifier * equip);
        float s = equip / hand.scale.x;
        //vanilla hand is at 0.56 -0.52 -0.72
        msr.translate(-(0.56f + hand.translation.x) * handModifier * s, (0.43f - hand.translation.y) * s, (0.37f - hand.translation.z) * s);
        msr.rotateYDegrees(-90 * equip);
        msr.rotateZDegrees(-90 * equip);
    }

    private static void drawHands(LocalPlayer player, PoseStack ms, MultiBufferSource buffer, int light, float equip,
                                  HumanoidArm arm, boolean bothHands) {
        //similar pose to ItemInHandRenderer map stuff
        ms.pushPose();
        TransformStack.of(ms)
                .rotateZDegrees(90)
                .rotateYDegrees(90);
        float a = (1 - equip) * (1 - equip);
        ms.translate(0, 0.26f - a * 0.8f, -0.37f + a * 0.4f);
        ms.scale(1.18f, 1.18f, 1.18f);
        ms.mulPose(Axis.YP.rotationDegrees(90.0F));
        renderMapHand(player, ms, buffer, light, arm);
        if (bothHands) {
            renderMapHand(player, ms, buffer, light, arm.getOpposite());
        }
        ms.popPose();
    }

    private static void renderMapHand(LocalPlayer player, PoseStack poseStack, MultiBufferSource buffer, int packedLight, HumanoidArm side) {
        PlayerRenderer playerrenderer = (PlayerRenderer) Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(player);
        poseStack.pushPose();
        float f = side == HumanoidArm.RIGHT ? 1.0F : -1.0F;
        poseStack.mulPose(Axis.YP.rotationDegrees(92.0F));
        poseStack.mulPose(Axis.XP.rotationDegrees(45.0F));
        poseStack.mulPose(Axis.ZP.rotationDegrees(f * -41.0F));
        poseStack.translate(f * 0.3F, -1.1F, 0.45F);
        if (side == HumanoidArm.RIGHT) {
            playerrenderer.renderRightHand(poseStack, buffer, packedLight, player);
        } else {
            playerrenderer.renderLeftHand(poseStack, buffer, packedLight, player);
        }

        poseStack.popPose();
    }

    private static void drawScreen(ItemStack stack, PoseStack ms, MultiBufferSource buffer, float partialTick, int light) {
        //    if (!TabletItem.isOn(stack)) return;
        TabletScreen screen = TabletScreen.get(stack);
        if (screen == null || VistaLevelRenderer.isRenderingShadows()) return;

        IVideoSource source = screen.getVideoSource();
        Vec2i size = screen.getScreenPixelSize();
        VertexConsumer vc = source.getScreenVertexConsumer(new TvScreenContext(screen, buffer, partialTick, true, size));
        var fit = source.getScreenFit().computeBounds(size.x() / (float) size.y());

        ms.pushPose();
        ms.translate(0, -5.5f / 16f, 2.5f / 16f);
        TransformStack.of(ms)
                .rotateZDegrees(90)
                .rotateYDegrees(-90);
        ms.translate(0, 0, TvScreenVertexConsumers.getScreenZOffset());
        TvBlockEntityRenderer.addScreenQuad(vc, ms, fit, 2 / 16f, 2 / 16f,
                LightTexture.pack(15, LightTexture.sky(light)));
        ms.popPose();
    }


    private static void drawGlowingBulb(PoseStack ms, MultiBufferSource buffer) {
        if (buffer instanceof MultiBufferSource.BufferSource bs) {
            bs.endBatch(Sheets.solidBlockSheet());
            //glow must draw last since it carries no depth
        }

        ms.pushPose();
        ms.translate(-0.5, -0.5, -0.5);
        BroadcastAntennaRenderer.renderGlowingBulb(CachedBuffers.partial(BULB, VistaAero.BROADCAST_ANTENNA.get().defaultBlockState()),
                AnimationTickHolder.getRenderTime() * 0.3f, ms, buffer);
        ms.popPose();
    }

    private static void drawFrequency(ItemStack stack, PoseStack ms, MultiBufferSource buffer) {
        String text = String.valueOf(TabletItem.getFrequency(stack));
        float scale = Math.min(0.3f, 3.4f / Minecraft.getInstance().font.width(text)) / 16f;

        ms.pushPose();
        ms.translate(1.5f / 16f, -5.5f / 16f, -3.5f / 16f);
        TransformStack.of(ms)
                .rotateZDegrees(90)
                .rotateYDegrees(90);
        ms.scale(scale, -scale, scale);
        NixieTubeRenderer.drawTube(ms, buffer, text, 3.5f, DyeColor.ORANGE, RANDOM);
        ms.popPose();
    }
}
