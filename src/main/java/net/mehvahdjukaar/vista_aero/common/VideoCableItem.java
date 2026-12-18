package net.mehvahdjukaar.vista_aero.common;

import dev.ryanhcode.sable.Sable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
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
        ItemStack stack = context.getItemInHand();
        Player player = context.getPlayer();

        if (player != null && player.isShiftKeyDown()) {
            clearLink(stack);
            return InteractionResult.SUCCESS;
        }

        if (!(level.getBlockEntity(pos) instanceof VideoCableConnectorBlockEntity be)) return super.useOn(context);
        if (level.isClientSide) return InteractionResult.SUCCESS;

        BlockPos linkPos = getLinkPos(stack);

        //first got broken meanwhile, start over from here
        if (linkPos != null && !(level.getBlockEntity(linkPos) instanceof VideoCableConnectorBlockEntity)) {
            linkPos = null;
        }

        if (linkPos == null) {
            if (!be.hasFreePlug()) return fail(player, "full");
            CustomData.update(DataComponents.CUSTOM_DATA, stack, t -> t.put("LinkPos", NbtUtils.writeBlockPos(pos)));
            return InteractionResult.CONSUME;
        }
        if (linkPos.equals(pos)) {
            clearLink(stack);
            return InteractionResult.CONSUME;
        }
        var first = (VideoCableConnectorBlockEntity) level.getBlockEntity(linkPos);

        if (be.getPlug(linkPos) != -1) return fail(player, "already_linked");
        if (testExceedsRange(level, pos, linkPos)) {
            return fail(player, "too_far");
        }
        if (!be.hasFreePlug() || !first.hasFreePlug()) return fail(player, "full");

        int[] plugs = first.pickPlugs(be);
        if (plugs == null) {
            return fail(player, "bent");
        }

        clearLink(stack);
        first.link(plugs[0], be, plugs[1]);
        level.playSound(null, linkPos, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 0.5f, 1f);
        level.playSound(null, pos, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 0.5f, 1f);
        stack.consume(1, player);
        return InteractionResult.CONSUME;
    }


    @Nullable
    public static BlockPos getLinkPos(ItemStack stack) {
        CustomData d = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
        return NbtUtils.readBlockPos(d.copyTag(), "LinkPos").orElse(null);
    }


    private static void clearLink(ItemStack stack) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, t -> t.remove("LinkPos"));
    }

    private static InteractionResult fail(@Nullable Player player, String reason) {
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
