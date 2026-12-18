package net.mehvahdjukaar.vista_aero.mixins;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.mehvahdjukaar.vista_aero.client.NightVisionLens;
import net.mehvahdjukaar.vista_aero.client.ThermalLens;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LightTexture.class)
public class LightTextureMixin {

    @ModifyExpressionValue(method = "turnOnLightLayer", at = @At(value = "FIELD",
            target = "Lnet/minecraft/client/renderer/LightTexture;lightTextureLocation:Lnet/minecraft/resources/ResourceLocation;"))
    private ResourceLocation vistaaero$thermalMap(ResourceLocation original) {
        if (ThermalLens.isActive()) return ThermalLens.getLightmap();
        if (NightVisionLens.isActive()) return NightVisionLens.getLightmap();
        return original;
    }
}
