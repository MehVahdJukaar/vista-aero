package net.mehvahdjukaar.vista_aero.common;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.IdentityHashMap;
import java.util.Map;

//stolen from create RedstoneLinkNetworkHandler
public class Frequency {
    public static final Frequency EMPTY = new Frequency(ItemStack.EMPTY);
    private static final Map<Item, Frequency> simpleFrequencies = new IdentityHashMap<>();
    private ItemStack stack;
    private Item item;
    private int color;

    public static Frequency of(ItemStack stack) {
        if (stack.isEmpty())
            return EMPTY;
        if (stack.getComponents().isEmpty())
            return simpleFrequencies.computeIfAbsent(stack.getItem(), $ -> new Frequency(stack));
        return new Frequency(stack);
    }

    private Frequency(ItemStack stack) {
        this.stack = stack;
        item = stack.getItem();
        color = stack.has(DataComponents.DYED_COLOR) ? stack.get(DataComponents.DYED_COLOR).rgb() : -1;
    }

    public ItemStack getStack() {
        return stack;
    }

    @Override
    public int hashCode() {
        return (item.hashCode() * 31) ^ color;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj)
            return true;
        return obj instanceof Frequency ? ((Frequency) obj).item == item && ((Frequency) obj).color == color
                : false;
    }

}
