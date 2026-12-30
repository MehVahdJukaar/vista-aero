package net.mehvahdjukaar.vista_aero.client.video_source;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.mehvahdjukaar.moonlight.api.client.texture_renderer.DynamicTextureRenderer;
import net.mehvahdjukaar.moonlight.api.client.texture_renderer.RenderableDynamicTexture;
import net.mehvahdjukaar.vista.api.client.IVideoSource;
import net.mehvahdjukaar.vista.api.client.TvScreenContext;
import net.mehvahdjukaar.vista_aero.VistaAero;
import net.mehvahdjukaar.vista_aero.common.radar.RadarBlockEntity;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public record RadarVideoSource(RadarBlockEntity radar) implements IVideoSource {
    private static final int SIZE = 64;

    @Override
    public VertexConsumer getScreenVertexConsumer(TvScreenContext ctx) {
        ResourceLocation id = VistaAero.res("radar_" + radar.getBroadcastUUID());
        RadarTexture texture = DynamicTextureRenderer.requestTexture(id, () -> new RadarTexture(id));
        if (texture == null) return ctx.getNoise();
        if (ctx.shouldUpdate()) {
            texture.dots = radar.getDots();
            texture.setUpdateNextTick(true);
        }
        return ctx.getTexture(id);
    }

    private static class RadarTexture extends RenderableDynamicTexture {
        private List<Vec3> dots = List.of();

        public RadarTexture(ResourceLocation id) {
            super(id, SIZE, (RadarTexture t) -> t.doTheRader());
        }

        private void doTheRader() {
            DynamicTextureRenderer.drawAsInGUI(this, g -> {
                g.pose().scale(16f / SIZE, 16f / SIZE, 1);
                g.fill(0, 0, SIZE, SIZE, 0xff003300);

                float scale = SIZE / (RadarBlockEntity.RANGE * 2f);
                for (Vec3 v : dots) {
                    int x = Mth.floor(SIZE / 2f + v.x * scale);
                    int y = Mth.floor(SIZE / 2f - v.z * scale);
                    g.fill(x, y, x + 1, y + 1, 0xff00ff00);
                }
            });
        }
    }
}
