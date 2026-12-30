package net.mehvahdjukaar.vista_aero.configs;

import net.mehvahdjukaar.moonlight.api.platform.configs.ConfigBuilder;
import net.mehvahdjukaar.moonlight.api.platform.configs.ConfigType;
import net.mehvahdjukaar.moonlight.api.platform.configs.ModConfigHolder;
import net.mehvahdjukaar.vista_aero.VistaAero;

import java.util.function.Supplier;

public class VistaAeroConfigs {

    public static final ModConfigHolder SPEC;
    public static final Supplier<Integer> ANTENNA_RANGE;

    static {
        ConfigBuilder builder = ConfigBuilder.create(VistaAero.MOD_ID, ConfigType.COMMON_SYNCED);

        builder.icon("broadcast_antenna").push("broadcast_antenna");
        ANTENNA_RANGE = builder
                .comment("Range of a base antenna. Each rod or bar on top adds half of this")
                .define("range", 64, 16, 4096);
        builder.pop();

        SPEC = builder.build();
        SPEC.forceLoad();
    }

    public static void init() {

    }

    public static int getAntennaRangePerRod() {
        return ANTENNA_RANGE.get() / 2;
    }
}
