package net.mehvahdjukaar.vista_aero.integration.supplementaries;

import net.mehvahdjukaar.moonlight.api.platform.ClientHelper;
import net.mehvahdjukaar.supplementaries.reg.ModRegistry;

public class SuppCompatClient {
    public static void registerBlockEntityRenderers(ClientHelper.BlockEntityRendererEvent event) {
        event.register(ModRegistry.SPEAKER_BLOCK_TILE.get(), SpeakerBlockTileRenderer::new);
    }
}