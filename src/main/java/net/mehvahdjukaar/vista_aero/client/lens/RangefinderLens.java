package net.mehvahdjukaar.vista_aero.client.lens;

import net.mehvahdjukaar.moonlight.api.integration.SableCompat;
import net.mehvahdjukaar.vista.api.client.LensOverlayContext;
import net.mehvahdjukaar.vista.api.client.ViewFinderLens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

public class RangefinderLens extends ViewFinderLens {

    private static final double RANGE = 128;

    private final int color;

    public RangefinderLens(int color) {
        this.color = color;
    }

    @Override
    public boolean isFor(ItemStack stack) {
        return stack.is(Items.SPYGLASS);
    }

    protected void addInfo(List<Component> lines, Level level, @Nullable BlockPos pos, Component name, double dist) {
        lines.add(name);
        lines.add(Component.literal(Math.round(dist * 10) / 10f + " m"));
    }

    @Override
    public void renderOverlay(GuiGraphics graphics, LensOverlayContext ctx) {
        Minecraft mc = Minecraft.getInstance();
        Level level = ctx.tile().getLevel();
        Vec3 eye = ctx.eye();
        Quaternionf cameraRot = ctx.cameraRot();
        int width = ctx.width();
        int height = ctx.height();

        Vec3 dir = new Vec3(cameraRot.transform(new Vector3f(0, 0, -1)));
        Vec3 start = eye.add(dir.scale(0.8));
        Vec3 end = eye.add(dir.scale(RANGE));

        BlockHitResult blockHit = level.clip(new ClipContext(start, end, ClipContext.Block.OUTLINE,
                ClipContext.Fluid.NONE, CollisionContext.empty()));
        boolean hitBlock = blockHit.getType() != HitResult.Type.MISS;
        if (hitBlock) {
            end = SableCompat.projectOutOfSubLevel(level, blockHit.getLocation());
        }

        EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(level, null, start, end,
                new AABB(start, end).inflate(1), e -> e.isPickable() && !e.isSpectator() && !e.isInvisible());

        AABB box;
        BlockPos pos = null;
        Component name = null;
        double dist;
        if (entityHit != null) {
            Entity e = entityHit.getEntity();
            float partialTicks = mc.getTimer().getGameTimeDeltaPartialTick(true);
            box = e.getBoundingBox().move(e.getPosition(partialTicks).subtract(e.position()));
            name = e.getDisplayName();
            dist = box.getCenter().distanceTo(eye);
        } else if (hitBlock) {
            pos = blockHit.getBlockPos();
            BlockState state = level.getBlockState(pos);
            box = state.getShape(level, pos).bounds().move(pos);
            name = state.getBlock().getName();
            dist = end.distanceTo(eye);
        } else {
            return;
        }
        List<Component> lines = new ArrayList<>();
        addInfo(lines, level, pos, name, dist);
        if (lines.isEmpty()) return;

        drawSquare(graphics, box, eye, cameraRot, ctx.fov(), width, height);

        //below the timestamp
        int x = ctx.onFeed() ? 2 : width / 2 + 16;
        int y = ctx.onFeed() ? 14 : height / 2 + 12;
        for (Component line : lines) {
            graphics.drawString(mc.font, line, x, y, -1, true);
            y += 10;
        }
    }

    private void drawSquare(GuiGraphics graphics, AABB box, Vec3 eye, Quaternionf cameraRot,
                            float fov, int width, int height) {
        Matrix4f proj = new Matrix4f().perspective(fov * Mth.DEG_TO_RAD, (float) width / height, 0.05f, (float) RANGE * 2)
                .rotate(cameraRot.conjugate(new Quaternionf()));
        int[] viewport = {0, 0, width, height};

        float minX = width, minY = height, maxX = 0, maxY = 0;
        for (BlockPos p : BlockPos.betweenClosed(0, 0, 0, 1, 1, 1)) {
            Vec3 corner = Vec3.atLowerCornerOf(p)
                    .multiply(box.getXsize(), box.getYsize(), box.getZsize())
                    .add(box.getMinPosition());
            Vec3 toCorner = SableCompat.projectOutOfSubLevel(corner).pos().subtract(eye);
            Vector3f v = proj.project(toCorner.toVector3f(), viewport, new Vector3f());
            //behind the camera
            if (v.z > 1) return;

            float y = height - v.y;
            minX = Math.min(minX, v.x);
            minY = Math.min(minY, y);
            maxX = Math.max(maxX, v.x);
            maxY = Math.max(maxY, y);
        }

        int left = Mth.floor(Math.max(minX, 0));
        int top = Mth.floor(Math.max(minY, 0));
        int right = Mth.ceil(Math.min(maxX, width));
        int bottom = Mth.ceil(Math.min(maxY, height));
        graphics.renderOutline(left, top, right - left, bottom - top, color);
    }
}
