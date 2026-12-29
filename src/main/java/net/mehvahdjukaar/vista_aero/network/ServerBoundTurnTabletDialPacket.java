package net.mehvahdjukaar.vista_aero.network;

import net.mehvahdjukaar.moonlight.api.platform.network.Message;
import net.mehvahdjukaar.vista_aero.VistaAero;
import net.mehvahdjukaar.vista_aero.common.tablet.TabletItem;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;

public record ServerBoundTurnTabletDialPacket(InteractionHand hand) implements Message {

    public static final TypeAndCodec<RegistryFriendlyByteBuf, ServerBoundTurnTabletDialPacket> CODEC = Message.makeType(
            VistaAero.res("c2s_turn_tablet_dial"), ServerBoundTurnTabletDialPacket::new);

    public ServerBoundTurnTabletDialPacket(FriendlyByteBuf buf) {
        this(buf.readEnum(InteractionHand.class));
    }

    @Override
    public void write(RegistryFriendlyByteBuf buf) {
        buf.writeEnum(this.hand);
    }

    @Override
    public void handle(Context context) {
        if (context.getPlayer() instanceof ServerPlayer sender) {
            TabletItem.turnDial(sender, sender.getItemInHand(hand));
        }
    }


    @Override
    public Type<? extends CustomPacketPayload> type() {
        return CODEC.type();
    }


}
