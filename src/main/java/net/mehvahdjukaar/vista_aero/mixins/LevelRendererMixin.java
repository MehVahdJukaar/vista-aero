package net.mehvahdjukaar.vista_aero.mixins;

import net.mehvahdjukaar.vista_aero.client.ThermalLens;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
public class LevelRendererMixin {

    @Inject(method = {"renderSky", "renderClouds"}, at = @At("HEAD"), cancellable = true)
    private void vista_aero$thermalHidesSky(CallbackInfo ci) {
        if (ThermalLens.isActive()) ci.cancel();
    }

}
