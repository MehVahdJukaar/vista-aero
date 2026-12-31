package net.mehvahdjukaar.vista_aero.common.radar;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollOptionBehaviour;
import dev.ryanhcode.sable.Sable;
import net.mehvahdjukaar.moonlight.api.platform.PlatHelper;
import net.mehvahdjukaar.vista.api.client.IVideoSource;
import net.mehvahdjukaar.vista.common.broadcast.LevelBEBroadcastLocation;
import net.mehvahdjukaar.vista.common.cable.CableNetwork;
import net.mehvahdjukaar.vista.common.cassette.IBroadcastSource;
import net.mehvahdjukaar.vista_aero.VistaAero;
import net.mehvahdjukaar.vista_aero.client.video_source.RadarVideoSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class RadarBlockEntity extends KineticBlockEntity implements IBroadcastSource {

    //TODO: config
    public static final int RANGE = 64;

    private UUID myUUID = UUID.randomUUID();
    @Nullable
    private final IVideoSource videoSource;
    private final List<Vec3> scanned = new ArrayList<>();
    private final List<Vec3> dots = new ArrayList<>();
    private float angle = 0;
    private ScrollOptionBehaviour<RadarTargetMode> targetMode;
    private int signal = 0;

    public RadarBlockEntity(BlockPos pos, BlockState state) {
        super(VistaAero.RADAR_TILE.get(), pos, state);
        if (PlatHelper.getPhysicalSide().isClient()) {
            this.videoSource = new RadarVideoSource(this);
        } else {
            this.videoSource = null;
        }
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        super.addBehaviours(behaviours);
        behaviours.add(targetMode = new ScrollOptionBehaviour<>(RadarTargetMode.class,
                Component.translatable("vista_aero.gui.radar.targets"), this, new RadarTargetSlot()));
    }

    @Override
    public void tick() {
        super.tick();
        if (level.isClientSide && getSpeed() != 0) {
            float newAngle = KineticBlockEntityRenderer.getAngleForBe(this, worldPosition, Direction.Axis.Y);
            float swept = getTurnedAngle(angle, newAngle);
            this.angle = newAngle;
            sweepDots(swept);
        }
    }

    @Override
    public void lazyTick() {
        super.lazyTick();
        if (level.isClientSide) return;

        int newSignal = computeSignal();
        if (newSignal != signal) {
            signal = newSignal;
            setChanged();
            level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        }
    }

    private int computeSignal() {
        if (getSpeed() == 0) return 0;
        double closest = Double.MAX_VALUE;
        for (Vec3 v : findTargets()) {
            closest = Math.min(closest, v.length());
        }
        if (closest == Double.MAX_VALUE) return 0;
        return Math.max(1, 15 - (int) (closest / RANGE * 15));
    }

    public int getComparatorOutput() {
        return signal;
    }

    private void sweepDots(float swept) {
        boolean isPassingNorth = getTurnedAngle(0, angle) < swept;
        if (isPassingNorth) scanEntities();

        dots.removeIf(d -> getAngleBehindLine(d) < swept);
        for (Vec3 pos : scanned) {
            if (getAngleBehindLine(pos) < swept) {
                dots.add(pos);
            }
        }
    }

    private void scanEntities() {
        scanned.clear();
        scanned.addAll(findTargets());
    }

    private List<Vec3> findTargets() {
        List<Vec3> found = new ArrayList<>();
        Vec3 center = Sable.HELPER.projectOutOfSubLevel(level, worldPosition.getCenter());
        for (Entity e : level.getEntities(null, AABB.ofSize(center, RANGE * 2, RANGE * 2, RANGE * 2))) {
            if (targetMode.get().canSee(e)) {
                found.add(e.position().subtract(center));
            }
        }
        return found;
    }

    private float getAngleBehindLine(Vec3 dot) {
        float dotAngle = (float) Mth.atan2(-dot.x, -dot.z);
        return getTurnedAngle(dotAngle, angle);
    }

    private float getTurnedAngle(float from, float to) {
        return Mth.positiveModulo((to - from) * Math.signum(getSpeed()), Mth.TWO_PI);
    }

    public float getBrightness(Vec3 dot) {
        return 1 - getAngleBehindLine(dot) / Mth.TWO_PI;
    }

    public List<Vec3> getDots() {
        return dots;
    }

    public float getLineAngle() {
        return angle;
    }

    @Override
    public @Nullable IVideoSource getBroadcastVideo() {
        if (getSpeed() == 0) {
            return IVideoSource.NO_SIGNAL;
        } else {
            return videoSource;
        }
    }

    @Override
    public UUID getBroadcastUUID() {
        return myUUID;
    }

    @Override
    public void setLevel(Level level) {
        super.setLevel(level);
        this.ensureLinked(level, LevelBEBroadcastLocation.of(this));
        CableNetwork.markChanged(level, worldPosition);
    }

    @Override
    public void invalidate() {
        super.invalidate();
        CableNetwork.markChanged(level, worldPosition);
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.putUUID("UUID", myUUID);
        tag.putInt("Signal", signal);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        this.signal = tag.getInt("Signal");
        if (tag.hasUUID("UUID")) {
            this.myUUID = tag.getUUID("UUID");
        }
        if (level != null) {
            this.ensureLinked(level, LevelBEBroadcastLocation.of(this));
        }
    }
}
