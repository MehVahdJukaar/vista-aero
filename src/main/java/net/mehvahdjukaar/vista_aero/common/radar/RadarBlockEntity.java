package net.mehvahdjukaar.vista_aero.common.radar;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import dev.ryanhcode.sable.Sable;
import net.mehvahdjukaar.moonlight.api.platform.PlatHelper;
import net.mehvahdjukaar.vista.api.client.IVideoSource;
import net.mehvahdjukaar.vista.common.broadcast.LevelBEBroadcastLocation;
import net.mehvahdjukaar.vista.common.cable.CableNetwork;
import net.mehvahdjukaar.vista.common.cassette.IBroadcastSource;
import net.mehvahdjukaar.vista_aero.VistaAero;
import net.mehvahdjukaar.vista_aero.client.video_source.RadarVideoSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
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
    private List<Vec3> dots = List.of();
    private float angle = 0;

    public RadarBlockEntity(BlockPos pos, BlockState state) {
        super(VistaAero.RADAR_TILE.get(), pos, state);
        if (PlatHelper.getPhysicalSide().isClient()) {
            this.videoSource = new RadarVideoSource(this);
        } else {
            this.videoSource = null;
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level.isClientSide) {
            angle += Math.abs(convertToAngular(getSpeed()));
            if (angle >= 360) {
                angle %= 360;
                scanEntities();
            }
        }
    }

    private void scanEntities() {
        Vec3 center = Sable.HELPER.projectOutOfSubLevel(level, worldPosition.getCenter());
        List<Vec3> found = new ArrayList<>();
        for (Entity e : level.getEntities(null, AABB.ofSize(center, RANGE * 2, RANGE * 2, RANGE * 2))) {
            found.add(e.position().subtract(center));
        }
        this.dots = found;
    }

    public List<Vec3> getDots() {
        return dots;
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
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        if (tag.hasUUID("UUID")) {
            this.myUUID = tag.getUUID("UUID");
        }
        if (level != null) {
            this.ensureLinked(level, LevelBEBroadcastLocation.of(this));
        }
    }
}
