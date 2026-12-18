package net.mehvahdjukaar.vista_aero.common;

import net.mehvahdjukaar.moonlight.api.platform.network.Message;
import net.mehvahdjukaar.vista_aero.VistaAero;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;

public record ServerBoundLinkCablePacket(
        BlockPos firstPos, BlockPos secondPos, InteractionHand hand) implements Message {

    public static final TypeAndCodec<RegistryFriendlyByteBuf, ServerBoundLinkCablePacket> CODEC = Message.makeType(
            VistaAero.res("c2s_link_cable"), ServerBoundLinkCablePacket::new);

    public ServerBoundLinkCablePacket(FriendlyByteBuf buf) {
        this(buf.readBlockPos(), buf.readBlockPos(), buf.readEnum(InteractionHand.class));
    }


    @Override
    public void write(RegistryFriendlyByteBuf buf) {
        buf.writeBlockPos(this.firstPos);
        buf.writeBlockPos(this.secondPos);
        buf.writeEnum(this.hand);
    }

    @Override
    public void handle(Context context) {
        if (context.getPlayer() instanceof ServerPlayer sender) {
            if (!sender.level().hasChunkAt(firstPos) || !sender.canInteractWithBlock(secondPos, 4)) {
                return;
            }
            VideoCableItem.link(sender, firstPos, secondPos, hand);
        }
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return CODEC.type();
    }
}
