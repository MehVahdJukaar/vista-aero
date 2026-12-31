package net.mehvahdjukaar.vista_aero.common.antenna;

import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;
import com.simibubi.create.foundation.utility.CreateLang;
import dev.ryanhcode.sable.Sable;
import net.createmod.catnip.lang.LangBuilder;
import net.mehvahdjukaar.moonlight.api.integration.SableCompat;
import net.mehvahdjukaar.vista.common.cable.CableNetwork;
import net.mehvahdjukaar.vista_aero.VistaAero;
import net.mehvahdjukaar.vista_aero.configs.VistaAeroConfigs;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

import java.util.*;

public class BroadcastAntennaBlockEntity extends SmartBlockEntity implements IHaveGoggleInformation {

    public static final TagKey<Block> RODS = TagKey.create(Registries.BLOCK, VistaAero.res("antenna_rods"));

    private static final float PARTICLE_SPEED = 0.08f;
    private static final int STRENGTH_STEPS = 16;
    private static final int MAX_RODS = 8;
    public static final int WAVE_INTERVAL = 12;
    private static final int HUM_INTERVAL = 96;

    private static final Map<Level, Set<BroadcastAntennaBlockEntity>> LOADED = new WeakHashMap<>();

    private int range = VistaAeroConfigs.ANTENNA_RANGE.get();
    private Map<BlockPos, Float> lastLinkStrength = Map.of();
    private int waveTimer = 0;

    private ScrollValueBehaviour frequency;

    public BroadcastAntennaBlockEntity(BlockPos pos, BlockState state) {
        super(VistaAero.BROADCAST_ANTENNA_TILE.get(), pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        behaviours.add(frequency = new AntennaScrollValueBehaviour(this).between(0, 256));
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
            if (other.getFrequency() != getFrequency())continue;

            double distSq = distanceSqTo(other.worldPosition);
            double maxDist = Math.max(range, other.range);
            if (distSq <= maxDist * maxDist) {
                found.add(other.worldPosition);
            }
        }
        return found;
    }

    public static List<BlockPos> getAntennasReaching(Level level, BlockPos pos, int frequency) {
        List<BlockPos> found = new ArrayList<>();
        for (BroadcastAntennaBlockEntity antenna : LOADED.getOrDefault(level, Set.of())) {
            if (antenna.getFrequency() == frequency) {
                double distSq = antenna.distanceSqTo(pos);
                if (distSq <= antenna.range * antenna.range) {
                    found.add(antenna.worldPosition);
                }
            }
        }
        return found;
    }

    private double distanceSqTo(BlockPos other) {
        return Sable.HELPER.distanceSquaredWithSubLevels(level, Vec3.atCenterOf(worldPosition), Vec3.atCenterOf(other));
    }

    public float getStrengthTo(BlockPos other) {
        double maxDist = range;
        if (level.getBlockEntity(other) instanceof BroadcastAntennaBlockEntity t) {
            maxDist = Math.max(range, t.range);
        }
        double fadeRange = VistaAeroConfigs.getAntennaRangePerRod() / 2f;
        double strength = (maxDist - Math.sqrt(distanceSqTo(other))) / fadeRange;
        //in steps or moving antennas would update the network constantly
        return Mth.clamp(Mth.floor(strength * STRENGTH_STEPS) / (float) STRENGTH_STEPS, 0, 1);
    }

    public int getFrequency() {
        return frequency.getValue();
    }

    private int countRods() {
        Direction facing = getBlockState().getValue(BroadcastAntennaBlock.FACING);
        int rods = 0;
        while (rods < MAX_RODS) {
            BlockState above = level.getBlockState(worldPosition.relative(facing, rods + 1));
            if (!isRodAlong(above, facing.getAxis()) && !isBars(above)) break;
            rods++;
        }
        return rods;
    }

    private static boolean isRodAlong(BlockState state, Direction.Axis axis) {
        if (!state.is(RODS)) {
            return false;
        }
        if (state.hasProperty(BlockStateProperties.FACING)) {
            return state.getValue(BlockStateProperties.FACING).getAxis() == axis;
        }
        //simple radio antennas
        return !state.hasProperty(BlockStateProperties.AXIS)
                || state.getValue(BlockStateProperties.AXIS) == axis;
    }

    private float getRodsStrength() {
        Direction facing = getBlockState().getValue(BroadcastAntennaBlock.FACING);
        int rods = countRods();
        float strength = rods;
        for (int i = 1; i <= rods; i++) {
            BlockPos p = worldPosition.relative(facing, i);
            if (isBars(level.getBlockState(p))) {
                for (Direction d : Direction.values()) {
                    if (d.getAxis() != facing.getAxis() && isBars(level.getBlockState(p.relative(d)))) {
                        strength += 0.5f;
                        //half powe for side
                    }
                }
            }
        }
        return strength;
    }

    private static boolean isBars(BlockState state) {
        return state.getBlock() instanceof IronBarsBlock;
    }

    private int computeRange() {
        return VistaAeroConfigs.ANTENNA_RANGE.get() + (int) (VistaAeroConfigs.getAntennaRangePerRod() * getRodsStrength());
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
            linkStrength.put(p, getStrengthTo(p));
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
    public void invalidate() {
        super.invalidate();
        if (level == null || level.isClientSide) return;
        Set<BroadcastAntennaBlockEntity> l = LOADED.get(level);
        if (l != null) {
            l.remove(this);
        }

        markLinkedChanged();
    }

    public void markLinkedChanged() {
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

    @Override
    public void tick() {
        super.tick();
        //game time is frozen in ponder
        if (level.isClientSide) {
            if (waveTimer % HUM_INTERVAL == 0) {
                level.playLocalSound(worldPosition, VistaAero.ANTENNA_AMBIENT_SOUND.get(), SoundSource.BLOCKS, 1, 1, false);
            }
            if (waveTimer++ % WAVE_INTERVAL == 0) {
                spawnWaves();
            }
        }
    }

    public float getWaveTime(float partialTick) {
        return waveTimer - 1 + partialTick;
    }

    @Override
    public void lazyTick() {
        super.lazyTick();
        if (level.isClientSide) return;

        updateRange();
        if (SableCompat.isOnSubLevel(level, worldPosition)) {
            //for (BlockPos p : getLinkedAntennas()) {
            //    CableNetwork.markChanged(level, p);
            //}
            updateMovingLinks();
        }
    }
}
