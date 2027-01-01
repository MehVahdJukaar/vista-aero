package net.mehvahdjukaar.vista_aero.client;

import net.createmod.catnip.animation.LerpedFloat;
import net.createmod.catnip.animation.LerpedFloat.Chaser;
import net.mehvahdjukaar.moonlight.api.platform.network.NetworkHelper;
import net.mehvahdjukaar.vista.client.ClickTracker;
import net.mehvahdjukaar.vista_aero.VistaAero;
import net.mehvahdjukaar.vista_aero.common.tablet.TabletItem;
import net.mehvahdjukaar.vista_aero.network.ServerBoundTurnTabletDialPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public class TabletClientHandler {

    private static final LerpedFloat equipProgress = LerpedFloat.linear().startWithValue(0);
    private static final LerpedFloat dial = LerpedFloat.angular().startWithValue(0);
    private static final ClickTracker ATTACK_CLICK = new ClickTracker(1);
    @Nullable
    private static TabletScreen heldScreen = null;

    public static float getEquipProgress(float partialTicks) {
        return equipProgress.getValue(partialTicks);
    }

    public static float getDialAngle(float partialTicks) {
        return dial.getValue(partialTicks);
    }

    public static float getDialTarget(ItemStack stack) {
        return -90 * TabletItem.getChannel(stack);
    }

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.isPaused()) {
            return;
        }

        LocalPlayer player = mc.player;
        if (player == null) {
            TabletScreen.clear();
            heldScreen = null;
        } else {
            TabletScreen.tickAll();
        }

        if (player == null || !player.isHolding(VistaAero.HANDHELD_MONITOR.get())) {
            equipProgress.startWithValue(0);
            updateAudio(null);
            return;
        }
        ItemStack stack = player.getItemInHand(getTabletHand(player));
        updateAudio(TabletScreen.get(stack));
        boolean active = TabletItem.isOn(stack);
        equipProgress.chase(active ? 1 : 0, 0.2f, Chaser.EXP);
        equipProgress.tickChaser();

        dial.chase(getDialTarget(stack), 0.4f, Chaser.EXP);
        dial.tickChaser();
    }

    public static boolean onPlayerAttack() {
        LocalPlayer player = Minecraft.getInstance().player;
        InteractionHand hand = getTabletHand(player);
        ItemStack stack = player.getItemInHand(hand);
        if (!stack.is(VistaAero.HANDHELD_MONITOR.get()) || !TabletItem.isOn(stack)) {
            return false;
        }

        if (ATTACK_CLICK.isNewClick()) {
            NetworkHelper.sendToServer(new ServerBoundTurnTabletDialPacket(hand));
        }
        return true;
    }

    private static InteractionHand getTabletHand(LocalPlayer player) {
        if (player.getMainHandItem().is(VistaAero.HANDHELD_MONITOR.get())) {
            return InteractionHand.MAIN_HAND;
        }
        return InteractionHand.OFF_HAND;
    }

    private static void updateAudio(@Nullable TabletScreen screen) {
        if (heldScreen != null && heldScreen != screen) {
            heldScreen.getVideoSource().updateAudio(heldScreen, false);
        }
        heldScreen = screen;
        if (screen != null) {
            screen.getVideoSource().updateAudio(screen, true);
        }
    }

}
