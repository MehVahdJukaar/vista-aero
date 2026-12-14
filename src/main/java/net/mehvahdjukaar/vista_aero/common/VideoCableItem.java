package net.mehvahdjukaar.vista_aero.common;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.SubLevel;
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
        if (!(level.getBlockEntity(pos) instanceof VideoCableConnectorBlockEntity)) return super.useOn(context);
        if (level.isClientSide) return InteractionResult.SUCCESS;

        ItemStack stack = context.getItemInHand();
        CustomData data = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
        var linkPos = NbtUtils.readBlockPos(data.copyTag(), "LinkPos").orElse(null);

        if (linkPos == null) {
            CustomData.update(DataComponents.CUSTOM_DATA, stack, t -> t.put("LinkPos", NbtUtils.writeBlockPos(pos)));
            return InteractionResult.CONSUME;
        }
        CustomData.update(DataComponents.CUSTOM_DATA, stack, t -> t.remove("LinkPos"));

        if (level.getBlockEntity(linkPos) instanceof VideoCableConnectorBlockEntity && !linkPos.equals(pos)
                && !testExceedsRange(level, pos, linkPos)) {
            this.addSpring(level, linkPos, pos, true);
            this.addSpring(level, pos, linkPos, false);
            stack.consume(1, context.getPlayer());
        }
        return InteractionResult.CONSUME;
    }

    private VideoCableConnectorBlockEntity addSpring(final Level level, final BlockPos placedPos, final BlockPos childPos, final boolean controller) {
        final VideoCableConnectorBlockEntity parentSpring = (VideoCableConnectorBlockEntity) level.getBlockEntity(placedPos);

        parentSpring.setController(controller);

        final SubLevel subLevel = Sable.HELPER.getContaining(level, childPos);
        parentSpring.setPartnerPos(childPos, subLevel != null ? subLevel.getUniqueId() : null);

        return parentSpring;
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
