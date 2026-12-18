package net.mehvahdjukaar.vista_aero.client;

import dev.ryanhcode.sable.Sable;
import net.createmod.catnip.outliner.Outliner;
import net.createmod.catnip.theme.Color;
import net.mehvahdjukaar.moonlight.api.platform.network.NetworkHelper;
import net.mehvahdjukaar.vista_aero.VistaAero;
import net.mehvahdjukaar.vista_aero.common.CablePlugBlockEntity;
import net.mehvahdjukaar.vista_aero.common.ServerBoundLinkCablePacket;
import net.mehvahdjukaar.vista_aero.common.VideoCableItem;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

//aero rope coupling one
public class ClientCableItemHandler {

    //uff awt colors might give issues on mac
    public static int SUCCESS_LIME = new Color(158, 222, 115).getRGB();
    public static int NUH_UH_RED = new Color(255, 113, 113).getRGB();
    public static int PERCHANCE_ORANGE = new Color(255, 201, 102).getRGB();

    //client side last clickedpos
    @Nullable
    private static BlockPos pendingPos;
    private static Direction pendingSide;

    public static void clearPendingPos() {
        pendingPos = null;
        pendingSide = Direction.UP;
    }

    public static void onUse(UseOnContext context, CablePlugBlockEntity be) {
        Player player = context.getPlayer();
        BlockPos pos = context.getClickedPos();
        Direction side = be.getPlugSideAt(context.getClickLocation());

        if (pendingPos == null) {
            if (be.getFreePlug(side) == -1) {
                VideoCableItem.fail(player, "full");
            } else {
                pendingPos = pos;
                pendingSide = side;
            }
            return;
        }
        if (pendingPos.equals(pos)) {
            pendingPos = null;
            return;
        }

        String error = VideoCableItem.getLinkError(context.getLevel(), pendingPos, pendingSide, pos, side);
        if (error != null) {
            VideoCableItem.fail(player, error);
            return;
        }

        NetworkHelper.sendToServer(new ServerBoundLinkCablePacket(pendingPos, pendingSide, pos, side, context.getHand()));
        pendingPos = null;
    }

    public static void tick() {

        final Player player = Minecraft.getInstance().player;
        final Level level = Minecraft.getInstance().level;

        if (player == null || level == null)
            return;
        if (Minecraft.getInstance().screen != null)
            return;

        for (final InteractionHand hand : InteractionHand.values()) {
            final ItemStack heldItem = player.getItemInHand(hand);

            if (!heldItem.is(VistaAero.VIDEO_CABLE.get()))
                continue;

            final BlockPos firstBlock = pendingPos;
            if (firstBlock == null)
                continue;
            //why create doesnt do this?
            if (!(level.getBlockEntity(firstBlock) instanceof CablePlugBlockEntity s) ||
                    s.getFreePlug(pendingSide) == -1) {
                pendingPos = null;
                continue;
            }

            final HitResult rayTrace = Minecraft.getInstance().hitResult;

            if (rayTrace instanceof final BlockHitResult hitResult) {
                final BlockPos hitBlock =  hitResult.getBlockPos();
                final Vec3 firstPoint = s.getPreviewPoint(pendingSide);

                final double maxRopeRange = VideoCableItem.MAX_LENGTH;

                boolean inRange = Sable.HELPER.distanceSquaredWithSubLevels(level, firstPoint, hitResult.getLocation()) < maxRopeRange * maxRopeRange;

                boolean valid = !hitBlock.equals(firstBlock) && inRange;

                Vec3 target = hitResult.getLocation();
                if (valid && level.getBlockEntity(hitBlock) instanceof CablePlugBlockEntity other) {
                    Direction side = other.getPlugSideAt(target);
                    valid = VideoCableItem.getLinkError(level, firstBlock, pendingSide, hitBlock, side) == null;
                    if (valid) {
                        target = other.getPreviewPoint(side);
                    }
                } else {
                    valid = false;
                }

                final Color color;
                if (valid) {
                    color = new Color(SUCCESS_LIME);
                } else {
                    color = new Color(inRange ? PERCHANCE_ORANGE : NUH_UH_RED);
                }

                Outliner.getInstance().chaseAABB("FirstCableAttachmentPoint", new AABB(firstPoint, firstPoint))
                        .colored(color)
                        .lineWidth(1 / 3f)
                        .disableLineNormals();

                final Vec3 globalFirstPoint = Sable.HELPER.projectOutOfSubLevel(level, firstPoint);
                Vec3 globalTarget = Sable.HELPER.projectOutOfSubLevel(level, target);

                if (valid) {
                    Outliner.getInstance().chaseAABB("SecondCableAttachmentPoint", new AABB(target, target))
                            .colored(color)
                            .lineWidth(1 / 3f)
                            .disableLineNormals();

                    final double points = Math.floor(globalFirstPoint.distanceTo(globalTarget));

                    final Vec3 backwardsDiff = globalFirstPoint.subtract(globalTarget).normalize();
                    for (int i = 0; i < points; i++) {
                        final Vec3 point = globalTarget.add(backwardsDiff.scale(i));

                        Outliner.getInstance().chaseAABB("CablePoint" + i, new AABB(point, point))
                                .colored(color)
                                .lineWidth(1 / 8f)
                                .disableLineNormals();
                    }
                } else if (!inRange) {
                    globalTarget = globalTarget.subtract(globalFirstPoint).normalize().scale(maxRopeRange - 0.5).add(globalFirstPoint);
                    Outliner.getInstance().chaseAABB("SecondCableAttachmentPoint", new AABB(globalTarget, globalTarget))
                            .colored(color)
                            .lineWidth(1 / 3f)
                            .disableLineNormals();
                }

                final DustParticleOptions data = new DustParticleOptions(color.asVectorF(), 1);
                final double totalFlyingTicks = 10;
                final int segments = (((int) totalFlyingTicks) / 3) + 1;

                for (int i = 0; i < segments; i++) {
                    final Vec3 vec = globalFirstPoint.lerp(globalTarget, level.random.nextFloat());

                    level.addParticle(data, vec.x, vec.y, vec.z, 0, 0, 0);
                }
            }
            return;
        }
        pendingPos = null;
    }

}
