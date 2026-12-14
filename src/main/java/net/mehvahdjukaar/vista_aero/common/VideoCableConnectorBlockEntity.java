package net.mehvahdjukaar.vista_aero.common;

import dev.ryanhcode.sable.companion.math.JOMLConversion;
import net.mehvahdjukaar.vista_aero.VistaAero;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3d;

import java.util.UUID;

//all this is ripped from spring code
public class VideoCableConnectorBlockEntity extends BlockEntity {

    protected boolean isController;
    protected BlockPos partnerPos;
    @Nullable
    private UUID partnerSubLevel;

    public VideoCableConnectorBlockEntity(BlockPos pos, BlockState state) {
        super(VistaAero.VIDEO_CABLE_CONNECTOR_TILE.get(), pos, state);
    }

    public Vector3d getCenter() {
        final BlockState state = this.getBlockState();

        final Direction facing = VideoCableConnectorBlock.getFacing(state);
        final Vec3i facingVec = facing.getNormal();

        double scale = 0.5 - 5.0 / 16.0;
        return JOMLConversion.atCenterOf(this.worldPosition)
                .sub(facingVec.getX() * scale,
                        facingVec.getY() * scale,
                        facingVec.getZ() * scale);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);

        tag.putBoolean("Controller", this.isController);

        if (this.partnerPos == null) return;

        if (this.partnerSubLevel != null) {
            tag.putUUID("GoalSubLevel", this.partnerSubLevel);
        }
        tag.putLong("Goal", partnerPos.asLong());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);

        this.isController = tag.getBoolean("Controller");

        this.partnerSubLevel = tag.hasUUID("GoalSubLevel") ? tag.getUUID("GoalSubLevel") : null;
        this.partnerPos = tag.contains("Goal") ? BlockPos.of(tag.getLong("Goal")) : null;
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return this.saveWithoutMetadata(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    public void setPartnerPos(final BlockPos pos, final UUID subLevel) {
        this.partnerPos = pos;
        this.partnerSubLevel = subLevel;
        this.setChanged();
        this.level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    public boolean isController() {
        return this.isController;
    }

    public void setController(final boolean b) {
        this.isController = b;
    }

    public @Nullable VideoCableConnectorBlockEntity getPairedSpring() {
        if (this.partnerPos == null) {
            return null;
        }

        final BlockEntity be = this.level.getBlockEntity(this.partnerPos);
        if (be instanceof VideoCableConnectorBlockEntity) {
            return (VideoCableConnectorBlockEntity) be;
        }
        return null;
    }

    public UUID getPartnerSubLevelID() {
        return this.partnerSubLevel;
    }
}
