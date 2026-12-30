package net.mehvahdjukaar.vista_aero.client.video_source;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import net.mehvahdjukaar.moonlight.api.client.texture_renderer.DynamicTextureRenderer;
import net.mehvahdjukaar.moonlight.api.client.texture_renderer.RenderableDynamicTexture;
import net.mehvahdjukaar.vista.api.client.IVideoSource;
import net.mehvahdjukaar.vista.api.client.TvScreenContext;
import net.mehvahdjukaar.vista_aero.VistaAero;
import net.mehvahdjukaar.vista_aero.common.radar.RadarBlockEntity;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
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
            texture.angle = KineticBlockEntityRenderer.getAngleForBe(radar, radar.getBlockPos(), Direction.Axis.Y);
            texture.setUpdateNextTick(true);
        }
        return ctx.getTexture(id);
    }

    private static class RadarTexture extends RenderableDynamicTexture {
        private List<Vec3> dots = List.of();
        private float angle = 0;

        public RadarTexture(ResourceLocation id) {
            super(id, SIZE, (RadarTexture t) -> t.doTheRader());
        }

        private void doTheRader() {
            DynamicTextureRenderer.drawAsInGUI(this, g -> {
                g.pose().scale(16f / SIZE, 16f / SIZE, 1);
                g.fill(0, 0, SIZE, SIZE, 0xff003300);

                float c = SIZE / 2f;
                float length = SIZE * 0.75f;
                drawLine(g, c, c,
                        c - Mth.sin(angle) * length,
                        c + Mth.cos(angle) * length, 2,
                        0xff7ac57a, true);

                float scale = SIZE / (RadarBlockEntity.RANGE * 2f);
                for (Vec3 v : dots) {
                    int x = Mth.floor(SIZE / 2f + v.x * scale);
                    int y = Mth.floor(SIZE / 2f - v.z * scale);
                    g.fill(x, y, x + 1, y + 1, 0xff00ff00);
                }
            });
        }
    }

    public static void drawLine(GuiGraphics g, float x0, float y0, float x1, float y1,
                                float width, int color, boolean antialias) {
        float dx = x1 - x0;
        float dy = y1 - y0;
        float lengthSq = dx * dx + dy * dy;
        float r = width / 2;

        int minX = Mth.floor(Math.min(x0, x1) - r);
        int minY = Mth.floor(Math.min(y0, y1) - r);
        int maxX = Mth.ceil(Math.max(x0, x1) + r);
        int maxY = Mth.ceil(Math.max(y0, y1) + r);

        g.drawManaged(() -> {
            for (int x = minX; x < maxX; x++) {
                for (int y = minY; y < maxY; y++) {
                    float px = x + 0.5f - x0;
                    float py = y + 0.5f - y0;
                    float t = Mth.clamp((px * dx + py * dy) / lengthSq, 0, 1);
                    float dist = (float) Mth.length(px - dx * t, py - dy * t);

                    float coverage = Mth.clamp(r + 0.5f - dist, 0, 1);
                    if (!antialias) coverage = dist <= r ? 1 : 0;
                    int alpha = (int) (FastColor.ARGB32.alpha(color) * coverage);
                    if (alpha > 0) {
                        g.fill(x, y, x + 1, y + 1, FastColor.ARGB32.color(alpha, color));
                    }
                }
            }
        });
    }
}
