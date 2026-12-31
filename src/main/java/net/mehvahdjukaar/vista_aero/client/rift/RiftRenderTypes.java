package net.mehvahdjukaar.vista_aero.client.rift;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.Util;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

import java.util.function.Function;

public class RiftRenderTypes extends RenderType {

    private static final ShaderStateShard RIFT_SHADER_STATE = new ShaderStateShard(GameRenderer::getPositionTexColorShader);

    private RiftRenderTypes(String name, VertexFormat format, VertexFormat.Mode mode, int bufferSize, boolean affectsCrumbling,
                            boolean sortOnUpload, Runnable setupState, Runnable clearState) {
        super(name, format, mode, bufferSize, affectsCrumbling, sortOnUpload, setupState, clearState);
    }

    public static final Function<ResourceLocation, RenderType> RIFT_VIEW = Util.memoize(texture ->
            create("vista_aero_rift_view", DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS,
                    1536, false, false,
                    CompositeState.builder()
                            .setShaderState(RIFT_SHADER_STATE)
                            .setTextureState(new TextureStateShard(texture, true, false))
                            .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                            .createCompositeState(false)));
}
