package net.mehvahdjukaar.vista_aero.common.tablet;

import net.mehvahdjukaar.moonlight.api.util.Utils;
import net.mehvahdjukaar.vista.VistaMod;
import net.mehvahdjukaar.vista.api.VideoContent;
import net.mehvahdjukaar.vista.api.VistaApi;
import net.mehvahdjukaar.vista.common.cable.CableNetwork;
import net.mehvahdjukaar.vista.common.cable.CableSignal;
import net.mehvahdjukaar.vista.common.picture_tape.PictureTapeContent;
import net.mehvahdjukaar.vista.common.picture_tape.PictureTapeMaps;
import net.mehvahdjukaar.vista_aero.VistaAero;
import net.mehvahdjukaar.vista_aero.common.antenna.BroadcastAntennaBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.*;

public class TabletItem extends Item {

    private static final int MOVING_UPDATE_INTERVAL = 5;
    private static final int UPDATE_INTERVAL = 20;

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
                boolean changed = freq != getFrequency(stack);
                stack.set(VistaAero.FREQUENCY.get(), freq);
                if (changed) {
                    stack.remove(VistaAero.TUNED_CHANNEL.get());
                    if (isOn(stack)) turnOn((ServerPlayer) player, stack);
                }
                level.playSound(null, pos, VistaMod.TV_TURN_ON_SOUND.get(), SoundSource.BLOCKS, 0.4f, 1);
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
            if (player instanceof ServerPlayer sp) {
                if (isOn(heldItem)) {
                    turnOff(player, heldItem);
                } else {
                    turnOn(sp, heldItem);
                    world.playSound(null, player, VistaMod.TV_TURN_ON_SOUND.get(), SoundSource.PLAYERS, 0.5f, 1.2f);
                }
            }
            player.getCooldowns().addCooldown(this, 2);
        }

        return InteractionResultHolder.pass(heldItem);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (!isOn(stack) || !(entity instanceof ServerPlayer player)) return;
        boolean isHeld = player.getMainHandItem() == stack || player.getOffhandItem() == stack;
        if (!isHeld) {
            turnOff(player, stack);
            return;
        }
        int interval = player.getKnownMovement().lengthSqr() > 0 ? MOVING_UPDATE_INTERVAL : UPDATE_INTERVAL;
        if ((level.getGameTime() + player.getId()) % interval == 0) {
            CableNetwork.markChanged(level, new TabletReceiver(player, stack));
        }

        if (getContent(stack) instanceof VideoContent.Pictures(PictureTapeContent pictures) && (pictures.size() > 0)) {
            int speed = Math.max(1, pictures.playbackSpeed());
            int ticks = (int) (level.getGameTime() - getStartTime(stack));
            if (ticks % speed == 0) {
                PictureTapeMaps.sendFrameMaps(player, pictures, (ticks / speed) % pictures.size());
            }
        }
    }

    @Override
    public boolean onDroppedByPlayer(ItemStack stack, Player player) {
        if (isOn(stack)) turnOff(player, stack);
        return super.onDroppedByPlayer(stack, player);
    }

    private static void turnOn(ServerPlayer player, ItemStack stack) {
        stack.set(VistaAero.TABLET_SIGNALS.get(), new TabletSignals(List.of(), player.level().getGameTime()));
        CableNetwork.markChanged(player.level(), new TabletReceiver(player, stack));
    }

    private static void turnOff(Player player, ItemStack stack) {
        stack.remove(VistaAero.TABLET_SIGNALS.get());
        player.level().playSound(null, player, VistaMod.TV_TURN_OFF_SOUND.get(), SoundSource.PLAYERS, 0.5f, 1.2f);
    }

    public static List<VistaApi.FeedViewer> getFeedViewers(ServerLevel level) {
        List<VistaApi.FeedViewer> viewers = new ArrayList<>();
        for (ServerPlayer player : level.players()) {
            for (InteractionHand h : InteractionHand.values()) {
                if (getContent(player.getItemInHand(h)) instanceof VideoContent.Live(UUID feedId)) {
                    viewers.add(new VistaApi.FeedViewer(player.blockPosition(), feedId));
                }
            }
        }
        return viewers;
    }

    public static boolean isOn(ItemStack stack) {
        return stack.has(VistaAero.TABLET_SIGNALS.get());
    }

    @Nullable
    public static CableSignal getTunedSignal(ItemStack stack) {
        TabletSignals received = stack.get(VistaAero.TABLET_SIGNALS.get());
        if (received == null) return null;
        int i = getTunedIndex(stack, received.signals());
        if (i == -1) {
            return null;
        }
        return received.signals().get(i);
    }

    public static VideoContent getContent(ItemStack stack) {
        CableSignal tuned = getTunedSignal(stack);
        if (tuned != null) return tuned.channel().content();
        if (isOn(stack)) {
            return VideoContent.NOISE;
        } else {
            return VideoContent.NONE;
        }
    }

    public static long getStartTime(ItemStack stack) {
        return stack.get(VistaAero.TABLET_SIGNALS.get()).startTime();
    }

    public static int getTunedIndex(ItemStack stack, List<CableSignal> signals) {
        UUID tuned = stack.get(VistaAero.TUNED_CHANNEL.get());
        for (int i = 0; i < signals.size(); i++) {
            if (tuned == null || signals.get(i).channel().id().equals(tuned)) {
                return i;
            }
        }
        return -1;
    }

    public static void setSignals(Level level, ItemStack stack, List<CableSignal> signals) {
        VideoContent old = getContent(stack);
        stack.set(VistaAero.TABLET_SIGNALS.get(), new TabletSignals(signals, getStartTime(stack)));
        restartIfChanged(level, stack, old);
    }

    private static void restartIfChanged(Level level, ItemStack stack, VideoContent old) {
        if (!getContent(stack).equals(old)) {
            List<CableSignal> signals = stack.get(VistaAero.TABLET_SIGNALS.get()).signals();
            stack.set(VistaAero.TABLET_SIGNALS.get(), new TabletSignals(signals, level.getGameTime()));
        }
    }

    public static int getFrequency(ItemStack stack) {
        return stack.getOrDefault(VistaAero.FREQUENCY.get(), 0);
    }

    public static int getChannel(ItemStack stack) {
        return stack.getOrDefault(VistaAero.CHANNEL.get(), 0);
    }


    public static void turnDial(ServerPlayer player, ItemStack stack) {
        if (stack.getItem() instanceof TabletItem && isOn(stack)) {
            stack.set(VistaAero.CHANNEL.get(), (getChannel(stack) + 1) % 4);
            player.level().playSound(null, player,
                    SoundEvents.COMPARATOR_CLICK, SoundSource.PLAYERS, 0.4f, 1.4f);
            cycleChannel(player, stack);
        }
    }

    private static void cycleChannel(ServerPlayer player, ItemStack stack) {
        List<CableSignal> signals = stack.get(VistaAero.TABLET_SIGNALS.get()).signals();
        if (!signals.isEmpty()) {
            VideoContent old = getContent(stack);
            int next = (getTunedIndex(stack, signals) + 1) % signals.size();
            stack.set(VistaAero.TUNED_CHANNEL.get(), signals.get(next).channel().id());
            restartIfChanged(player.level(), stack, old);
            player.displayClientMessage(Component.translatable("message.vista.television.channel",
                    next + 1, signals.size()), true);

            if (signals.size() > 1) {
                isDoomscrolling(player);
            }
        }
    }

    private static final Map<ServerPlayer, ScrollStreak> SCROLL_STREAKS = new WeakHashMap<>();

    private static void isDoomscrolling(ServerPlayer player) {
        long now = player.level().getGameTime();
        ScrollStreak last = SCROLL_STREAKS.get(player);
        int count = 1;
        if (last != null && now - last.time < 15) {
            count += last.count;
        }
        SCROLL_STREAKS.put(player, new ScrollStreak(now, count));
        if (count >= 4) {
            Utils.awardAdvancement(player, VistaAero.res("husbandry/doomscrolling"));
        }
    }

    //or it dips every time the dial turns
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || !newStack.is(oldStack.getItem());
    }

    private record ScrollStreak(long time, int count) {
    }
}
