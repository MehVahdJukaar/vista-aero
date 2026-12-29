package net.mehvahdjukaar.vista_aero.client.video_source;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.mehvahdjukaar.moonlight.api.client.texture_renderer.DynamicTextureRenderer;
import net.mehvahdjukaar.moonlight.api.client.texture_renderer.RenderableDynamicTexture;
import net.mehvahdjukaar.moonlight.api.util.math.Vec2i;
import net.mehvahdjukaar.vista.api.client.IVideoSource;
import net.mehvahdjukaar.vista.api.client.TvScreenContext;
import net.mehvahdjukaar.vista_aero.VistaAero;
import net.mehvahdjukaar.vista_aero.common.tv.DisplayTextContent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

public record DisplayTextVideoSource(DisplayTextContent content) implements IVideoSource {

    @Override
    public VertexConsumer getScreenVertexConsumer(TvScreenContext ctx) {
        Vec2i size = ctx.tv().getScreenPixelSize();
        ResourceLocation id = VistaAero.res("display_text_" + ctx.tv().getScreenId() + "_" + size.x() + "x" + size.y());
        TextTexture texture = DynamicTextureRenderer.requestTexture(id, () -> new TextTexture(id, size.x() * 8, size.y() * 8));
        if (texture == null) return ctx.getNoise();
        if (ctx.shouldUpdate()) {
            texture.setContent(content);
            texture.setUpdateNextTick(true);
        }
        return ctx.getTexture(id);
    }

    private static class TextTexture extends RenderableDynamicTexture {
        private final TypewriterText typewriter = new TypewriterText(0xffffb545, 40, 60);
        private DisplayTextContent content = new DisplayTextContent(List.of(), 0);
        private int textWidth = 0;

        public TextTexture(ResourceLocation id, int width, int height) {
            super(id, width, height, (TextTexture t) -> t.draw());
        }

        private void setContent(DisplayTextContent content) {
            this.content = content;
            typewriter.setText(content.lines());
        }

        private void draw() {
            Font font = Minecraft.getInstance().font;
            typewriter.tick();
            int rows = typewriter.getRowCount();
            int lineHeight = font.lineHeight + 1;
            int w;
            if (typewriter.isTyping()) {
                w = textWidth;
            } else {
                w = 0;
            }

            for (Component c : content.lines()) {
                w = Math.max(w, font.width(c));
            }
            this.textWidth = w;
            float maxScale = Math.min(getWidth() / (w + 4F), getHeight() / (Math.max(3, rows) * lineHeight + 6f));
            float scale = maxScale > 1 ? (int) maxScale : maxScale;
            int h = (int) (getHeight() / scale);
            int y = switch (content.align()) {
                case 1 -> 2 - h / 2;
                case 2 -> h / 2 - rows * lineHeight;
                default -> 1 - rows * lineHeight / 2;
            };

            DynamicTextureRenderer.drawAsInGUI(this, g -> {
                RenderSystem.disableCull();
                g.fill(0, 0, 16, 16, 0xff140e08);

                g.pose().translate(8, 8, 0);
                g.pose().scale(16 * scale / getWidth(), -16 * scale / getHeight(), 1);
                typewriter.draw(g, font, y);
                g.flush();
                RenderSystem.enableCull();
            });
        }
    }
}
