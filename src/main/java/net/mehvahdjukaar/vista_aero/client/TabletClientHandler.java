package net.mehvahdjukaar.vista_aero.client;

import net.createmod.catnip.animation.LerpedFloat;
import net.createmod.catnip.animation.LerpedFloat.Chaser;
import net.mehvahdjukaar.vista_aero.VistaAero;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

public class TabletClientHandler {

    private static final LerpedFloat equipProgress = LerpedFloat.linear().startWithValue(0);
    private static boolean active = false;

    public static void toggle() {
        active = !active;
    }

    public static float getEquipProgress(float partialTicks) {
        return equipProgress.getValue(partialTicks);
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
    }

}
