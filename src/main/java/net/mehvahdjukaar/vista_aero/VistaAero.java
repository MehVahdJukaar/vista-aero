package net.mehvahdjukaar.vista_aero;

import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.common.Mod;

@Mod(VistaAero.MOD_ID)
public class VistaAero {
    public static final String MOD_ID = "vista_aero";

    public static ResourceLocation res(String name) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, name);
    }
}
