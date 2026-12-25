package net.mehvahdjukaar.vista_aero.common;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.mehvahdjukaar.vista.api.VideoContent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;

import java.util.List;

//center top, bottom
public record DisplayTextContent(List<Component> lines, int align) implements VideoContent {

    public static final MapCodec<DisplayTextContent> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            ComponentSerialization.CODEC.listOf().fieldOf("lines").forGetter(DisplayTextContent::lines),
            Codec.INT.fieldOf("align").forGetter(DisplayTextContent::align)
    ).apply(i, DisplayTextContent::new));

    @Override
    public MapCodec<? extends VideoContent> codec() {
        return CODEC;
    }
}
