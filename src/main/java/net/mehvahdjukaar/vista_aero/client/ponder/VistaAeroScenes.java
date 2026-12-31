package net.mehvahdjukaar.vista_aero.client.ponder;

import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.element.ParrotPose;
import net.createmod.ponder.api.level.PonderLevel;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.mehvahdjukaar.moonlight.api.util.Utils;
import net.mehvahdjukaar.vista.api.VideoContent;
import net.mehvahdjukaar.vista.common.cable.CableChannel;
import net.mehvahdjukaar.vista.common.cable.CableSignal;
import net.mehvahdjukaar.vista.common.cassette.CassetteTape;
import net.mehvahdjukaar.vista.common.tv.PowerState;
import net.mehvahdjukaar.vista.common.tv.TVBlock;
import net.mehvahdjukaar.vista.common.tv.TVBlockEntity;
import net.mehvahdjukaar.vista.common.view_finder.ViewFinderBlockEntity;
import net.mehvahdjukaar.vista.configs.CommonConfigs;
import net.mehvahdjukaar.vista.integration.CompatHandler;
import net.mehvahdjukaar.vista_aero.VistaAero;
import net.mehvahdjukaar.vista_aero.configs.VistaAeroConfigs;
import net.mehvahdjukaar.vista_aero.integration.CompatObjects;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.UUIDUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.animal.Parrot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

public class VistaAeroScenes {

    public static void televisionIntro(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = startScene(builder, "television_intro", "Watching videos on Televisions", 5);
        BlockPos tv = util.grid().at(2, 1, 2);
        BlockPos cassettePlayer = util.grid().at(1, 1, 2);

        //standard start pattern
        scene.idle(10);
        showBlock(scene, util, tv, Direction.DOWN);

        scene.idle(10);
        showGenerator(scene, util, tv);
        if (CommonConfigs.doesTvNeedExternalPower()) {
            scene.idle(15);
            showRequiredPower(scene, util, tv);
        }
        showBlock(scene, util, tv.above(), Direction.DOWN);
        showBlock(scene, util, cassettePlayer, Direction.EAST);
        scene.idle(10);

        showText(scene, 70, "Televisions show the output of any video source next to them",
                util.vector().blockSurface(cassettePlayer, Direction.NORTH));
        scene.idle(20);
        turnOnTv(scene, util, tv);
        scene.idle(70);

        showBlock(scene, util, tv.east(), Direction.WEST);
        scene.idle(15);
        scene.overlay().showControls(util.vector().topOf(tv), Pointing.DOWN, 50).rightClick();
        scene.idle(7);
        //same id as in schematic
        updateTv(scene, tv, t -> t.setTunedChannelId(UUIDUtil.uuidFromIntArray(new int[]{1, 2, 3, 5})));
        showText(scene, 70, "Right-click a Television to switch between multiple sources",
                util.vector().blockSurface(tv, Direction.NORTH));
        scene.idle(80);

        scene.overlay().showControls(util.vector().topOf(tv), Pointing.DOWN, 50).rightClick().whileSneaking();
        scene.idle(7);

        scene.world().modifyBlockEntityNBT(util.select().position(tv), TVBlockEntity.class, tag -> tag.putBoolean("Paused", true));
        showText(scene, 70, "Sneak and Right-click to pause what is playing",
                util.vector().blockSurface(tv, Direction.NORTH));
        scene.idle(80);
        scene.markAsFinished();
    }

    public static void videoCamera(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = startScene(builder, "video_camera", "Filming with Video Cameras", 5);
        BlockPos tv = util.grid().at(3, 1, 2);
        BlockPos camera = util.grid().at(2, 1, 2);
        Vec3 cameraFront = util.vector().blockSurface(camera, Direction.NORTH);
        Vec3 cameraTop = util.vector().topOf(camera);
        scene.idle(10);
        showBlock(scene, util, camera, Direction.DOWN);
        scene.idle(15);
        showText(scene, 60, "Video Cameras film what is in front of them", cameraFront);
        scene.idle(70);


        setFeed(scene, tv, "no_lens");
        scene.special().movePointOfInterest(util.vector().centerOf(camera));
        scene.special().createBirb(util.vector().of(0.5, 1, 2.5), AzureParrotPose::new);
        scene.idle(10);
        scene.overlay().showControls(cameraTop, Pointing.DOWN, 50).rightClick();
        scene.idle(7);
        aimCamera(scene, camera, -90, 5);
        showText(scene, 70, "Right-click to look through one and aim it", cameraFront);
        scene.idle(80);


        scene.world().showSection(util.select().fromTo(tv, tv.above()), Direction.DOWN);
        scene.idle(10);
        showGenerator(scene, util, tv);
        scene.idle(20);
        turnOnTv(scene, util, tv);
        scene.idle(10);
        showText(scene, 70, "Televisions next to it show its live feed", util.vector().blockSurface(tv, Direction.NORTH));

        scene.idle(80);

        showText(scene, 60, "Right-click with a lens to place it on the camera", cameraFront);
        scene.idle(20);
        List<Item> lenses = new ArrayList<>(List.of(Items.RED_STAINED_GLASS_PANE, Items.MAGMA_CREAM,
                Items.TINTED_GLASS, Items.SPYGLASS, CompatObjects.GOGGLES.get()));
        if (CompatHandler.SUPPLEMENTARIES) lenses.add(1, CompatObjects.ENDERMAN_HEAD.get());
        for (Item l : lenses) {
            ItemStack lens = l.getDefaultInstance();
            scene.overlay().showControls(cameraTop, Pointing.DOWN, 35).rightClick().withItem(lens);
            scene.idle(7);
            scene.world().modifyBlockEntity(camera, ViewFinderBlockEntity.class, be -> be.setDisplayedItem(lens));
            setFeed(scene, tv, Utils.getID(l).getPath());
            scene.idle(43);
        }
        scene.markAsFinished();
    }

    public static void broadcastAntenna(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = startScene(builder, "broadcast_antenna", "Broadcasting video with Antennas", 7);
        BlockPos cassettePlayer = util.grid().at(1, 1, 2);
        BlockPos sender = util.grid().at(2, 1, 2);
        BlockPos receiver = util.grid().at(4, 1, 4);
        BlockPos tv = util.grid().at(5, 1, 4);
        Vec3 senderTop = util.vector().topOf(sender);
        Vec3 receiverTop = util.vector().topOf(receiver);

        scene.idle(10);

        showBlock(scene, util, sender, Direction.DOWN);
        scene.idle(5);
        showBlock(scene, util, cassettePlayer, Direction.DOWN);
        scene.idle(15);
        showText(scene, 70, "Broadcast Antennas transmit the output of any video source next to them", senderTop);
        scene.idle(80);

        showBlock(scene, util, receiver, Direction.DOWN);
        scene.idle(10);
        scene.world().showSection(util.select().fromTo(tv, tv.above()), Direction.DOWN);
        scene.idle(5);
        showGenerator(scene, util, tv);
        scene.idle(15);
        scene.overlay().showLine(PonderPalette.GREEN, senderTop, receiverTop, 80);
        turnOnTv(scene, util, tv);
        scene.idle(10);
        showText(scene, 70, "Other Antennas in range receive it and pass it to Televisions next to them", receiverTop);
        scene.idle(90);

        //slot sits low on side
        Vec3 slot = util.vector().blockSurface(receiver, Direction.NORTH).subtract(0, 5 / 16f, 0);
        showText(scene, 80, "Antennas only connect to others on the same frequency", slot);
        scene.idle(10);
        scene.overlay().showScrollInput(slot, Direction.NORTH, 60);
        scene.overlay().showControls(slot, Pointing.DOWN, 60).rightClick();
        // scene.overlay().showControls(slot, Pointing.RIGHT, 60).scroll();
        scene.idle(20);
        updateTv(scene, tv, t -> t.setCableChannels(List.of()));
        scene.overlay().showLine(PonderPalette.RED, senderTop, receiverTop, 50);
        scene.idle(60);
        scene.markAsFinished();
    }

    public static void antennaRange(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = startScene(builder, "antenna_range", "Extending the range of Antennas", 5);
        BlockPos antenna = util.grid().at(2, 1, 2);
        BlockPos rod = antenna.above();

        scene.idle(10);
        showBlock(scene, util, antenna, Direction.DOWN);
        scene.idle(15);
        showText(scene, 50, "Antennas can only reach so far on their own",
                util.vector().blockSurface(antenna, Direction.WEST));
        scene.idle(65);
        showRange(scene, util, antenna, 0);

        //placed late, antennas count rods that are still hidden
        scene.world().setBlock(rod, Blocks.LIGHTNING_ROD.defaultBlockState(), false);
        showBlock(scene, util, rod, Direction.DOWN);
        scene.idle(15);
        showText(scene, 50, "Use Iron Bars or Lightning Rods to extend their range",
                util.vector().blockSurface(rod, Direction.WEST));
        // scene.effects().indicateSuccess(rod);
        scene.idle(65);
        showRange(scene, util, rod, 1);

        BlockPos bars = rod.above();
        BlockState center = Blocks.IRON_BARS.defaultBlockState();
        scene.world().setBlock(bars, center, false);
        showBlock(scene, util, bars, Direction.DOWN);
        scene.idle(15);
        showRange(scene, util, bars, 2);

        Selection sides = util.select().fromTo(bars.offset(-1, 0, -1), bars.offset(1, 0, 1)).substract(util.select().position(bars));
        for (Direction d : Direction.Plane.HORIZONTAL) {
            center = center.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(d), true);
            scene.world().setBlock(bars.relative(d), Blocks.IRON_BARS.defaultBlockState()
                    .setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(d.getOpposite()), true), false);
        }
        scene.world().showSection(sides, Direction.DOWN);
        scene.idle(15);
        scene.world().setBlock(bars, center, false);
        //half for each sides
        showRange(scene, util, bars.west(), 4);
        scene.markAsFinished();
    }


    //helpers



    private static CreateSceneBuilder startScene(SceneBuilder builder, String id, String title, int size) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title(id, title);
        scene.configureBasePlate(0, 0, size);
        scene.showBasePlate();
        return scene;
    }

    private static void showText(SceneBuilder scene, int duration, String text, Vec3 target) {
        scene.overlay().showText(duration)
                .attachKeyFrame()
                .text(text)
                .pointAt(target);
    }

    private static void showRange(SceneBuilder scene, SceneBuildingUtil util, BlockPos pos, int rodBonus) {
        int range = VistaAeroConfigs.ANTENNA_RANGE.get() + VistaAeroConfigs.getAntennaRangePerRod() * rodBonus;
        scene.overlay().showText(40)
                .sharedText("blocks", range)
                .colored(PonderPalette.MEDIUM)
                .placeNearTarget()
                .pointAt(util.vector().blockSurface(pos, Direction.WEST));
        scene.idle(50);
    }

    private static void showBlock(SceneBuilder scene, SceneBuildingUtil util, BlockPos pos, Direction dir) {
        scene.world().showSection(util.select().position(pos), dir);
    }

    private static void showGenerator(CreateSceneBuilder scene, SceneBuildingUtil util, BlockPos tv) {
        BlockState generator = getGenerator();
        if (generator == null) return;

        BlockPos pos = tv.south();
        scene.world().setBlock(pos, generator, false);
        scene.world().setKineticSpeed(util.select().position(pos), -32);
        if (generator.getBlock() instanceof DirectionalKineticBlock) {
            showBlock(scene, util, tv.offset(1, -1, 3), Direction.UP);
            scene.world().showSection(util.select().fromTo(pos, tv.south(3)), Direction.NORTH);
        } else {
            showBlock(scene, util, pos, Direction.NORTH);
        }
    }

    private static void showRequiredPower(SceneBuilder scene, SceneBuildingUtil util, BlockPos tv) {
        BlockPos target = getGenerator() == null ? tv : tv.south();
        var text = scene.overlay().showText(70)
                .attachKeyFrame()
                .colored(PonderPalette.OUTPUT)
                .placeNearTarget()
                .pointAt(util.vector().blockSurface(target, Direction.WEST));
        switch (CommonConfigs.getPowerSource()) {
            case FORGE_ENERGY -> text.sharedText("requires_fe", CommonConfigs.TV_ENERGY_CONSUMPTION_RATE.get());
            case TFMG -> text.sharedText("requires_tfmg", TVBlockEntity.TFMG_RESISTANCE).colored(PonderPalette.INPUT);
            default -> text.sharedText("requires_power");
        }
        scene.idle(80);
    }

    private static void turnOnTv(CreateSceneBuilder scene, SceneBuildingUtil util, BlockPos tv) {
        BlockPos lever = tv.above();
        scene.world().toggleRedstonePower(util.select().position(lever));
        scene.world().modifyBlock(tv, s -> s.setValue(TVBlock.POWER_STATE, PowerState.DIRECT), false);
        scene.effects().indicateRedstone(lever);
    }

    private static void updateTv(SceneBuilder scene, BlockPos pos, Consumer<TVBlockEntity> change) {
        scene.world().modifyBlockEntity(pos, TVBlockEntity.class, tv -> {
            change.accept(tv);
            tv.clientSideUpdateWhenChanged(tv.getLevel().registryAccess());
        });
    }

    private static void setFeed(SceneBuilder scene, BlockPos pos, String image) {
        CassetteTape t = new CassetteTape(VistaAero.res("ponder/" + image), -1, Optional.empty(), Optional.empty(), 0);
        CableChannel c = new CableChannel(Util.NIL_UUID, new VideoContent.Cassette(Holder.direct(t)));
        updateTv(scene, pos, tv -> tv.setCableChannels(List.of(new CableSignal(c, 1))));
    }

    private static void aimCamera(SceneBuilder scene, BlockPos camera, float yaw, float pitch) {
        Quaternionf rot = new Quaternionf().rotationYXZ(yaw * Mth.DEG_TO_RAD, pitch * Mth.DEG_TO_RAD, 0);
        scene.world().modifyBlockEntity(camera, ViewFinderBlockEntity.class, be -> be.setLocalOrientation(rot));
    }

    @Nullable
    private static BlockState getGenerator() {
        return switch (CommonConfigs.getPowerSource()) {
            case TFMG ->
                    CompatObjects.TFMG_GENERATOR.get().defaultBlockState().setValue(BlockStateProperties.FACING, Direction.SOUTH);
            case FORGE_ENERGY -> getForgeEnergyGenerator();
            default -> null;
        };
    }

    @Nullable
    private static BlockState getForgeEnergyGenerator() {
        if (CompatHandler.CREATE_ADDITION) {
            return CompatObjects.ALTERNATOR.get().defaultBlockState().setValue(BlockStateProperties.FACING, Direction.SOUTH);
        }
        //generrators of these are huge multiblocks..
        if (CompatHandler.POWER_GRID) return CompatObjects.POWER_GRID_BATTERY.get().defaultBlockState();
        if (CompatHandler.ELECTRO_ENERGETICS) {
            return CompatObjects.CREATIVE_BATTERY.get().defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP);
        }
        return null;
    }

    private static class AzureParrotPose extends ParrotPose.FacePointOfInterestPose {
        @Override
        public Parrot create(PonderLevel world) {
            Parrot parrot = super.create(world);
            parrot.setVariant(Parrot.Variant.YELLOW_BLUE);
            return parrot;
        }
    }
}
