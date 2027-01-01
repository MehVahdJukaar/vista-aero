package net.mehvahdjukaar.vista_aero;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.simibubi.create.content.kinetics.base.SingleAxisRotatingVisual;
import com.simibubi.create.foundation.item.ItemDescription;
import com.simibubi.create.foundation.item.KineticStats;
import com.simibubi.create.foundation.item.TooltipModifier;
import com.simibubi.create.foundation.item.render.SimpleCustomRenderer;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import dev.engine_room.flywheel.lib.visualization.SimpleBlockEntityVisualizer;
import net.createmod.catnip.lang.FontHelper;
import net.createmod.ponder.foundation.PonderIndex;
import net.mehvahdjukaar.moonlight.api.client.CoreShaderContainer;
import net.mehvahdjukaar.moonlight.api.platform.ClientHelper;
import net.mehvahdjukaar.vista.VistaMod;
import net.mehvahdjukaar.vista.VistaModClient;
import net.mehvahdjukaar.vista.api.ITvCassette;
import net.mehvahdjukaar.vista.api.VistaClientApi;
import net.mehvahdjukaar.vista.integration.CompatHandler;
import net.mehvahdjukaar.vista_aero.client.AntennaWaveParticle;
import net.mehvahdjukaar.vista_aero.client.ClientCableItemHandler;
import net.mehvahdjukaar.vista_aero.client.TabletClientHandler;
import net.mehvahdjukaar.vista_aero.client.lens.GogglesLens;
import net.mehvahdjukaar.vista_aero.client.lens.NightVisionLens;
import net.mehvahdjukaar.vista_aero.client.lens.RangefinderLens;
import net.mehvahdjukaar.vista_aero.client.lens.ThermalLens;
import net.mehvahdjukaar.vista_aero.client.ponder.VistaAeroPonderPlugin;
import net.mehvahdjukaar.vista_aero.client.projector.ProjectorScrollValueRenderer;
import net.mehvahdjukaar.vista_aero.client.projector.ProjectorValueSettingsClient;
import net.mehvahdjukaar.vista_aero.client.renderer.*;
import net.mehvahdjukaar.vista_aero.client.rift.RiftRenderer;
import net.mehvahdjukaar.vista_aero.client.video_source.DisplayTextVideoSource;
import net.mehvahdjukaar.vista_aero.common.cassette.CassettePlayerBlockEntity;
import net.mehvahdjukaar.vista_aero.common.tv.DisplayTextContent;
import net.mehvahdjukaar.vista_aero.integration.supplementaries.SuppCompatClient;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.common.NeoForge;

@EventBusSubscriber(Dist.CLIENT)
public class VistaAeroClient {

    public static final PartialModel ANTENNA_BULB = PartialModel.of(VistaAero.res("block/broadcast_antenna_bulb"));
    public static final PartialModel RADAR_DISH = PartialModel.of(VistaAero.res("block/radar_dish"));
    public static final PartialModel SPEAKER_DIAPHRAGM = PartialModel.of(VistaAero.res("block/speaker_diaphragm"));

    public static final CoreShaderContainer RIFT_SHADER = new CoreShaderContainer(GameRenderer::getPositionTexColorShader);

    public static void init() {
        NeoForge.EVENT_BUS.addListener(VistaAeroClient::onClientTickPost);
        NeoForge.EVENT_BUS.addListener(VistaAeroClient::onClientTickPre);
        NeoForge.EVENT_BUS.addListener(VistaAeroClient::onClickInput);

        VistaClientApi.registerLens(new ThermalLens());
        VistaClientApi.registerLens(new NightVisionLens());
        VistaClientApi.registerLens(new RangefinderLens(0xffffffff));
        VistaClientApi.registerLens(new GogglesLens(0xffffb855));
        VistaClientApi.registerVideoSource(DisplayTextContent.class, DisplayTextVideoSource::new);

        ClientHelper.addBlockEntityRenderersRegistration(VistaAeroClient::registerBlockEntityRenderers);
        ClientHelper.addShaderRegistration(VistaAeroClient::registerShaders);
        ClientHelper.addParticleRegistration(VistaAeroClient::registerParticles);
        ClientHelper.addModelLayerRegistration(VistaAeroClient::registerModelLayers);
        ClientHelper.addItemRenderersRegistration(VistaAeroClient::registerItemRenderers);
        ClientHelper.addBlockColorsRegistration(VistaAeroClient::registerBlockColors);
        ClientHelper.addClientSetup(VistaAeroClient::onClientSetup);
        ClientHelper.registerOptionalTexturePack(VistaAero.res("steampunk_tv"), true);
    }

    private static void onClientSetup() {
        PonderIndex.addPlugin(new VistaAeroPonderPlugin());
        ClientHelper.registerRenderType(VistaAero.BROADCAST_ANTENNA.get(), RenderType.cutout());
        ClientHelper.registerRenderType(VistaAero.CASSETTE_PLAYER.get(), RenderType.cutout());
        ClientHelper.registerRenderType(VistaAero.VIDEO_SWITCH.get(), RenderType.cutout());

        Item tablet = VistaAero.HANDHELD_MONITOR.get();
        TooltipModifier.REGISTRY.register(tablet, new ItemDescription.Modifier(tablet, FontHelper.Palette.STANDARD_CREATE));

        Item radar = VistaAero.RADAR.get().asItem();
        TooltipModifier.REGISTRY.register(radar, KineticStats.create(radar));

        SimpleBlockEntityVisualizer.builder(VistaAero.RADAR_TILE.get())
                .factory(SingleAxisRotatingVisual.of(RADAR_DISH))
                .apply();
    }

    private static void onClientTickPost(ClientTickEvent.Post event) {
        ClientCableItemHandler.tick();
        ProjectorScrollValueRenderer.tick();
        ProjectorValueSettingsClient.tick();
    }

    private static void onClientTickPre(ClientTickEvent.Pre event) {
        TabletClientHandler.tick();
    }

    private static void onClickInput(InputEvent.InteractionKeyMappingTriggered event) {
        if (event.isAttack() && TabletClientHandler.onPlayerAttack()) {
            event.setCanceled(true);
            event.setSwingHand(false);
        }
    }

    private static void registerBlockEntityRenderers(ClientHelper.BlockEntityRendererEvent event) {
        event.register(VistaAero.VIDEO_CABLE_CONNECTOR_TILE.get(), VideoCableRenderer::new);
        event.register(VistaAero.VIDEO_SWITCH_TILE.get(), VideoCableRenderer::new);
        event.register(VistaAero.BROADCAST_ANTENNA_TILE.get(), BroadcastAntennaRenderer::new);
        event.register(VistaAero.RADAR_TILE.get(), RadarRenderer::new);
        event.register(VistaAero.RIFT_TILE.get(), RiftRenderer::new);
        if (CompatHandler.SUPPLEMENTARIES) SuppCompatClient.registerBlockEntityRenderers(event);
    }

    private static void registerShaders(ClientHelper.ShaderEvent event) {
        event.register(VistaAero.res("rift"), DefaultVertexFormat.POSITION_TEX_COLOR, RIFT_SHADER);
    }

    private static void registerParticles(ClientHelper.ParticleEvent event) {
        event.register(VistaAero.ANTENNA_WAVE.get(), AntennaWaveParticle.Factory::new);
    }

    private static void registerModelLayers(ClientHelper.ModelLayerEvent event) {
        event.register(VistaModClient.VIEWFINDER_MODEL, VideoCameraModel::createMesh);
    }

    private static void registerItemRenderers(ClientHelper.ItemRendererEvent event) {
        event.register(VistaMod.VIEWFINDER.get(), new VideoCameraItemRenderer());
    }

    @SubscribeEvent
    public static void onRegisterClientExtensions(RegisterClientExtensionsEvent event) {
        Item tablet = VistaAero.HANDHELD_MONITOR.get();
        event.registerItem(SimpleCustomRenderer.create(tablet, new TabletItemRenderer()), tablet);
    }

    private static void registerBlockColors(ClientHelper.BlockColorEvent event) {
        event.register((state, level, pos, i) -> {
            if (level != null && pos != null && level.getBlockEntity(pos) instanceof CassettePlayerBlockEntity tile) {
                ItemStack stack = tile.getDisplayedItem();
                if (stack.getItem() instanceof ITvCassette tc) return tc.getLabelColor(stack);
            }
            return -1;
        }, VistaAero.CASSETTE_PLAYER.get());
    }

}
