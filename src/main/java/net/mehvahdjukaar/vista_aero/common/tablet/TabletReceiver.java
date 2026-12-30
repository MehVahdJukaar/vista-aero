package net.mehvahdjukaar.vista_aero.common.tablet;

import net.mehvahdjukaar.vista.common.cable.CableSignal;
import net.mehvahdjukaar.vista.common.cable.ICableConsumer;
import net.mehvahdjukaar.vista_aero.common.antenna.BroadcastAntennaBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public record TabletReceiver(ServerPlayer player, ItemStack stack) implements ICableConsumer {

    @Override
    public BlockPos getReceiverPos() {
        return player.blockPosition();
    }

    @Override
    public List<BlockPos> getPossibleCablePositions() {
        return BroadcastAntennaBlockEntity.getAntennasReaching(player.level(), this.getReceiverPos(), TabletItem.getFrequency(stack));
    }

    @Override
    public void setCableChannels(List<CableSignal> signals) {
        if (!TabletItem.isOn(stack)) return;
        TabletItem.setSignals(player.level(), stack, signals);
    }
}
