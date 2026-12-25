package net.mehvahdjukaar.vista_aero.common;

import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueBoxTransform;
import com.simibubi.create.foundation.utility.CreateLang;
import dev.ryanhcode.sable.Sable;
import net.createmod.catnip.data.Couple;
import net.createmod.catnip.lang.LangBuilder;
import net.mehvahdjukaar.moonlight.api.integration.SableCompat;
import net.mehvahdjukaar.vista.common.cable.CableNetwork;
import net.mehvahdjukaar.vista_aero.VistaAero;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RodBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.*;

public class BroadcastAntennaBlockEntity extends BlockEntity implements IHaveGoggleInformation {

    private static final float PARTICLE_SPEED = 0.08f;
    private static final int BASE_RANGE = 128;
    private static final int RANGE_PER_ROD = 64;
    private static final int FADE_RANGE = RANGE_PER_ROD / 2;
    private static final int STRENGTH_STEPS = 16;
    private static final int MAX_RODS = 8;
    //TODO:make configurable

    private static final Map<Level, Set<BroadcastAntennaBlockEntity>> LOADED = new WeakHashMap<>();

    private int range = BASE_RANGE;
    private Map<BlockPos, Float> lastLinkStrength = Map.of();

    //same as create
    private Frequency frequencyFirst = Frequency.EMPTY;
    private Frequency frequencyLast = Frequency.EMPTY;
    public final ValueBoxTransform firstSlot = new AntennaFrequencySlot(true);
    public final ValueBoxTransform secondSlot = new AntennaFrequencySlot(false);

    public BroadcastAntennaBlockEntity(BlockPos pos, BlockState state) {
        super(VistaAero.BROADCAST_ANTENNA_TILE.get(), pos, state);
    }

    public static List<BlockPos> getAntennasInRange(Level level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof BroadcastAntennaBlockEntity t) {
            //return List.of(pos);
            return t.getLinkedAntennas();
        }
        return List.of();
    }

    private List<BlockPos> getLinkedAntennas() {
        List<BlockPos> found = new ArrayList<>();
        for (BroadcastAntennaBlockEntity other : LOADED.getOrDefault(level, Set.of())) {
            if (!other.getNetworkKey().equals(getNetworkKey())) continue;

            double distSq = distanceSqTo(other);
            double maxDist = Math.max(range, other.range);
            if (distSq <= maxDist * maxDist) {
                found.add(other.worldPosition);
            }
        }
        return found;
    }

    private double distanceSqTo(BroadcastAntennaBlockEntity other) {
        return Sable.HELPER.distanceSquaredWithSubLevels(level, Vec3.atCenterOf(worldPosition), Vec3.atCenterOf(other.worldPosition));
    }

    public float getStrengthTo(BroadcastAntennaBlockEntity other) {
        //int maxDist = Math.max(range, other.range);
        //double noiseStart = maxDist * 0.75f;
        double maxDist = Math.max(range, other.range);
        double strength = (maxDist - Math.sqrt(distanceSqTo(other))) / FADE_RANGE;
        //in steps or moving antennas would update the network constantly
        return Mth.clamp(Mth.floor(strength * STRENGTH_STEPS) / (float) STRENGTH_STEPS, 0, 1);
    }

    public Couple<Frequency> getNetworkKey() {
        return Couple.create(frequencyFirst, frequencyLast);
    }

    public void setFrequency(boolean first, ItemStack stack) {
        stack = stack.copy();
        stack.setCount(1);
        ItemStack toCompare = first ? frequencyFirst.getStack() : frequencyLast.getStack();
        boolean changed = !ItemStack.isSameItemSameComponents(stack, toCompare);

        if (changed)
            markLinkedChanged();

        if (first)
            frequencyFirst = Frequency.of(stack);
        else
            frequencyLast = Frequency.of(stack);

        if (!changed)
            return;

        setChanged();
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        markLinkedChanged();
    }

    public boolean testHit(Boolean first, Vec3 hit) {
        BlockState state = getBlockState();
        Vec3 localHit = hit.subtract(Vec3.atLowerCornerOf(worldPosition));
        return (first ? firstSlot : secondSlot).testHit(level, worldPosition, state, localHit);
    }

    @Override
    protected void saveAdditional(CompoundTag nbt, HolderLookup.Provider registries) {
        super.saveAdditional(nbt, registries);
        nbt.put("FrequencyFirst", frequencyFirst.getStack()
                .saveOptional(registries));
        nbt.put("FrequencyLast", frequencyLast.getStack()
                .saveOptional(registries));
    }

    @Override
    protected void loadAdditional(CompoundTag nbt, HolderLookup.Provider registries) {
        super.loadAdditional(nbt, registries);
        frequencyFirst = Frequency.of(ItemStack.parseOptional(registries, nbt.getCompound("FrequencyFirst")));
        frequencyLast = Frequency.of(ItemStack.parseOptional(registries, nbt.getCompound("FrequencyLast")));
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    private int countRods() {
        Direction facing = getBlockState().getValue(BroadcastAntennaBlock.FACING);
        int rods = 0;
        while (rods < MAX_RODS) {
            BlockState above = level.getBlockState(worldPosition.relative(facing, rods + 1));
            if (!(above.getBlock() instanceof RodBlock) || above.getValue(RodBlock.FACING).getAxis() != facing.getAxis()) {
                break;
            }
            rods++;
        }
        return rods;
    }

    private int computeRange() {
        return BASE_RANGE + RANGE_PER_ROD * countRods();
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        new LangBuilder(VistaAero.MOD_ID).translate("gui.goggles.antenna_stats")
                .forGoggles(tooltip);
        new LangBuilder(VistaAero.MOD_ID).translate("gui.goggles.antenna_range")
                .style(ChatFormatting.GRAY)
                .forGoggles(tooltip);
        new LangBuilder(VistaAero.MOD_ID).translate("gui.goggles.blocks", CreateLang.number(computeRange()).component())
                .style(ChatFormatting.AQUA)
                .forGoggles(tooltip, 1);
        return true;
    }

    private void updateRange() {
        int newRange = computeRange();
        if (newRange == range) {
            return;
        }

        markLinkedChanged();
        range = newRange;
        markLinkedChanged();
    }

    private void updateMovingLinks() {
        Map<BlockPos, Float> linkStrength = new HashMap<>();
        for (BlockPos p : getLinkedAntennas()) {
            if (level.getBlockEntity(p) instanceof BroadcastAntennaBlockEntity other) {
                linkStrength.put(p, getStrengthTo(other));
            }
        }
        if (!linkStrength.equals(lastLinkStrength)) {
            for (BlockPos p : lastLinkStrength.keySet()) {
                CableNetwork.markChanged(level, p);
            }
            lastLinkStrength = linkStrength;
            markLinkedChanged();
        }
    }

    @Override
    public void setLevel(Level level) {
        super.setLevel(level);
        if (level.isClientSide) return;
        LOADED.computeIfAbsent(level, l -> new HashSet<>()).add(this);
        markLinkedChanged();
    }

    //also runs on chunk unload
    @Override
    public void setRemoved() {
        super.setRemoved();
        if (level == null || level.isClientSide) return;
        Set<BroadcastAntennaBlockEntity> l = LOADED.get(level);
        if (l != null) {
            l.remove(this);
        }

        markLinkedChanged();
    }

    private void markLinkedChanged() {
        CableNetwork.markChanged(level, worldPosition);
        for (BlockPos p : getLinkedAntennas()) {
            CableNetwork.markChanged(level, p);
        }
    }

    private void spawnWaves() {
        Direction facing = getBlockState().getValue(BroadcastAntennaBlock.FACING);
        float height = countRods() + 0.4f;
        Vec3 pos = Vec3.atCenterOf(worldPosition).relative(facing, 0.3);
        level.addParticle(VistaAero.ANTENNA_WAVE.get(), pos.x, pos.y, pos.z,
                height, PARTICLE_SPEED, facing.get3DDataValue());
    }

    public static void tick(Level level, BlockPos pos, BlockState state, BroadcastAntennaBlockEntity tile) {
        if (level.isClientSide) {
            if (level.getGameTime() % 12 == 0) tile.spawnWaves();
        } else if (level.getGameTime() % 10 == 0) {
            tile.updateRange();
            if (SableCompat.isOnSubLevel(level, pos)) {
                tile.updateMovingLinks();
            }
        }
    }
}
