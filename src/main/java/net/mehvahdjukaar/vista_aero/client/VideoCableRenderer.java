package net.mehvahdjukaar.vista_aero.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.math.OrientedBoundingBox3d;
import dev.ryanhcode.sable.api.sublevel.ClientSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.mehvahdjukaar.vista_aero.common.VideoCableConnectorBlock;
import net.mehvahdjukaar.vista_aero.common.VideoCableConnectorBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.*;

import java.lang.Math;
import java.util.List;
import java.util.UUID;

//cloned from aero spring sources
public class VideoCableRenderer implements BlockEntityRenderer<VideoCableConnectorBlockEntity> {

    //TODO: texture
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath("simulated", "textures/block/spring/small_spring.png");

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

        final BlockState state = be.getBlockState();
        final VertexConsumer buffer = bufferSource.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));

        ps.pushPose();

        final Minecraft minecraft = Minecraft.getInstance();
        final ClientSubLevelContainer container = SubLevelContainer.getContainer(minecraft.level);
        assert container != null;

        final UUID otherSubLevelID = be.getPartnerSubLevelID();
        final ClientSubLevel otherSubLevel = otherSubLevelID != null ? (ClientSubLevel) container.getSubLevel(otherSubLevelID) : null;
        final ClientSubLevel subLevel = Sable.HELPER.getContainingClient(be);

        final BlockPos blockPos = be.getBlockPos();

        final Vector3dc center = be.getCenter();
        final Vector3d otherCenter = other.getCenter();

        final Direction facing = VideoCableConnectorBlock.getFacing(state);
        final Direction otherFacing = VideoCableConnectorBlock.getFacing(other.getBlockState());
        final Vector3dc normalA = JOMLConversion.atLowerCornerOf(facing.getNormal());
        final Vector3d normalB = JOMLConversion.atLowerCornerOf(otherFacing.getNormal());

        ps.translate(center.x() - (blockPos.getX()), center.y() - (blockPos.getY()), center.z() - (blockPos.getZ()));

        final double PI2 = Math.PI / 2.0;
        final double PI4 = PI2 / 2.0;
        final Pose3dc renderPose = subLevel != null ? subLevel.renderPose() : null;
        final Pose3dc otherRenderPose = otherSubLevel != null ? otherSubLevel.renderPose() : null;

        if (otherRenderPose != null) {
            otherRenderPose.transformNormal(normalB);
            otherRenderPose.transformPosition(otherCenter);
        }

        if (renderPose != null) {
            renderPose.transformNormalInverse(normalB);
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

        final Vector3d startUpDir = JOMLConversion.toJOML(this.getUpDirection(be, otherCenter.sub(center, new Vector3d())));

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

        // we derive the twist we need to land at an increment of 90deg final twist
        final Quaterniond orientation = new Quaterniond();

        final Quaterniondc orientation1 = renderPose != null ? renderPose.orientation() : JOMLConversion.QUAT_IDENTITY;
        final Quaterniondc orientation2 = otherRenderPose != null ? otherRenderPose.orientation() : JOMLConversion.QUAT_IDENTITY;

        final Quaterniond blockOrientation1 = new Quaterniond(facing.getRotation());
        final Quaterniond blockOrientation2 = new Quaterniond(otherFacing.getRotation());
        blockOrientation2.premul(orientation2).premul(orientation1.conjugate(new Quaterniond()));

        final Quaterniond relativeBlockOrientation = new Quaterniond(blockOrientation1).div(blockOrientation2);

        orientation.mul(new Quaterniond(relativeBlockOrientation));
        orientation.mul(matrix.getNormalizedRotation(new Quaterniond()));

        // not sure how this happens. but we chillin
        if (Math.abs(OrientedBoundingBox3d.UP.dot(new Vector3d(orientation.x(), orientation.y(), orientation.z()))) < 1e-5) {
            orientation.rotateLocalX(Math.PI);
        }

        final double d = OrientedBoundingBox3d.UP.dot(new Vector3d(orientation.x(), orientation.y(), orientation.z()));
        final double deg = 2.0 * Math.atan2(-d, orientation.w());
        final double twist = Math.floor((deg + PI4) / PI2) * PI2 - deg;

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
            matrix.rotateY(-twist / (totalPoints - 1));

            final Vector3dc nextUpDir = matrix.getColumn(0, new Vector3d());

            final double length = point.point.distance(nextPoint.point);

            final float width = 3.0f;

            final float textureWidth = 16.0f;

            this.renderSegment(ps,
                    point.normal,
                    nextPoint.normal,
                    upDir,
                    nextUpDir,
                    point.point,
                    nextPoint.point,
                    false,
                    (float) runningSpringLength * uvScale,
                    (float) (runningSpringLength + length) * uvScale,
                    light,
                    color,
                    buffer,
                    width,
                    textureWidth);

            // render inside
            this.renderSegment(ps,
                    point.normal.negate(new Vector3d()),
                    nextPoint.normal.negate(new Vector3d()),
                    upDir.negate(new Vector3d()),
                    nextUpDir.negate(new Vector3d()),
                    point.point,
                    nextPoint.point,
                    true,
                    0.0f - (float) runningSpringLength * uvScale,
                    0.0f - (float) (runningSpringLength + length) * uvScale,
                    light,
                    color,
                    buffer,
                    width,
                    textureWidth);
            runningSpringLength += length;
        }

        ps.popPose();
    }

    private Vec3 getUpDirection(final VideoCableConnectorBlockEntity be, final Vector3dc directionToSpring) {
        final Direction facing = VideoCableConnectorBlock.getFacing(be.getBlockState());

        final Vec3 normal = Vec3.atLowerCornerOf(facing.getNormal());
        final double dot = directionToSpring.dot(normal.x, normal.y, normal.z);
        final Vector3d dir = directionToSpring.sub(normal.x * dot, normal.y * dot, normal.z * dot, new Vector3d());

        if (dir.lengthSquared() < 1e-6) {
            // default to north or up if we're in a configuration where we can't pick anything
            return facing.getAxis().isHorizontal() ? new Vec3(0, 1, 0) : new Vec3(0, 0, -1);
        }

        return Vec3.atLowerCornerOf(Direction.getNearest(dir.x, dir.y, dir.z).getOpposite().getNormal());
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
                               final boolean second,
                               final float uvStart,
                               final float uvEnd,
                               final int light,
                               final int color,
                               final VertexConsumer a,
                               final float width,
                               final float textureWidth) {
        inputStartUp.cross(startDirection, this.startLeft).normalize();
        inputEndUp.cross(endDirection, this.endLeft).normalize();

        final float texW = width / textureWidth;
        final double scale = width / 16.0 / 2.0;

        this.startLeft.mul(scale);
        inputStartUp.mul(scale, this.startUp);
        this.endLeft.mul(scale);
        inputEndUp.mul(scale, this.endUp);

        final Vector3d startDown = this.startUp.negate(new Vector3d());
        final Vector3d endDown = this.endUp.negate(new Vector3d());
        final Vector3d startRight = this.startLeft.negate(new Vector3d());
        final Vector3d endRight = this.endLeft.negate(new Vector3d());

        final float uvScale = 16.0f / textureWidth;
        final float uvXOffset = second ? width / textureWidth : 0.0f;
        this.vert(ms, a, startPos.add(this.startLeft, this.vertex).sub(this.startUp), color, 0.0f + uvXOffset, uvStart * uvScale, startDown, light);
        this.vert(ms, a, endPos.add(this.endLeft, this.vertex).sub(this.endUp), color, 0.0f + uvXOffset, uvEnd * uvScale, endDown, light);
        this.vert(ms, a, endPos.sub(this.endLeft, this.vertex).sub(this.endUp), color, texW + uvXOffset, uvEnd * uvScale, endDown, light);
        this.vert(ms, a, startPos.sub(this.startLeft, this.vertex).sub(this.startUp), color, texW + uvXOffset, uvStart * uvScale, startDown, light);

        this.vert(ms, a, startPos.sub(this.startLeft, this.vertex).add(this.startUp), color, 0.0f + uvXOffset, uvStart * uvScale, this.startUp, light);
        this.vert(ms, a, endPos.sub(this.endLeft, this.vertex).add(this.endUp), color, 0.0f + uvXOffset, uvEnd * uvScale, this.endUp, light);
        this.vert(ms, a, endPos.add(this.endLeft, this.vertex).add(this.endUp), color, texW + uvXOffset, uvEnd * uvScale, this.endUp, light);
        this.vert(ms, a, startPos.add(this.startLeft, this.vertex).add(this.startUp), color, texW + uvXOffset, uvStart * uvScale, this.startUp, light);

        this.vert(ms, a, startPos.sub(this.startLeft, this.vertex).sub(this.startUp), color, 0.0f + uvXOffset, uvStart * uvScale, startRight, light);
        this.vert(ms, a, endPos.sub(this.endLeft, this.vertex).sub(this.endUp), color, 0.0f + uvXOffset, uvEnd * uvScale, endRight, light);
        this.vert(ms, a, endPos.sub(this.endLeft, this.vertex).add(this.endUp), color, texW + uvXOffset, uvEnd * uvScale, endRight, light);
        this.vert(ms, a, startPos.sub(this.startLeft, this.vertex).add(this.startUp), color, texW + uvXOffset, uvStart * uvScale, startRight, light);

        this.vert(ms, a, startPos.add(this.startLeft, this.vertex).add(this.startUp), color, 0.0f + uvXOffset, uvStart * uvScale, this.startLeft, light);
        this.vert(ms, a, endPos.add(this.endLeft, this.vertex).add(this.endUp), color, 0.0f + uvXOffset, uvEnd * uvScale, this.endLeft, light);
        this.vert(ms, a, endPos.add(this.endLeft, this.vertex).sub(this.endUp), color, texW + uvXOffset, uvEnd * uvScale, this.endLeft, light);
        this.vert(ms, a, startPos.add(this.startLeft, this.vertex).sub(this.startUp), color, texW + uvXOffset, uvStart * uvScale, this.startLeft, light);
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
