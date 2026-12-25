package net.mehvahdjukaar.vista_aero.common;

import com.mojang.serialization.MapCodec;
import net.mehvahdjukaar.vista.api.VideoContent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;

public record DisplayTextContent(Component text) implements VideoContent {

    public static final MapCodec<DisplayTextContent> CODEC = ComponentSerialization.CODEC.fieldOf("text")
            .xmap(DisplayTextContent::new, DisplayTextContent::text);

    @Override
    public MapCodec<? extends VideoContent> codec() {
        return CODEC;
    }
}
