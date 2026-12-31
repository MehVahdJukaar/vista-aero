package net.mehvahdjukaar.vista_aero;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.simibubi.create.api.behaviour.display.DisplayTarget;
import com.simibubi.create.api.registry.CreateRegistries;
import com.simibubi.create.api.stress.BlockStressValues;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmInteractionPointType;
import net.mehvahdjukaar.moonlight.api.misc.RegSupplier;
import net.mehvahdjukaar.moonlight.api.platform.PlatHelper;
import net.mehvahdjukaar.moonlight.api.platform.RegHelper;
import net.mehvahdjukaar.vista.VistaMod;
import net.mehvahdjukaar.vista.api.VideoContent;
import net.mehvahdjukaar.vista.api.VistaApi;
import net.mehvahdjukaar.vista_aero.common.antenna.BroadcastAntennaBlock;
import net.mehvahdjukaar.vista_aero.common.antenna.BroadcastAntennaBlockEntity;
import net.mehvahdjukaar.vista_aero.common.cable.*;
import net.mehvahdjukaar.vista_aero.common.cassette.CassettePlayerBlock;
import net.mehvahdjukaar.vista_aero.common.cassette.CassettePlayerBlockEntity;
import net.mehvahdjukaar.vista_aero.common.cassette.VistaAeroPointType;
import net.mehvahdjukaar.vista_aero.common.projector.ProjectorValueSettingsInputHandler;
import net.mehvahdjukaar.vista_aero.common.radar.RadarBlock;
import net.mehvahdjukaar.vista_aero.common.radar.RadarBlockEntity;
import net.mehvahdjukaar.vista_aero.common.rift.RiftBlock;
import net.mehvahdjukaar.vista_aero.common.rift.RiftBlockEntity;
import net.mehvahdjukaar.vista_aero.common.tablet.TabletItem;
import net.mehvahdjukaar.vista_aero.common.tablet.TabletSignals;
import net.mehvahdjukaar.vista_aero.common.tv.DisplayTextContent;
import net.mehvahdjukaar.vista_aero.common.tv.TvDisplayTarget;
import net.mehvahdjukaar.vista_aero.configs.VistaAeroConfigs;
import net.mehvahdjukaar.vista_aero.network.ModNetwork;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;

import java.util.UUID;
import java.util.function.Supplier;

@Mod(VistaAero.MOD_ID)
public class VistaAero {
    public static final String MOD_ID = "vista_aero";

    public static ResourceLocation res(String name) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, name);
    }

    public static final RegSupplier<Block> VIDEO_CABLE_CONNECTOR = RegHelper.registerBlockWithItem(res("video_cable_connector"),
            () -> new VideoCableConnectorBlock(Block.Properties.of()
                    .sound(SoundType.COPPER)
                    .mapColor(MapColor.COLOR_BLACK)
                    .pushReaction(PushReaction.DESTROY)
                    .noOcclusion()
                    .strength(0.5f)));

    public static final Supplier<BlockEntityType<VideoCableConnectorBlockEntity>> VIDEO_CABLE_CONNECTOR_TILE =
            RegHelper.registerBlockEntityType(res("video_cable_connector"),
                    VideoCableConnectorBlockEntity::new, VIDEO_CABLE_CONNECTOR);

    public static final RegSupplier<Item> VIDEO_CABLE = RegHelper.registerItem(res("video_cable"),
            () -> new VideoCableItem(new Item.Properties()));

    public static final RegSupplier<SoundEvent> CABLE_CONNECT_SOUND = RegHelper.registerSound(res("item.video_cable.connect"));
    public static final RegSupplier<SoundEvent> CABLE_BREAK_SOUND = RegHelper.registerSound(res("item.video_cable.break"));
    public static final RegSupplier<SoundEvent> ANTENNA_AMBIENT_SOUND = RegHelper.registerSound(res("block.broadcast_antenna.ambient"));

    public static final RegSupplier<Block> BROADCAST_ANTENNA = RegHelper.registerBlockWithItem(res("broadcast_antenna"),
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
    public static final Supplier<Item> RESONATOR = RegHelper.registerItem(res("resonator"),
            () -> new Item(new Item.Properties()));

    public static final Supplier<Item> HANDHELD_MONITOR = RegHelper.registerItem(res("handheld_monitor"),
            () -> new TabletItem(new Item.Properties().stacksTo(1)));

    public static final Supplier<DataComponentType<Integer>> FREQUENCY = RegHelper.registerDataComponent(
            res("frequency"), () ->
                    DataComponentType.<Integer>builder()
                            .persistent(Codec.INT)
                            .networkSynchronized(ByteBufCodecs.VAR_INT)
                            .build());

    public static final Supplier<DataComponentType<Integer>> CHANNEL = RegHelper.registerDataComponent(
            res("channel"), () ->
                    DataComponentType.<Integer>builder()
                            .persistent(Codec.INT)
                            .networkSynchronized(ByteBufCodecs.VAR_INT)
                            .build());

    public static final Supplier<DataComponentType<UUID>> TUNED_CHANNEL = RegHelper.registerDataComponent(
            res("tuned_channel"), () ->
                    DataComponentType.<UUID>builder()
                            .persistent(UUIDUtil.CODEC)
                            .networkSynchronized(UUIDUtil.STREAM_CODEC)
                            .build());

    //not saved
    public static final Supplier<DataComponentType<TabletSignals>> TABLET_SIGNALS = RegHelper.registerDataComponent(
            res("tablet_signals"), () ->
                    DataComponentType.<TabletSignals>builder()
                            .networkSynchronized(TabletSignals.STREAM_CODEC)
                            .build());

    public static final RegSupplier<Block> CASSETTE_PLAYER = RegHelper.registerBlockWithItem(res("cassette_player"),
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

    public static final Supplier<Block> RADAR = RegHelper.registerBlockWithItem(res("radar"),
            () -> new RadarBlock(Block.Properties.of()
                    .sound(SoundType.WOOD)
                    .mapColor(MapColor.TERRACOTTA_YELLOW)
                    .noOcclusion()
                    .strength(1.5F)));

    public static final Supplier<BlockEntityType<RadarBlockEntity>> RADAR_TILE =
            RegHelper.registerBlockEntityType(res("radar"),
                    RadarBlockEntity::new, RADAR);

    public static final Supplier<Block> RIFT = RegHelper.registerBlock(res("rift"),
            () -> new RiftBlock(Block.Properties.of()
                    .sound(SoundType.SLIME_BLOCK)
                    .mapColor(MapColor.NONE)
                    .noCollission()
                    .noLootTable()
                    .strength(0.5f)));

    public static final Supplier<BlockEntityType<RiftBlockEntity>> RIFT_TILE =
            RegHelper.registerBlockEntityType(res("rift"),
                    RiftBlockEntity::new, RIFT);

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

    public static final Supplier<ArmInteractionPointType> ARM_POINT_TYPE =
            RegHelper.register(res("video_equipment"), VistaAeroPointType::new, CreateRegistries.ARM_INTERACTION_POINT_TYPE);

    private static final ResourceKey<CreativeModeTab> VISTA_TAB = ResourceKey.create(Registries.CREATIVE_MODE_TAB,
            ResourceLocation.fromNamespaceAndPath("vista", "vista"));

    public VistaAero() {
        VistaAeroConfigs.init();
        ModNetwork.init();

        PlatHelper.addCommonSetup(VistaAero::setup);
        RegHelper.addItemsToTabsRegistration(VistaAero::addItemsToTabs);

        VistaApi.registerFeedViewers(TabletItem::getFeedViewers);

        NeoForge.EVENT_BUS.addListener(ProjectorValueSettingsInputHandler::onBlockActivated);

        if (PlatHelper.getPhysicalSide().isClient()) {
            VistaAeroClient.init();
        }
    }

    private static void setup() {
        BlockStressValues.IMPACTS.register(RADAR.get(), () -> 4);
    }

    private static void addItemsToTabs(RegHelper.ItemToTabEvent event) {
        event.addAfter(VISTA_TAB, i -> i.is(VistaMod.TV.get().asItem()), CASSETTE_PLAYER.get());
        event.addBefore(VISTA_TAB, i -> i.is(VistaMod.CRYSTALLINE.get()) || i.is(VistaMod.SOJOURN_MUSIC_DISC.get()),
                BROADCAST_ANTENNA.get(), VIDEO_CABLE_CONNECTOR.get(), VIDEO_CABLE.get(),
                VIDEO_SWITCH.get(), RADAR.get(), HANDHELD_MONITOR.get(), OPTIC_MECHANISM.get(), RESONATOR.get());
    }
}
