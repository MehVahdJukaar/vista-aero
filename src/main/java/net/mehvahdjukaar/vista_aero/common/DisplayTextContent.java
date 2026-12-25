package net.mehvahdjukaar.vista_aero.common;

import com.mojang.serialization.MapCodec;
import net.mehvahdjukaar.vista.api.VideoContent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;

import java.util.Collections;
import java.util.List;

//center top, bottom
public record DisplayTextContent(List<Component> lines) implements VideoContent {

    public static final int LINES = 3;
    public static final DisplayTextContent EMPTY = new DisplayTextContent(Collections.nCopies(LINES, Component.empty()));

    public static final MapCodec<DisplayTextContent> CODEC = ComponentSerialization.CODEC.listOf(LINES, LINES).fieldOf("lines")
            .xmap(DisplayTextContent::new, DisplayTextContent::lines);

    @Override
    public MapCodec<? extends VideoContent> codec() {
        return CODEC;
    }
}
