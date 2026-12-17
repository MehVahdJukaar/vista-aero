package net.mehvahdjukaar.vista_aero.client;

import net.mehvahdjukaar.vista.api.VistaClientApi;
import net.mehvahdjukaar.vista.api.client.ViewFinderLens;
import net.mehvahdjukaar.vista_aero.VistaAero;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

public class ThermalLens extends ViewFinderLens {

    private static final ResourceLocation TEXTURE = VistaAero.res("textures/entity/view_finder/lenses/magma_cream.png");
    private static final ResourceLocation SHADER = VistaAero.res("shaders/post/thermal_lens.json");

    public static boolean isActive() {
        return VistaClientApi.getActiveLens() instanceof ThermalLens;
    }

    @Override
    public ResourceLocation getPostShader(ItemStack stack) {
        return SHADER;
    }

    @Override
    public ResourceLocation getTexture(ItemStack stack) {
        return TEXTURE;
    }
}
