package net.mehvahdjukaar.vista_aero.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.simibubi.create.foundation.gui.AllIcons;
import net.createmod.catnip.theme.Color;
import net.mehvahdjukaar.vista_aero.VistaAero;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

public class VistaAeroIcons extends AllIcons {

    public static final ResourceLocation ICON_ATLAS = VistaAero.res("textures/gui/icons.png");
    public static final int ICON_ATLAS_SIZE = 64;

    public static final VistaAeroIcons RADAR_ALL = new VistaAeroIcons(0, 0);
    public static final VistaAeroIcons RADAR_HOSTILE = new VistaAeroIcons(1, 0);
    public static final VistaAeroIcons RADAR_PASSIVE = new VistaAeroIcons(2, 0);
    public static final VistaAeroIcons RADAR_PLAYERS = new VistaAeroIcons(3, 0);

    private final int iconX;
    private final int iconY;

    public VistaAeroIcons(int x, int y) {
        super(x, y);
        this.iconX = x * 16;
        this.iconY = y * 16;
    }

    @Override
    public void bind() {
        RenderSystem.setShaderTexture(0, ICON_ATLAS);
    }

    @Override
    public void render(GuiGraphics graphics, int x, int y) {
        graphics.blit(ICON_ATLAS, x, y, 0, this.iconX, iconY, 16, 16, ICON_ATLAS_SIZE, ICON_ATLAS_SIZE);
    }

    @Override
    public void render(PoseStack ms, MultiBufferSource buffer, int color) {
        VertexConsumer builder = buffer.getBuffer(RenderType.text(ICON_ATLAS));
        Matrix4f matrix = ms.last().pose();
        Color rgb = new Color(color);


        float u1 = this.iconX * 1f / ICON_ATLAS_SIZE;
        float u2 = (this.iconX + 16) * 1f / ICON_ATLAS_SIZE;
        float v1 = this.iconY * 1f / ICON_ATLAS_SIZE;
        float v2 = (this.iconY + 16) * 1f / ICON_ATLAS_SIZE;

        this.vertex(builder, matrix, 0, 0, rgb, u1, v1);
        this.vertex(builder, matrix, 0, 1, rgb, u1, v2);
        this.vertex(builder, matrix, 1, 1, rgb, u2, v2);
        this.vertex(builder, matrix, 1, 0, rgb, u2, v1);
    }

    private void vertex(VertexConsumer builder, Matrix4f matrix, float x, float y, Color rgb, float u, float v) {
        builder.addVertex(matrix, x, y, 0)
                .setColor(rgb.getRed(), rgb.getGreen(), rgb.getBlue(), 255)
                .setUv(u, v)
                .setLight(LightTexture.FULL_BRIGHT);
    }
}
