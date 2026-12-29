package net.mehvahdjukaar.vista_aero.common.tablet;

import net.mehvahdjukaar.vista_aero.VistaAero;
import net.mehvahdjukaar.vista_aero.client.TabletClientHandler;
import net.mehvahdjukaar.vista_aero.common.antenna.BroadcastAntennaBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

public class TabletItem extends Item {

    public TabletItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext ctx) {
        Player player = ctx.getPlayer();
        if (player == null || player.isShiftKeyDown())
            return InteractionResult.PASS;
        Level level = ctx.getLevel();
        BlockPos pos = ctx.getClickedPos();

        if (level.getBlockEntity(pos) instanceof BroadcastAntennaBlockEntity antenna) {
            if (!level.isClientSide) {
                int freq = antenna.getFrequency();
                stack.set(VistaAero.FREQUENCY.get(), freq);
                level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, .25F, .1f);
                player.displayClientMessage(Component.translatable("vista_aero.gui.antenna.frequency").append(": " + freq), true);
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level world, Player player, InteractionHand hand) {
        ItemStack heldItem = player.getItemInHand(hand);

        if (!player.isShiftKeyDown()) {
            if (world.isClientSide) {
                TabletClientHandler.toggle();
            }
            player.getCooldowns().addCooldown(this, 2);
        }

        return InteractionResultHolder.pass(heldItem);
    }

    public static int getFrequency(ItemStack stack) {
        return stack.getOrDefault(VistaAero.FREQUENCY.get(), 0);
    }

    public static int getChannel(ItemStack stack) {
        return stack.getOrDefault(VistaAero.CHANNEL.get(), 0);
    }


    public static void turnDial(ServerPlayer player, ItemStack stack) {
        if (stack.getItem() instanceof TabletItem) {
            stack.set(VistaAero.CHANNEL.get(), (getChannel(stack) + 1) % 4);
            player.level().playSound(null, player,
                    SoundEvents.COMPARATOR_CLICK, SoundSource.PLAYERS, 0.4f, 1.4f);
        }
    }

    //or it dips every time the dial turns
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || !newStack.is(oldStack.getItem());
    }
}
