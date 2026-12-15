package net.mehvahdjukaar.vista_aero.common;

import dev.ryanhcode.sable.Sable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

public class VideoCableItem extends Item {
    public static final double MAX_LENGTH = 9.0;

    public VideoCableItem(final Properties pProperties) {
        super(pProperties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        if (!(level.getBlockEntity(pos) instanceof VideoCableConnectorBlockEntity be)) return super.useOn(context);
        if (level.isClientSide) return InteractionResult.SUCCESS;

        ItemStack stack = context.getItemInHand();
        CustomData data = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
        var linkPos = NbtUtils.readBlockPos(data.copyTag(), "LinkPos").orElse(null);

        if (linkPos == null) {
            if (!be.hasFreePlug()) return InteractionResult.FAIL;
            CustomData.update(DataComponents.CUSTOM_DATA, stack, t -> t.put("LinkPos", NbtUtils.writeBlockPos(pos)));
            return InteractionResult.CONSUME;
        }
        CustomData.update(DataComponents.CUSTOM_DATA, stack, t -> t.remove("LinkPos"));

        if (linkPos.equals(pos) || be.getPlug(linkPos) != -1 || testExceedsRange(level, pos, linkPos)) {
            return InteractionResult.FAIL;
        }
        if (!(level.getBlockEntity(linkPos) instanceof VideoCableConnectorBlockEntity first))
            return InteractionResult.FAIL;

        int[] plugs = first.pickPlugs(be);
        if (plugs == null) return InteractionResult.FAIL;

        first.link(plugs[0], be, plugs[1]);
        stack.consume(1, context.getPlayer());
        return InteractionResult.CONSUME;
    }

    private boolean testExceedsRange(final Level level, final BlockPos childPos, final BlockPos parentPos) {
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
