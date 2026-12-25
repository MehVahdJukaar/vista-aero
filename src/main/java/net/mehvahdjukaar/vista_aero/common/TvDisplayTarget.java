package net.mehvahdjukaar.vista_aero.common;

import com.simibubi.create.content.redstone.displayLink.DisplayLinkContext;
import com.simibubi.create.content.redstone.displayLink.target.SingleLineDisplayTarget;
import net.mehvahdjukaar.vista.common.tv.TVBlock;
import net.mehvahdjukaar.vista.common.tv.TVBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.level.block.state.BlockState;

public class TvDisplayTarget extends SingleLineDisplayTarget {

    @Override
    protected void acceptLine(MutableComponent text, DisplayLinkContext context) {
        BlockPos pos = context.getTargetPos();
        BlockState state = context.level().getBlockState(pos);
        Object be;
        if (state.getBlock() instanceof TVBlock b) {
            be = b.getCableDevice(context.level(), pos, state);
        } else {
            be = context.getTargetBlockEntity();
        }
        if (be instanceof TVBlockEntity tv) {
            tv.setDirectContent(context.blockEntity().getBlockPos(), new DisplayTextContent(text));
        }
    }

    @Override
    protected int getWidth(DisplayLinkContext context) {
        return 32; //TODO: probably wrong check with big tv
    }
}
