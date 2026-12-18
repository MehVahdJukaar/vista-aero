package net.mehvahdjukaar.vista_aero.common;

import dev.ryanhcode.sable.Sable;
import net.mehvahdjukaar.vista_aero.client.ClientCableItemHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

public class VideoCableItem extends Item {
    public static final double MAX_LENGTH = 9.0;

    public VideoCableItem(final Properties pProperties) {
        super(pProperties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Player player = context.getPlayer();

        if (player != null && player.isShiftKeyDown()) {
            if (level.isClientSide) {
                ClientCableItemHandler.clearPendingPos();
            }
            return InteractionResult.SUCCESS;
        }

        if (!(level.getBlockEntity(pos) instanceof CablePlugBlockEntity be)) return super.useOn(context);
        if (level.isClientSide) {
            ClientCableItemHandler.onUse(context, be);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Nullable
    public static String getLinkError(Level level, BlockPos firstPos, Direction firstSide, BlockPos pos, Direction side) {
        if (!(level.getBlockEntity(firstPos) instanceof CablePlugBlockEntity first) ||
                !(level.getBlockEntity(pos) instanceof CablePlugBlockEntity be)) return "full";
        if (be.getPlug(firstPos) != -1) return "already_linked";
        if (testExceedsRange(level, pos, firstPos)) {
            return "too_far";
        }
        if (be.getFreePlug(side) == -1 || first.getFreePlug(firstSide) == -1) {
            return "full";
        }
        if (first.pickPlugs(firstSide, be, side) == null) {
            return "bent";
        }
        return null;
    }

    public static void link(ServerPlayer player, BlockPos firstPos, Direction firstSide, BlockPos pos, Direction side,
                            InteractionHand hand) {
        Level level = player.level();

        ItemStack stack = player.getItemInHand(hand);
        if (!(stack.getItem() instanceof VideoCableItem)) return;

        String error = getLinkError(level, firstPos, firstSide, pos, side);
        if (error != null) {
            fail(player, error);
            return;
        }
        var first = (CablePlugBlockEntity) level.getBlockEntity(firstPos);
        var be = (CablePlugBlockEntity) level.getBlockEntity(pos);
        int[] plugs = first.pickPlugs(firstSide, be, side);

        first.link(plugs[0], be, plugs[1]);
        level.playSound(null, firstPos, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 0.5f, 1f);
        level.playSound(null, pos, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 0.5f, 1f);
        stack.consume(1, player);
    }

    public static InteractionResult fail(@Nullable Player player, String reason) {
        if (player != null) player.displayClientMessage(Component.translatable("message.vista_aero.video_cable." + reason), true);
        return InteractionResult.FAIL;
    }

    public static boolean testExceedsRange(final Level level, final BlockPos childPos, final BlockPos parentPos) {
        return Sable.HELPER.distanceSquaredWithSubLevels(
                level,
                childPos.getX() + 0.5,
                childPos.getY() + 0.5,
                childPos.getZ() + 0.5,
                parentPos.getX() + 0.5,
                parentPos.getY() + 0.5,
                parentPos.getZ() + 0.5) > MAX_LENGTH * MAX_LENGTH;
    }
}
