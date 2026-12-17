package net.mehvahdjukaar.vista_aero.client;

import com.mojang.blaze3d.platform.NativeImage;
import net.mehvahdjukaar.vista.api.VistaClientApi;
import net.mehvahdjukaar.vista.api.client.ViewFinderLens;
import net.mehvahdjukaar.vista_aero.VistaAero;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class ThermalLens extends ViewFinderLens {

    private static final ResourceLocation SHADER = VistaAero.res("shaders/post/thermal_lens.json");

    public static final TagKey<EntityType<?>> COLD_ENTITIES = TagKey.create(Registries.ENTITY_TYPE, VistaAero.res("cold_entities"));

    private static ResourceLocation lightmap;


    public static ResourceLocation getLightmap() {
        if (lightmap == null) {
            //only blocklight, smoothstep, ramp ramp end of light levels
            DynamicTexture texture = new DynamicTexture(16, 16, false);
            NativeImage pixels = texture.getPixels();
            float ambient = 0.15f;
            for (int block = 0; block < 16; block++) {
                float glow = Mth.clampedMap(block, 9, 15, 0, 1);
                float brightness = Mth.lerp(glow * glow, ambient, 1);
                int b = (int) (255 * brightness);
                for (int sky = 0; sky < 16; sky++) {
                    pixels.setPixelRGBA(block, sky, FastColor.ABGR32.color(255, b, b, b));
                }
            }
            texture.upload();
            lightmap = Minecraft.getInstance().getTextureManager().register("vista_aero_thermal_lightmap", texture);
        }
        return lightmap;
    }

    public static boolean isActive() {
        return VistaClientApi.getActiveLens() instanceof ThermalLens;
    }

    @Override
    public boolean isFor(ItemStack stack) {
        return stack.is(Items.MAGMA_CREAM);
    }

    @Override
    public ResourceLocation getPostShader(ItemStack stack) {
        return SHADER;
    }
}
