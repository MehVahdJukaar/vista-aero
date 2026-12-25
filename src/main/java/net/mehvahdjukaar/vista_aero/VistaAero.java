package net.mehvahdjukaar.vista_aero;

import com.mojang.serialization.MapCodec;
import com.simibubi.create.api.behaviour.display.DisplayTarget;
import com.simibubi.create.api.registry.CreateRegistries;
import net.mehvahdjukaar.moonlight.api.platform.ClientHelper;
import net.mehvahdjukaar.moonlight.api.platform.PlatHelper;
import net.mehvahdjukaar.moonlight.api.platform.RegHelper;
import net.mehvahdjukaar.moonlight.api.platform.network.NetworkHelper;
import net.mehvahdjukaar.vista.VistaMod;
import net.mehvahdjukaar.vista.VistaModClient;
import net.mehvahdjukaar.vista.api.ITvCassette;
import net.mehvahdjukaar.vista.api.VideoContent;
import net.mehvahdjukaar.vista.api.VistaClientApi;
import net.mehvahdjukaar.vista_aero.client.*;
import net.mehvahdjukaar.vista_aero.common.*;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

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

    public static final Supplier<Block> BROADCAST_ANTENNA = RegHelper.registerBlockWithItem(res("broadcast_antenna"),
            () -> new BroadcastAntennaBlock(Block.Properties.of()
                    .sound(SoundType.COPPER)
                    .mapColor(MapColor.METAL)
                    .noOcclusion()
                    .strength(1.5f)));

    public static final Supplier<BlockEntityType<BroadcastAntennaBlockEntity>> BROADCAST_ANTENNA_TILE =
            RegHelper.registerBlockEntityType(res("broadcast_antenna"),
                    BroadcastAntennaBlockEntity::new, BROADCAST_ANTENNA);

    public static final Supplier<SimpleParticleType> ANTENNA_WAVE = RegHelper.registerParticle(res("antenna_wave"));

    public static final Supplier<Item> OPTIC_MECHANISM = RegHelper.registerItem(res("optic_mechanism"),
            () -> new Item(new Item.Properties()));
    public static final Supplier<Item> INCOMPLETE_OPTIC_MECHANISM = RegHelper.registerItem(res("incomplete_optic_mechanism"),
            () -> new Item(new Item.Properties().stacksTo(1)));

    public static final Supplier<Block> CASSETTE_PLAYER = RegHelper.registerBlockWithItem(res("cassette_player"),
            () -> new CassettePlayerBlock(Block.Properties.of()
                    .sound(SoundType.WOOD)
                    .mapColor(MapColor.COLOR_BROWN)
                    .noOcclusion()
                    .strength(1.5F)));

    public static final Supplier<BlockEntityType<CassettePlayerBlockEntity>> CASSETTE_PLAYER_TILE =
            RegHelper.registerBlockEntityType(res("cassette_player"),
                    CassettePlayerBlockEntity::new, CASSETTE_PLAYER);

    public static final Supplier<Block> VIDEO_SWITCH = RegHelper.registerBlockWithItem(res("video_switch"),
            () -> new VideoSwitchBlock(Block.Properties.of()
                    .sound(SoundType.STONE)
                    .pushReaction(PushReaction.DESTROY)
                    .instabreak()));

    public static final Supplier<BlockEntityType<VideoSwitchBlockEntity>> VIDEO_SWITCH_TILE =
            RegHelper.registerBlockEntityType(res("video_switch"),
                    VideoSwitchBlockEntity::new, VIDEO_SWITCH);

    public static final Supplier<MapCodec<? extends VideoContent>> DISPLAY_TEXT_CONTENT =
            RegHelper.register(res("display_text"),
                    () -> DisplayTextContent.CODEC, VideoContent.REGISTRY_KEY);

    public static final Supplier<DisplayTarget> TV_DISPLAY_TARGET =
            RegHelper.register(res("tv_display_target"), () -> {
                var dt = new TvDisplayTarget();
                DisplayTarget.BY_BLOCK.register(VistaMod.TV.get(), dt);
                DisplayTarget.BY_BLOCK.register(VistaMod.PROJECTOR.get(), dt);
                return dt;
            }, CreateRegistries.DISPLAY_TARGET);

    private static final ResourceKey<CreativeModeTab> VISTA_TAB = ResourceKey.create(Registries.CREATIVE_MODE_TAB,
            ResourceLocation.fromNamespaceAndPath("vista", "vista"));

    public VistaAero() {
        RegHelper.addItemsToTabsRegistration(VistaAero::addItemsToTabs);

        NeoForge.EVENT_BUS.addListener(AntennaLinkHandler::onBlockActivated);
        NetworkHelper.addNetworkRegistration(e -> e.registerServerBound(ServerBoundLinkCablePacket.CODEC), 1);

        if (PlatHelper.getPhysicalSide().isClient()) {
            NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> BroadcastAntennaRenderer.tick());
            NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> ClientCableItemHandler.tick());
            VistaClientApi.registerLens(new ThermalLens());
            VistaClientApi.registerLens(new NightVisionLens());
            VistaClientApi.registerVideoSource(DisplayTextContent.class, DisplayTextVideoSource::new);


            ClientHelper.addBlockEntityRenderersRegistration(e ->
                    e.register(VIDEO_CABLE_CONNECTOR_TILE.get(), VideoCableRenderer::new));
            ClientHelper.addBlockEntityRenderersRegistration(e ->
                    e.register(VIDEO_SWITCH_TILE.get(), VideoCableRenderer::new));
            ClientHelper.addBlockEntityRenderersRegistration(e ->
                    e.register(BROADCAST_ANTENNA_TILE.get(), BroadcastAntennaRenderer::new));
            ClientHelper.addParticleRegistration(e ->
                    e.register(ANTENNA_WAVE.get(), AntennaWaveParticle.Factory::new));
            ClientHelper.addModelLayerRegistration(e ->
                    e.register(VistaModClient.VIEWFINDER_MODEL, VideoCameraModel::createMesh));
            ClientHelper.addClientSetup(() -> {
                ClientHelper.registerRenderType(BROADCAST_ANTENNA.get(), RenderType.cutout());
                ClientHelper.registerRenderType(CASSETTE_PLAYER.get(), RenderType.cutout());
                ClientHelper.registerRenderType(VIDEO_SWITCH.get(), RenderType.cutout());
            });
            ClientHelper.addBlockColorsRegistration(VistaAero::registerBlockColors);
        }
    }

    private static void addItemsToTabs(RegHelper.ItemToTabEvent event) {
        event.addAfter(VISTA_TAB, i -> i.is(VistaMod.TV.get().asItem()), CASSETTE_PLAYER.get());
        //crystalline can be disabled
        event.addBefore(VISTA_TAB, i -> i.is(VistaMod.CRYSTALLINE.get()) || i.is(VistaMod.SOJOURN_MUSIC_DISC.get()),
                BROADCAST_ANTENNA.get(), VIDEO_CABLE_CONNECTOR.get(), VIDEO_CABLE.get(),
                VIDEO_SWITCH.get(), OPTIC_MECHANISM.get());
    }

    private static void registerBlockColors(ClientHelper.BlockColorEvent event) {
        event.register((state, level, pos, i) -> {
            if (level != null && pos != null && level.getBlockEntity(pos) instanceof CassettePlayerBlockEntity tile) {
                ItemStack stack = tile.getDisplayedItem();
                if (stack.getItem() instanceof ITvCassette tc) return tc.getLabelColor(stack);
            }
            return -1;
        }, CASSETTE_PLAYER.get());
    }
}
