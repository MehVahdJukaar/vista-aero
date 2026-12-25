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

import java.util.List;

public record DisplayTextVideoSource(DisplayTextContent content) implements IVideoSource {

    @Override
    public VertexConsumer getScreenVertexConsumer(TvScreenContext ctx) {
        Vec2i size = ctx.tv().getScreenPixelSize();
        ResourceLocation id = VistaAero.res("display_text_" + ctx.tv().asBlockEntity().getBlockPos().asLong() + "_" + size.x() + "x" + size.y());
        TextTexture texture = DynamicTextureRenderer.requestTexture(id, () -> new TextTexture(id, size.x() * 8, size.y() * 8));
        if (texture == null) return ctx.getNoise();
        if (ctx.shouldUpdate()) {
            texture.setLines(content.lines());
            texture.setUpdateNextTick(true);
        }
        return ctx.getTexture(id);
    }

    private static class TextTexture extends RenderableDynamicTexture {
        private final long[] changedTime = new long[DisplayTextContent.LINES];
        private List<Component> lines = DisplayTextContent.EMPTY.lines();

        public TextTexture(ResourceLocation id, int width, int height) {
            super(id, width, height, (TextTexture t) -> t.draw());
        }

        private void setLines(List<Component> newLines) {
            for (int i = 0; i < newLines.size(); i++) {
                if (!newLines.get(i).equals(this.lines.get(i))) {
                    this.changedTime[i] = Minecraft.getInstance().level.getGameTime();
                }
            }
            this.lines = newLines;
        }

        private void draw() {
            Font font = Minecraft.getInstance().font;
            int w = 0;

            for (Component c : lines) {
                w = Math.max(w, font.width(c));
            }
            float scale = Math.min(getWidth() / (w + 4f), getHeight() / 36f);
            int h = (int) (getHeight() / scale);
            int[] y = {-4, 2 - h / 2, h / 2 - 10};

            DynamicTextureRenderer.drawAsInGUI(this, g -> {
                RenderSystem.disableCull();
                g.fill(0, 0, 16, 16, 0xff000000);

                g.pose().translate(8, 8, 0);
                g.pose().scale(16 * scale / getWidth(), -16 * scale / getHeight(), 1);
                for (int i = 0; i < lines.size(); i++) {
                    Component c = lines.get(i);
                    g.drawString(font, typed(c, changedTime[i]), -font.width(c) / 2, y[i], -1, false);
                }
                g.flush();
                RenderSystem.enableCull();
            });
        }

        private FormattedCharSequence typed(Component line, long startTime) {
            return sink -> {
                long[] left = {Minecraft.getInstance().level.getGameTime() - startTime};
                return line.getVisualOrderText().accept((i, style, c) -> (left[0]-- > 0) && sink.accept(i, style, c));
            };
        }
    }
}
