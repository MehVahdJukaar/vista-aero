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

public class TabletClientHandler {

    private static final LerpedFloat equipProgress = LerpedFloat.linear().startWithValue(0);
    private static final LerpedFloat dial = LerpedFloat.angular().startWithValue(0);
    private static boolean active = false;

    public static void toggle() {
        active = !active;
    }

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
        if (player == null || !player.isHolding(VistaAero.TABLET.get())) {
            active = false;
            equipProgress.startWithValue(0);
            return;
        }
        equipProgress.chase(active ? 1 : 0, .2f, Chaser.EXP);
        equipProgress.tickChaser();

        InteractionHand hand = InteractionHand.MAIN_HAND;
        if (!player.getMainHandItem().is(VistaAero.TABLET.get())) {
            hand = InteractionHand.OFF_HAND;
        }
        dial.chase(getDialTarget(player.getItemInHand(hand)), .4f, Chaser.EXP);
        dial.tickChaser();

        if (active) {
            KeyMapping attack = mc.options.keyAttack;
            while (attack.consumeClick()) {
                NetworkHelper.sendToServer(new ServerBoundTurnTabletDialPacket(hand));
            }
            attack.setDown(false);
        }
    }

}
