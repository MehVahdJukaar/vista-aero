package net.mehvahdjukaar.vista_aero.mixins;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.mehvahdjukaar.vista_aero.client.ThermalLens;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EntityRenderer.class)
public class EntityRendererMixin {

    @ModifyReturnValue(method = "getPackedLightCoords", at = @At("RETURN"))
    private int vistaaero$getLightCoord(int original, Entity entity, float partialTick) {
        return entity instanceof LivingEntity && !entity.getType().is(ThermalLens.COLD_ENTITIES) && ThermalLens.isActive() ? LightTexture.FULL_BRIGHT : original;
    }
}
