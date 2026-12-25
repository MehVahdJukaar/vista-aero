package net.mehvahdjukaar.vista_aero.common;

import com.simibubi.create.api.behaviour.display.DisplayTarget;
import com.simibubi.create.content.redstone.displayLink.DisplayLinkContext;
import com.simibubi.create.content.redstone.displayLink.target.DisplayTargetStats;
import net.mehvahdjukaar.vista.common.tv.TVBlock;
import net.mehvahdjukaar.vista.common.tv.TVBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

public class TvDisplayTarget extends DisplayTarget {

    @Override
    public void acceptText(int line, List<MutableComponent> text, DisplayLinkContext context) {
        BlockPos pos = context.getTargetPos();
        BlockState state = context.level().getBlockState(pos);
        Object be;
        if (state.getBlock() instanceof TVBlock b) {
            be = b.getCableDevice(context.level(), pos, state);
        } else {
            be = context.getTargetBlockEntity();
        }
        if (be instanceof TVBlockEntity tv) {
            DisplayTextContent old = tv.getDirectContent() instanceof DisplayTextContent c ? c : DisplayTextContent.EMPTY;
            List<Component> lines = new ArrayList<>(old.lines());
            for (int i = 0; i < lines.size(); i++) {
                if (!this.isReserved(i + 1, tv, context)) {
                    lines.set(i, Component.empty());
                }
            }
            lines.set(line, text.get(0));
            reserve(line + 1, tv, context);
            tv.setDirectContent(context.blockEntity().getBlockPos(), new DisplayTextContent(lines));
        }
    }

    @Override
    public DisplayTargetStats provideStats(DisplayLinkContext context) {
        return new DisplayTargetStats(DisplayTextContent.LINES, 32, this); //TODO: probably wrong check with big tv
    }

    @Override
    public Component getLineOptionText(int line) {
        return Component.translatable("vista_aero.display_target.line_" + line);
    }
}
