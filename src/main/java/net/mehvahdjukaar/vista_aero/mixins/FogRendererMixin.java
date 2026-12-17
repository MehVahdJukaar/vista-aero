package net.mehvahdjukaar.vista_aero.mixins;

import com.mojang.blaze3d.systems.RenderSystem;
import net.mehvahdjukaar.vista_aero.client.ThermalLens;
import net.minecraft.client.renderer.FogRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FogRenderer.class)
public class FogRendererMixin {

    @Shadow
    private static float fogRed;
    @Shadow
    private static float fogGreen;
    @Shadow
    private static float fogBlue;

    @Inject(method = "setupColor", at = @At("TAIL"))
    private static void vista_aero$nofog(CallbackInfo ci) {
        if (ThermalLens.isActive()) {
            fogRed = 0;
            fogGreen = 0;
            fogBlue = 0;
            RenderSystem.clearColor(0, 0, 0, 0);
        }
    }
}
