package net.mehvahdjukaar.vista_aero.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.mehvahdjukaar.moonlight.api.client.texture_renderer.DynamicTextureRenderer;
import net.mehvahdjukaar.moonlight.api.client.texture_renderer.RenderableDynamicTexture;
import net.mehvahdjukaar.moonlight.api.util.math.Vec2i;
import net.mehvahdjukaar.vista.api.client.IVideoSource;
import net.mehvahdjukaar.vista.api.client.TvScreenContext;
import net.mehvahdjukaar.vista_aero.VistaAero;
import net.mehvahdjukaar.vista_aero.common.DisplayTextContent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;

public record DisplayTextVideoSource(DisplayTextContent content) implements IVideoSource {

    @Override
    public VertexConsumer getScreenVertexConsumer(TvScreenContext ctx) {
        Vec2i size = ctx.tv().getScreenPixelSize();
        ResourceLocation id = VistaAero.res("display_text_" + ctx.tv().asBlockEntity().getBlockPos().asLong() + "_" + size.x() + "x" + size.y());
        TextTexture texture = DynamicTextureRenderer.requestTexture(id, () -> new TextTexture(id, size.x() * 8, size.y() * 8));
        if (texture == null) return ctx.getNoise();
        if (ctx.shouldUpdate()) {
            texture.text = content.text();
            texture.typedChars = ctx.tv().getPlaybackTicks();
            texture.setUpdateNextTick(true);
        }
        return ctx.getTexture(id);
    }

    private static class TextTexture extends RenderableDynamicTexture {
        private Component text = Component.empty();
        private int typedChars = 0;

        public TextTexture(ResourceLocation id, int width, int height) {
            super(id, width, height, (TextTexture t) -> t.draw());
        }

        private void draw() {
            Font font = Minecraft.getInstance().font;
            int w = font.width(text);
            float scale = Math.min(getWidth() / (w + 4f), getHeight() / 12f);

            DynamicTextureRenderer.drawAsInGUI(this, g -> {
                RenderSystem.disableCull();
                g.fill(0, 0, 16, 16, 0xff000000);

                g.pose().translate(8, 8, 0);
                g.pose().scale(16 * scale / getWidth(), -16 * scale / getHeight(), 1);
                g.drawString(font, typed(text), -w / 2, -4, -1, false);
                g.flush();
                RenderSystem.enableCull();
            });
        }

        private FormattedCharSequence typed(Component line) {
            return sink -> {
                int[] left = {typedChars};
                return line.getVisualOrderText().accept((i, style, c) -> (left[0]-- > 0) && sink.accept(i, style, c));
            };
        }
    }
}
