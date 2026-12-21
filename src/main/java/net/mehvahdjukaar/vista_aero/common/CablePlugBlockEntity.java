package net.mehvahdjukaar.vista_aero.common;

import dev.ryanhcode.sable.Sable;
import net.mehvahdjukaar.vista.common.cable.CableNetwork;
import net.mehvahdjukaar.vista_aero.VistaAero;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;

//all this is ripped from spring code
public abstract class CablePlugBlockEntity extends BlockEntity {
    private static final long EMPTY = Long.MAX_VALUE;

    private final BlockPos[] plugs;

    private boolean assembling;

    protected CablePlugBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, int plugCount) {
        super(type, pos, state);
        this.plugs = new BlockPos[plugCount];
    }

    //unit vector, block local
    public abstract Vec3 getPlugDir(int plug);

    public abstract Vec3 getNormal();

    public abstract Vec3 getAttachmentPoint(int plug);

    //side is one that was clicked
    public boolean canUsePlug(int plug, Direction side) {
        return true;
    }

    //where the outline goes while linking
    public Vec3 getPreviewPoint(Direction side) {
        return Vec3.atCenterOf(worldPosition);
    }

    public Direction getPlugSideAt(Vec3 hit) {
        int best = 0;
        for (int i = 1; i < plugs.length; i++) {
            if (this.getAttachmentPoint(i).distanceToSqr(hit) < this.getAttachmentPoint(best).distanceToSqr(hit))
                best = i;
        }
        Vec3 dir = this.getPlugDir(best);
        return Direction.getNearest(dir.x, dir.y, dir.z);
    }

    public int getPlugCount() {
        return plugs.length;
    }

    //-1 if taken
    public int getFreePlug(Direction side) {
        for (int i = 0; i < plugs.length; i++) {
            if (this.isPlugFree(i) && this.canUsePlug(i, side)) return i;
        }
        return -1;
    }

    public boolean isPlugFree(int plug) {
        return plugs[plug] == null;
    }

    //-1 if not linked to it
    public int getPlug(BlockPos other) {
        for (int i = 0; i < plugs.length; i++) {
            if (other.equals(plugs[i])) return i;
        }
        return -1;
    }

    @Nullable
    public BlockPos getLink(int plug) {
        return plugs[plug];
    }

    public boolean canBendTo(int plug, CablePlugBlockEntity other, int otherPlug) {
        Vec3 start = this.getWorldPlugPoint(plug);
        Vec3 startDir = this.getWorldPlugDirection(plug);
        Vec3 end = other.getWorldPlugPoint(otherPlug);
        Vec3 endDir = other.getWorldPlugDirection(otherPlug);

        //plug pointing away from the other one. bit of slack so side by side ones still connect
        Vec3 dir = end.subtract(start).normalize();
        if (startDir.dot(dir) < -0.2 || endDir.dot(dir) > 0.2) return false;

        Vec3[] c = getBezier(start, startDir, end, endDir);
        for (int i = 0; i <= 32; i++) {
            double t = i / 32d;
            double u = 1 - t;
            Vec3 d1 = c[1].subtract(c[0]).scale(3 * u * u)
                    .add(c[2].subtract(c[1]).scale(6 * u * t))
                    .add(c[3].subtract(c[2]).scale(3 * t * t));
            Vec3 d2 = c[2].subtract(c[1].scale(2)).add(c[0]).scale(6 * u)
                    .add(c[3].subtract(c[2].scale(2)).add(c[1]).scale(6 * t));
            double l = d1.length();
            //curvature is |d1 x d2| / l^3, fails if bend radius goes under 1/8 of a block
            if (l * l * l < 0.125 * d1.cross(d2).length()) return false;
        }
        return true;
    }

    public int @Nullable [] pickPlugs(Direction side, CablePlugBlockEntity other, Direction otherSide) {
        int[] best = null;
        double min = Double.MAX_VALUE;
        for (int i = 0; i < plugs.length; i++) {
            if (!this.isPlugFree(i) || !this.canUsePlug(i, side)) continue;
            for (int j = 0; j < other.plugs.length; j++) {
                if (!other.isPlugFree(j) || !other.canUsePlug(j, otherSide) || !this.canBendTo(i, other, j)) continue;

                //shortest wins. far one usually would have to loop around anyways
                double d = other.getWorldPlugPoint(j).distanceToSqr(this.getWorldPlugPoint(i));
                if (d < min) {
                    min = d;
                    best = new int[]{i, j};
                }
            }
        }
        return best;
    }

    private Vec3 getWorldPlugPoint(int plug) {
        return Sable.HELPER.projectOutOfSubLevel(level, this.getAttachmentPoint(plug));
    }

    private Vec3 getWorldPlugDirection(int plug) {
        Vec3 tip = this.getAttachmentPoint(plug).add(this.getPlugDir(plug));
        return Sable.HELPER.projectOutOfSubLevel(level, tip).subtract(this.getWorldPlugPoint(plug));
    }

    public static Vec3[] getBezier(Vec3 start, Vec3 startDir, Vec3 end, Vec3 endDir) {
        double handle = getHandleLength(start.distanceTo(end));
        return new Vec3[]{start, start.add(startDir.scale(handle)), end.add(endDir.scale(handle)), end};
    }

    public static double getHandleLength(double dist) {
        return Math.min(dist / 5 + 0.25, dist / 3);
    }

    public void link(int plug, CablePlugBlockEntity other, int otherPlug) {
        this.plugs[plug] = other.worldPosition;
        other.plugs[otherPlug] = this.worldPosition;
        this.sync();
        other.sync();
        CableNetwork.markChanged(level, worldPosition);
        CableNetwork.markChanged(level, other.worldPosition);
    }

    public static void tick(Level level, BlockPos pos, BlockState state, CablePlugBlockEntity tile) {
        for (int i = 0; i < tile.plugs.length; i++) {
            BlockPos p = tile.plugs[i];
            //one end is enough
            if (p == null || pos.asLong() > p.asLong() || !level.isLoaded(p)) continue;

            if (Sable.HELPER.getContaining(level, pos) == Sable.HELPER.getContaining(level, p)) {
                continue;
            }
            if (!(level.getBlockEntity(p) instanceof CablePlugBlockEntity other)) {
                continue;
            }
            int j = other.getPlug(pos);
            if (j == -1) {
                continue;
            }

            if (tile.isOverstretched(i, other, j)) {
                tile.snap(i, other, j);
            }
        }
    }

    public void snapBrokenCables() {
        for (int i = 0; i < plugs.length; i++) {
            BlockPos p = plugs[i];

            if (p == null || !(level.getBlockEntity(p) instanceof CablePlugBlockEntity other)) {
                continue;
            }
            int j = other.getPlug(worldPosition);
            if (j != -1 && this.isOverstretched(i, other, j)) {
                this.snap(i, other, j);
            }
        }
    }

    private boolean isOverstretched(int plug, CablePlugBlockEntity other, int otherPlug) {
        return VideoCableItem.testExceedsRange(level, worldPosition, other.worldPosition) || !this.canBendTo(plug, other, otherPlug);
    }

    private void snap(int plug, CablePlugBlockEntity other, int otherPlug) {
        Vec3 mid = this.getWorldPlugPoint(plug).add(other.getWorldPlugPoint(otherPlug)).scale(0.5);

        this.plugs[plug] = null;
        other.plugs[otherPlug] = null;
        this.sync();
        other.sync();
        CableNetwork.markChanged(level, worldPosition);
        CableNetwork.markChanged(level, other.worldPosition);

        level.playSound(null, mid.x, mid.y, mid.z, SoundEvents.LEASH_KNOT_BREAK, SoundSource.BLOCKS, 1, 1);
        ItemEntity drop = new ItemEntity(level, mid.x, mid.y, mid.z, new ItemStack(VistaAero.VIDEO_CABLE.get()));
        drop.setDefaultPickUpDelay();
        level.addFreshEntity(drop);
    }

    public void setPartnerPos(BlockPos oldPos, BlockPos newPos) {
        if (this.replacePlug(oldPos, newPos)) {
            this.sync();
            CableNetwork.markChanged(level, worldPosition);
        }
    }

    private boolean replacePlug(BlockPos from, @Nullable BlockPos to) {
        for (int i = 0; i < plugs.length; i++) {
            if (from.equals(plugs[i])) {
                plugs[i] = to;
                return true;
            }
        }
        return false;
    }

    public void onBlockRemoved() {
        if (assembling) return;
        int cut = this.unlinkAll();
        if (cut > 0) {
            Block.popResource(level, worldPosition, new ItemStack(VistaAero.VIDEO_CABLE.get(), cut));
        }
    }

    public void onMoved(BlockPos oldPos) {
        for (BlockPos l : plugs) {
            if (l != null && level.getBlockEntity(l) instanceof CablePlugBlockEntity partner) {
                partner.setPartnerPos(oldPos, worldPosition);
            }
        }
        CableNetwork.markChanged(level, worldPosition);
    }

    public void beforeMove() {
        this.assembling = true;
    }

    //returns how many cables got cut
    public int unlinkAll() {
        int count = 0;
        for (int i = 0; i < plugs.length; i++) {
            BlockPos p = plugs[i];
            if (p == null) continue;
            if (level.getBlockEntity(p) instanceof CablePlugBlockEntity other && other.replacePlug(worldPosition, null)) {
                other.sync();
            }
            CableNetwork.markChanged(level, p);
            plugs[i] = null;
            count++;
        }
        if (count > 0) this.sync();
        return count;
    }

    @Override
    public void setLevel(Level level) {
        super.setLevel(level);
        CableNetwork.markChanged(level, worldPosition);
    }

    private void sync() {
        this.setChanged();
        level.sendBlockUpdated(worldPosition, this.getBlockState(), this.getBlockState(), Block.UPDATE_CLIENTS);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        long[] saved = new long[plugs.length];
        for (int i = 0; i < plugs.length; i++) {
            saved[i] = plugs[i] == null ? EMPTY : plugs[i].asLong();
        }
        tag.putLongArray("Plugs", saved);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        Arrays.fill(plugs, null);
        long[] saved = tag.getLongArray("Plugs");
        for (int i = 0; i < Math.min(saved.length, plugs.length); i++) {
            if (saved[i] != EMPTY) plugs[i] = BlockPos.of(saved[i]);
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return this.saveWithoutMetadata(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
