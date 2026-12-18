package net.mehvahdjukaar.vista_aero.common;

import net.mehvahdjukaar.moonlight.api.platform.network.Message;
import net.mehvahdjukaar.vista_aero.VistaAero;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;

public record ServerBoundLinkCablePacket(
        BlockPos firstPos, Direction firstSide, BlockPos secondPos, Direction secondSide,
        InteractionHand hand) implements Message {

    public static final TypeAndCodec<RegistryFriendlyByteBuf, ServerBoundLinkCablePacket> CODEC = Message.makeType(
            VistaAero.res("c2s_link_cable"), ServerBoundLinkCablePacket::new);

    public ServerBoundLinkCablePacket(FriendlyByteBuf buf) {
        this(buf.readBlockPos(), buf.readEnum(Direction.class), buf.readBlockPos(), buf.readEnum(Direction.class),
                buf.readEnum(InteractionHand.class));
    }


    @Override
    public void write(RegistryFriendlyByteBuf buf) {
        buf.writeBlockPos(this.firstPos);
        buf.writeEnum(this.firstSide);
        buf.writeBlockPos(this.secondPos);
        buf.writeEnum(this.secondSide);
        buf.writeEnum(this.hand);
    }

    @Override
    public void handle(Context context) {
        if (context.getPlayer() instanceof ServerPlayer sender) {
            if (!sender.level().hasChunkAt(firstPos) || !sender.canInteractWithBlock(secondPos, 4)) {
                return;
            }
            VideoCableItem.link(sender, firstPos, firstSide, secondPos, secondSide, hand);
        }
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return CODEC.type();
    }
}
