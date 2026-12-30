package net.mehvahdjukaar.vista_aero.common.tablet;

import net.mehvahdjukaar.vista.common.cable.CableChannel;
import net.mehvahdjukaar.vista.common.cable.CableSignal;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import java.util.List;


//start time is of the tuned one
public record TabletSignals(List<CableSignal> signals, long startTime) {

    private static final StreamCodec<RegistryFriendlyByteBuf, CableSignal> SIGNAL_CODEC = StreamCodec.composite(
            ByteBufCodecs.fromCodecWithRegistries(CableChannel.CODEC), CableSignal::channel,
            ByteBufCodecs.FLOAT, CableSignal::strength,
            CableSignal::new);

    public static final StreamCodec<RegistryFriendlyByteBuf, TabletSignals> STREAM_CODEC = StreamCodec.composite(
            SIGNAL_CODEC.apply(ByteBufCodecs.list()), TabletSignals::signals,
            ByteBufCodecs.VAR_LONG, TabletSignals::startTime,
            TabletSignals::new);
}
