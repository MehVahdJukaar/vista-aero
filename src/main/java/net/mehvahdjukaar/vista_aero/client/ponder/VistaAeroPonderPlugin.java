package net.mehvahdjukaar.vista_aero.client.ponder;

import com.simibubi.create.infrastructure.ponder.AllCreatePonderTags;
import net.createmod.catnip.registry.RegisteredObjectsHelper;
import net.createmod.ponder.api.registration.PonderPlugin;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.createmod.ponder.api.registration.PonderTagRegistrationHelper;
import net.createmod.ponder.api.registration.SharedTextRegistrationHelper;
import net.mehvahdjukaar.vista.VistaMod;
import net.mehvahdjukaar.vista_aero.VistaAero;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ItemLike;

public class VistaAeroPonderPlugin implements PonderPlugin {

    public static final ResourceLocation VIDEO_TAG = VistaAero.res("video");

    @Override
    public String getModId() {
        return VistaAero.MOD_ID;
    }

    @Override
    public void registerScenes(PonderSceneRegistrationHelper<ResourceLocation> helper) {
        PonderSceneRegistrationHelper<ItemLike> itemHelper = helper.withKeyFunction(RegisteredObjectsHelper::getKeyOrThrow);

        itemHelper.forComponents(VistaMod.TV.get(), VistaAero.CASSETTE_PLAYER.get())
                .addStoryBoard("television_intro", VistaAeroScenes::televisionIntro);
        itemHelper.forComponents(VistaAero.BROADCAST_ANTENNA.get())
                .addStoryBoard("broadcast_antenna", VistaAeroScenes::broadcastAntenna)
                .addStoryBoard("antenna_range", VistaAeroScenes::antennaRange);
        itemHelper.forComponents(VistaMod.VIEWFINDER.get())
                .addStoryBoard("video_camera", VistaAeroScenes::videoCamera);
    }

    @Override
    public void registerTags(PonderTagRegistrationHelper<ResourceLocation> helper) {
        helper.registerTag(VIDEO_TAG)
                .addToIndex()
                .item(VistaMod.TV.get(), true, false)
                .title("Video Equipment")
                .description("Components which record, transmit or display video")
                .register();

        PonderTagRegistrationHelper<ItemLike> itemHelper = helper.withKeyFunction(RegisteredObjectsHelper::getKeyOrThrow);
        itemHelper.addToTag(VIDEO_TAG)
                .add(VistaMod.TV.get())
                .add(VistaMod.PROJECTOR.get())
                .add(VistaMod.VIEWFINDER.get())
                .add(VistaAero.CASSETTE_PLAYER.get())
                .add(VistaAero.VIDEO_SWITCH.get())
                .add(VistaAero.BROADCAST_ANTENNA.get())
                .add(VistaAero.VIDEO_CABLE_CONNECTOR.get())
                .add(VistaAero.VIDEO_CABLE.get())
                .add(VistaAero.HANDHELD_MONITOR.get());

        itemHelper.addToTag(AllCreatePonderTags.DISPLAY_TARGETS)
                .add(VistaMod.TV.get())
                .add(VistaMod.PROJECTOR.get());
    }

    @Override
    public void registerSharedText(SharedTextRegistrationHelper helper) {
        helper.registerSharedText("blocks", "%s blocks");
    }

}
