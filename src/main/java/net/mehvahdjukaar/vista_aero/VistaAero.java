package net.mehvahdjukaar.vista_aero;

import net.mehvahdjukaar.moonlight.api.platform.ClientHelper;
import net.mehvahdjukaar.moonlight.api.platform.PlatHelper;
import net.mehvahdjukaar.moonlight.api.platform.RegHelper;
import net.mehvahdjukaar.vista_aero.client.VideoCableRenderer;
import net.mehvahdjukaar.vista_aero.common.VideoCableConnectorBlock;
import net.mehvahdjukaar.vista_aero.common.VideoCableConnectorBlockEntity;
import net.mehvahdjukaar.vista_aero.common.VideoCableItem;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.fml.common.Mod;

import java.util.function.Supplier;

@Mod(VistaAero.MOD_ID)
public class VistaAero {
    public static final String MOD_ID = "vista_aero";

    public static ResourceLocation res(String name) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, name);
    }

    public static final Supplier<Block> VIDEO_CABLE_CONNECTOR = RegHelper.registerBlockWithItem(res("video_cable_connector"),
            () -> new VideoCableConnectorBlock(Block.Properties.of()
                    .sound(SoundType.COPPER)
                    .mapColor(MapColor.COLOR_BLACK)
                    .pushReaction(PushReaction.DESTROY)
                    .noOcclusion()
                    .strength(0.5f)));

    public static final Supplier<BlockEntityType<VideoCableConnectorBlockEntity>> VIDEO_CABLE_CONNECTOR_TILE =
            RegHelper.registerBlockEntityType(res("video_cable_connector"),
                    VideoCableConnectorBlockEntity::new, VIDEO_CABLE_CONNECTOR);

    public static final Supplier<Item> VIDEO_CABLE = RegHelper.registerItem(res("video_cable"),
            () -> new VideoCableItem(new Item.Properties()));

    public VistaAero() {
        //TODO: dedicated vista tab
        RegHelper.addItemsToTabsRegistration(event ->
                event.add(CreativeModeTabs.REDSTONE_BLOCKS, VIDEO_CABLE_CONNECTOR.get(), VIDEO_CABLE.get()));

        if (PlatHelper.getPhysicalSide().isClient()) {
            ClientHelper.addBlockEntityRenderersRegistration(e ->
                    e.register(VIDEO_CABLE_CONNECTOR_TILE.get(), VideoCableRenderer::new));
        }
    }
}
