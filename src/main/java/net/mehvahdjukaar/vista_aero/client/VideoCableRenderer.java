package net.mehvahdjukaar.vista_aero.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.sublevel.ClientSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.mehvahdjukaar.vista_aero.VistaAero;
import net.mehvahdjukaar.vista_aero.common.VideoCableConnectorBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix3d;
import org.joml.Quaternionf;
import org.joml.Vector3d;
import org.joml.Vector3dc;

import java.util.List;
import java.util.UUID;

//cloned from aero spring sources
public class VideoCableRenderer implements BlockEntityRenderer<VideoCableConnectorBlockEntity> {

    private static final ResourceLocation TEXTURE = VistaAero.res("textures/block/video_cable.png");

    private final Vector3d controlPointA = new Vector3d();
    private final Vector3d controlPointB = new Vector3d();
    private final Vector3d segmentALerp = new Vector3d();
    private final Vector3d segmentBLerp = new Vector3d();
    private final Vector3d segmentCLerp = new Vector3d();
    private final Vector3d startUp = new Vector3d();
    private final Vector3d endUp = new Vector3d();
    private final Vector3d startLeft = new Vector3d();
    private final Vector3d endLeft = new Vector3d();
    private final Vector3d normalizedNormal = new Vector3d();
    private final Vector3d vertex = new Vector3d();

    public VideoCableRenderer(final BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(final VideoCableConnectorBlockEntity be, final float partialTicks, final PoseStack ps, final MultiBufferSource bufferSource, final int light, final int overlay) {
        if (!be.isController()) {
            return;
        }

        final VideoCableConnectorBlockEntity other = be.getPairedSpring();
        if (other == null) {
            return;
        }

        final VertexConsumer buffer = bufferSource.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));

        ps.pushPose();

        final Minecraft minecraft = Minecraft.getInstance();
        final ClientSubLevelContainer container = SubLevelContainer.getContainer(minecraft.level);
        assert container != null;

        final UUID otherSubLevelID = be.getPartnerSubLevelID();
        final ClientSubLevel otherSubLevel = otherSubLevelID != null ? (ClientSubLevel) container.getSubLevel(otherSubLevelID) : null;
        final ClientSubLevel subLevel = Sable.HELPER.getContainingClient(be);

        final BlockPos blockPos = be.getBlockPos();

        final double PI2 = Math.PI / 2.0;
        final Pose3dc renderPose = subLevel != null ? subLevel.renderPose() : null;
        final Pose3dc otherRenderPose = otherSubLevel != null ? otherSubLevel.renderPose() : null;

        final int slot = be.getPickedPlug(toLocal(other.getBlockPos().getCenter(), otherRenderPose, renderPose));
        final int otherSlot = other.getPickedPlug(toLocal(blockPos.getCenter(), renderPose, otherRenderPose));

        final Vector3dc center = JOMLConversion.toJOML(be.getAttachmentPoint(slot));
        final Vector3d otherCenter = JOMLConversion.toJOML(other.getAttachmentPoint(otherSlot));

        final Vector3dc normalA = JOMLConversion.toJOML(be.getPlugDir(slot));
        final Vector3d normalB = JOMLConversion.toJOML(other.getPlugDir(otherSlot));
        final Vector3d otherUp = JOMLConversion.toJOML(other.getNormal());

        ps.translate(center.x() - (blockPos.getX()), center.y() - (blockPos.getY()), center.z() - (blockPos.getZ()));

        if (otherRenderPose != null) {
            otherRenderPose.transformNormal(normalB);
            otherRenderPose.transformNormal(otherUp);
            otherRenderPose.transformPosition(otherCenter);
        }

        if (renderPose != null) {
            renderPose.transformNormalInverse(normalB);
            renderPose.transformNormalInverse(otherUp);
            renderPose.transformPositionInverse(otherCenter);
        }

        final int color = -1;

        final List<SplinePoint> splinePoints = this.generateSpline(
                JOMLConversion.ZERO,
                otherCenter.sub(center, new Vector3d()),
                normalA,
                normalB,
                center.distance(otherCenter) / 3.0 + 0.25
        );

        final int totalPoints = splinePoints.size();

        final Vector3d pointNormal = new Vector3d();

        final Vector3d startUpDir = JOMLConversion.toJOML(be.getNormal());

        pointNormal.set(splinePoints.getFirst().normal);

        final Matrix3d matrix = new Matrix3d(
                startUpDir,
                pointNormal,
                startUpDir.cross(pointNormal, new Vector3d())
        );

        // March the frame all the way through the points to get the final orientation with no twist
        double totalSpringLength = 0.0;
        for (int i = 0; i < totalPoints - 1; i++) {
            final SplinePoint point = splinePoints.get(i);
            final SplinePoint nextPoint = splinePoints.get(i + 1);

            totalSpringLength += point.point.distance(nextPoint.point);

            matrix.rotateLocal(
                    getQuaternionfFromVectorRotation(point.normal, nextPoint.normal)
            );
        }

        final Vector3dc endUpDir = matrix.getColumn(0, new Vector3d());
        final Vector3dc endTangent = matrix.getColumn(1, new Vector3d());
        double twist = Math.atan2(endUpDir.cross(otherUp, new Vector3d()).dot(endTangent), endUpDir.dot(otherUp));
        if (twist > PI2) {
            twist -= Math.PI;
        } else if (twist < -PI2) {
            twist += Math.PI;
        }

        final float uvScale = 1;
        double runningSpringLength = 0.0;

        matrix.set(
                startUpDir,
                pointNormal,
                startUpDir.cross(pointNormal, new Vector3d())
        );

        for (int i = 0; i < totalPoints - 1; i++) {
            final SplinePoint point = splinePoints.get(i);
            final SplinePoint nextPoint = splinePoints.get(i + 1);

            final Vector3dc upDir = matrix.getColumn(0, new Vector3d());

            matrix.rotateLocal(
                    getQuaternionfFromVectorRotation(point.normal, nextPoint.normal)
            );
            matrix.rotateY(twist / (totalPoints - 1));

            final Vector3dc nextUpDir = matrix.getColumn(0, new Vector3d());

            final double length = point.point.distance(nextPoint.point);

            final float width = 4.0f;

            final float thickness = 1.0f;

            this.renderSegment(ps,
                    point.normal,
                    nextPoint.normal,
                    upDir,
                    nextUpDir,
                    point.point,
                    nextPoint.point,
                    (float) runningSpringLength * uvScale,
                    (float) (runningSpringLength + length) * uvScale,
                    light,
                    color,
                    buffer,
                    width,
                    thickness);
            runningSpringLength += length;
        }

        ps.popPose();
    }

    /**
     * Generate a spline with equally spaced points (0.5 units)
     */
    private List<SplinePoint> generateSpline(final Vector3dc pointA, final Vector3dc pointB, final Vector3dc normalA, final Vector3dc normalB, final double controlPointLength) {
        final List<SplinePoint> list = new ObjectArrayList<>();

        final double influence = controlPointLength;
        pointA.fma(influence, normalA, this.controlPointA);
        pointB.fma(influence, normalB, this.controlPointB);

        final double len = pointA.distance(pointB);
        final int initialPointCount = Mth.clamp(Mth.ceil(len), 5, 8);
        for (int i = 0; i <= initialPointCount; i++) {
            final double t = (double) i / initialPointCount;
            pointA.lerp(this.controlPointA, t, this.segmentALerp);
            this.controlPointA.lerp(this.controlPointB, t, this.segmentBLerp);
            this.controlPointB.lerp(pointB, t, this.segmentCLerp);

            final Vector3d point = new Vector3d(this.segmentALerp
                    .lerp(this.segmentBLerp, t)
                    .lerp(this.segmentBLerp.lerp(this.segmentCLerp, t), t));

            final Vector3d normal = new Vector3d();

            if (list.isEmpty()) {
                normal.set(normalA);
            } else if (list.size() == initialPointCount) {
                normal.set(normalB).negate();
            } else {
                point.sub(list.get(list.size() - 1).point, normal).normalize();
            }

            list.add(new SplinePoint(point, normal));
        }

        return list;
    }

    private void renderSegment(final PoseStack ms,
                               final Vector3dc startDirection,
                               final Vector3dc endDirection,
                               final Vector3dc inputStartUp,
                               final Vector3dc inputEndUp,
                               final Vector3dc startPos,
                               final Vector3dc endPos,
                               final float uvStart,
                               final float uvEnd,
                               final int light,
                               final int color,
                               final VertexConsumer a,
                               final float width,
                               final float thickness) {
        inputStartUp.cross(startDirection, this.startLeft).normalize();
        inputEndUp.cross(endDirection, this.endLeft).normalize();

        final double scale = width / 16.0 / 2.0;
        final double upScale = thickness / 16.0 / 2.0;

        this.startLeft.mul(scale);
        inputStartUp.mul(upScale, this.startUp);
        this.endLeft.mul(scale);
        inputEndUp.mul(upScale, this.endUp);

        final Vector3d startDown = this.startUp.negate(new Vector3d());
        final Vector3d endDown = this.endUp.negate(new Vector3d());
        final Vector3d startRight = this.startLeft.negate(new Vector3d());
        final Vector3d endRight = this.endLeft.negate(new Vector3d());

        final float uvScale = 1;
        this.vert(ms, a, startPos.add(this.startLeft, this.vertex).sub(this.startUp), color, 6 / 16f, uvStart * uvScale, startDown, light);
        this.vert(ms, a, endPos.add(this.endLeft, this.vertex).sub(this.endUp), color, 6 / 16f, uvEnd * uvScale, endDown, light);
        this.vert(ms, a, endPos.sub(this.endLeft, this.vertex).sub(this.endUp), color, 10 / 16f, uvEnd * uvScale, endDown, light);
        this.vert(ms, a, startPos.sub(this.startLeft, this.vertex).sub(this.startUp), color, 10 / 16f, uvStart * uvScale, startDown, light);

        this.vert(ms, a, startPos.sub(this.startLeft, this.vertex).add(this.startUp), color, 6 / 16f, uvStart * uvScale, this.startUp, light);
        this.vert(ms, a, endPos.sub(this.endLeft, this.vertex).add(this.endUp), color, 6 / 16f, uvEnd * uvScale, this.endUp, light);
        this.vert(ms, a, endPos.add(this.endLeft, this.vertex).add(this.endUp), color, 10 / 16f, uvEnd * uvScale, this.endUp, light);
        this.vert(ms, a, startPos.add(this.startLeft, this.vertex).add(this.startUp), color, 10 / 16f, uvStart * uvScale, this.startUp, light);

        this.vert(ms, a, startPos.sub(this.startLeft, this.vertex).sub(this.startUp), color, 2 / 16f, uvStart * uvScale, startRight, light);
        this.vert(ms, a, endPos.sub(this.endLeft, this.vertex).sub(this.endUp), color, 2 / 16f, uvEnd * uvScale, endRight, light);
        this.vert(ms, a, endPos.sub(this.endLeft, this.vertex).add(this.endUp), color, 3 / 16f, uvEnd * uvScale, endRight, light);
        this.vert(ms, a, startPos.sub(this.startLeft, this.vertex).add(this.startUp), color, 3 / 16f, uvStart * uvScale, startRight, light);

        this.vert(ms, a, startPos.add(this.startLeft, this.vertex).add(this.startUp), color, 0.0f, uvStart * uvScale, this.startLeft, light);
        this.vert(ms, a, endPos.add(this.endLeft, this.vertex).add(this.endUp), color, 0.0f, uvEnd * uvScale, this.endLeft, light);
        this.vert(ms, a, endPos.add(this.endLeft, this.vertex).sub(this.endUp), color, 1 / 16f, uvEnd * uvScale, this.endLeft, light);
        this.vert(ms, a, startPos.add(this.startLeft, this.vertex).sub(this.startUp), color, 1 / 16f, uvStart * uvScale, this.startLeft, light);
    }

    private void vert(final PoseStack ms, final VertexConsumer a, final Vector3dc pos, final int color, final float u1, final float v1, final Vector3dc normal, final int light) {
        normal.normalize(this.normalizedNormal);
        a.addVertex(ms.last().pose(), (float) pos.x(), (float) pos.y(), (float) pos.z())
                .setColor(color)
                .setUv(u1, v1)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light)
                .setNormal(ms.last(), (float) this.normalizedNormal.x(), (float) this.normalizedNormal.y(), (float) this.normalizedNormal.z());
    }

    private static Vec3 toLocal(Vec3 pos, @Nullable Pose3dc from, @Nullable Pose3dc to) {
        if (from != null) pos = from.transformPosition(pos);
        if (to != null) pos = to.transformPositionInverse(pos);
        return pos;
    }

    private static Quaternionf getQuaternionfFromVectorRotation(final Vector3dc start, final Vector3dc end) {
        final Vector3d cross = new Vector3d();
        start.cross(end, cross);
        final Quaternionf Q = new Quaternionf((float) cross.x(), (float) cross.y(), (float) cross.z(), 1.0f + (float) start.dot(end));
        Q.normalize();
        return Q;
    }

    @Override
    public boolean shouldRender(final VideoCableConnectorBlockEntity blockEntity, final Vec3 vec3) {
        return true;
    }

    @Override
    public boolean shouldRenderOffScreen(final VideoCableConnectorBlockEntity blockEntity) {
        return true;
    }

    @Override
    public AABB getRenderBoundingBox(VideoCableConnectorBlockEntity blockEntity) {
        return AABB.INFINITE;
    }

    record SplinePoint(Vector3dc point, Vector3dc normal) {
    }
}
