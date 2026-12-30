package net.mehvahdjukaar.vista_aero.client;

import net.createmod.catnip.animation.LerpedFloat;
import net.createmod.catnip.animation.LerpedFloat.Chaser;
import net.mehvahdjukaar.moonlight.api.platform.network.NetworkHelper;
import net.mehvahdjukaar.vista_aero.VistaAero;
import net.mehvahdjukaar.vista_aero.common.tablet.TabletItem;
import net.mehvahdjukaar.vista_aero.network.ServerBoundTurnTabletDialPacket;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public class TabletClientHandler {

    private static final LerpedFloat equipProgress = LerpedFloat.linear().startWithValue(0);
    private static final LerpedFloat dial = LerpedFloat.angular().startWithValue(0);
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
        InteractionHand hand = InteractionHand.MAIN_HAND;
        if (!player.getMainHandItem().is(VistaAero.HANDHELD_MONITOR.get())) {
            hand = InteractionHand.OFF_HAND;
        }
        ItemStack stack = player.getItemInHand(hand);
        updateAudio(TabletScreen.get(stack));
        boolean active = TabletItem.isOn(stack);
        equipProgress.chase(active ? 1 : 0, 0.2f, Chaser.EXP);
        equipProgress.tickChaser();

        dial.chase(getDialTarget(stack), 0.4f, Chaser.EXP);
        dial.tickChaser();

        if (active) {
            KeyMapping attack = mc.options.keyAttack;
            while (attack.consumeClick()) {
                NetworkHelper.sendToServer(new ServerBoundTurnTabletDialPacket(hand));
            }
            attack.setDown(false);
        }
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
