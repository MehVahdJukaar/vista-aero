package net.mehvahdjukaar.vista_aero.client;

import com.mojang.blaze3d.platform.NativeImage;
import net.mehvahdjukaar.vista.api.VistaClientApi;
import net.mehvahdjukaar.vista.api.client.ViewFinderLens;
import net.mehvahdjukaar.vista_aero.VistaAero;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class NightVisionLens extends ViewFinderLens {

    private static final ResourceLocation SHADER = VistaAero.res("shaders/post/night_vision_lens.json");

    private static ResourceLocation lightmap;

    public static ResourceLocation getLightmap() {
        if (lightmap == null) {
            DynamicTexture texture = new DynamicTexture(16, 16, false);
            NativeImage pixels = texture.getPixels();
            for (int block = 0; block < 16; block++) {
                for (int sky = 0; sky < 16; sky++) {
                    int maxL = Math.max(block, sky);
                    int b = (int) (255 * Mth.lerp(maxL / 15f, 0.45f, 1));
                    pixels.setPixelRGBA(block, sky, FastColor.ABGR32.color(255, b, b, b));
                }
            }
            texture.upload();
            lightmap = Minecraft.getInstance().getTextureManager().register("vista_aero_night_vision_lightmap", texture);
        }
        return lightmap;
    }

    public static boolean isActive() {
        return VistaClientApi.getActiveLens() instanceof NightVisionLens;
    }

    @Override
    public boolean isFor(ItemStack stack) {
        return stack.is(Items.TINTED_GLASS);
    }

    @Override
    public ResourceLocation getPostShader(ItemStack stack) {
        return SHADER;
    }
}
