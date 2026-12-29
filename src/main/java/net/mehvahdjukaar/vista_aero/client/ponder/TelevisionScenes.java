package net.mehvahdjukaar.vista_aero.client.ponder;

import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import net.createmod.catnip.math.Pointing;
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
import net.mehvahdjukaar.vista_aero.integration.CompatObjects;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.animal.Parrot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

public class TelevisionScenes {

    public static void intro(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = startScene(builder, "television_intro", "Watching videos on Televisions", 5);
        BlockPos tv = util.grid().at(2, 1, 2);
        BlockPos player = util.grid().at(1, 1, 2);

        //standard start pattern
        scene.idle(10);
        scene.world().showSection(util.select().position(tv), Direction.DOWN);

        scene.idle(10);
        showGenerator(scene, util, tv);
        scene.world().showSection(util.select().position(tv.above()), Direction.DOWN);
        scene.world().showSection(util.select().position(player), Direction.EAST);
        scene.idle(10);

        showText(scene, 70, "Televisions show the output of any video source next to them",
                util.vector().blockSurface(player, Direction.NORTH));
        scene.idle(20);
        turnOnTv(scene, util, tv);
        scene.idle(70);
        scene.markAsFinished();
    }

    public static void tempGeneric(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = startScene(builder, "television", "Video System", 7);
        Selection cog = util.select().position(7, 1, 1);
        BlockState generator = placeGenerator(scene, util, util.grid().at(6, 1, 1), Direction.EAST, 32);
        if (generator != null) {
            updateTv(scene, util.grid().at(5, 1, 1), tv -> tv.setHasEnergy(true));
        }
        scene.idle(10);
        scene.world().showSection(util.select().layersFrom(1).substract(cog), Direction.DOWN);
        if (hasShaft(generator)) {
            scene.world().showSection(util.select().position(7, 0, 2), Direction.UP);
            scene.world().showSection(cog, Direction.DOWN);
        }
        scene.idle(60);
    }


    public static void videoCamera(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = startScene(builder, "video_camera", "Filming with Video Cameras", 5);
        BlockPos tv = util.grid().at(3, 1, 2);
        BlockPos camera = util.grid().at(2, 1, 2);
        Vec3 cameraFront = util.vector().blockSurface(camera, Direction.NORTH);
        Vec3 cameraTop = util.vector().topOf(camera);
        scene.idle(10);
        scene.world().showSection(util.select().position(camera), Direction.DOWN);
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

    @Nullable
    private static BlockState placeGenerator(CreateSceneBuilder scene, SceneBuildingUtil util, BlockPos pos, Direction shaftSide, float speed) {
        BlockState generator = getGenerator(shaftSide);
        if (generator != null) {
            scene.world().setBlock(pos, generator, false);
            scene.world().setKineticSpeed(util.select().position(pos), speed);
        }
        return generator;
    }

    private static void showGenerator(CreateSceneBuilder scene, SceneBuildingUtil util, BlockPos tv) {
        BlockPos pos = tv.south();
        BlockState generator = placeGenerator(scene, util, pos, Direction.SOUTH, -32);
        if (hasShaft(generator)) {
            scene.world().showSection(util.select().position(tv.offset(1, -1, 3)), Direction.UP);
            scene.world().showSection(util.select().fromTo(pos, tv.south(3)), Direction.NORTH);
        } else if (generator != null) {
            scene.world().showSection(util.select().position(pos), Direction.NORTH);
        }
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
    private static BlockState getGenerator(Direction shaftSide) {
        return switch (CommonConfigs.getPowerSource()) {
            case TFMG ->
                    CompatObjects.TFMG_GENERATOR.get().defaultBlockState().setValue(BlockStateProperties.FACING, shaftSide);
            case FORGE_ENERGY -> getForgeEnergyGenerator(shaftSide);
            default -> null;
        };
    }

    @Nullable
    private static BlockState getForgeEnergyGenerator(Direction shaftSide) {
        if (CompatHandler.CREATE_ADDITION) {
            return CompatObjects.ALTERNATOR.get().defaultBlockState().setValue(BlockStateProperties.FACING, shaftSide);
        }
        //generrators of these are huge multiblocks..
        if (CompatHandler.POWER_GRID) return CompatObjects.POWER_GRID_BATTERY.get().defaultBlockState();
        if (CompatHandler.ELECTRO_ENERGETICS) {
            return CompatObjects.CREATIVE_BATTERY.get().defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP);
        }
        return null;
    }

    private static boolean hasShaft(@Nullable BlockState generator) {
        return generator != null && generator.getBlock() instanceof DirectionalKineticBlock;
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
