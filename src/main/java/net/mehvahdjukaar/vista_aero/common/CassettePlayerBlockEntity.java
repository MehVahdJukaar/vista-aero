package net.mehvahdjukaar.vista_aero.common;

import net.mehvahdjukaar.moonlight.api.block.ItemDisplayTile;
import net.mehvahdjukaar.vista.VistaMod;
import net.mehvahdjukaar.vista.api.ITvCassette;
import net.mehvahdjukaar.vista.api.VideoContent;
import net.mehvahdjukaar.vista.common.cable.CableChannel;
import net.mehvahdjukaar.vista.common.cable.CableNetwork;
import net.mehvahdjukaar.vista.common.cable.ICableSource;
import net.mehvahdjukaar.vista_aero.VistaAero;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

public class CassettePlayerBlockEntity extends ItemDisplayTile implements ICableSource {
    private UUID myUUID = UUID.randomUUID();

    public CassettePlayerBlockEntity(BlockPos pos, BlockState state) {
        super(VistaAero.CASSETTE_PLAYER_TILE.get(), pos, state);
    }

    public int getComparatorOutput() {
        ItemStack displayed = this.getDisplayedItem();
        if (displayed.getItem() instanceof ITvCassette tc) return tc.getAnalogSignalStrengthInTv(displayed);
        return 0;
    }

    @Override
    public void addChannels(List<CableChannel> channels) {
        VideoContent content = VideoContent.of(this.getDisplayedItem());

        if (content != VideoContent.NONE) {
            channels.add(new CableChannel(myUUID, content));
        }
    }


    @Override
    public void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putUUID("UUID", myUUID);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        if (tag.hasUUID("UUID")) {
            this.myUUID = tag.getUUID("UUID");
        }
        super.loadAdditional(tag, registries);
    }


    @Override
    public void setLevel(Level level) {
        super.setLevel(level);
        CableNetwork.markChanged(level, worldPosition);
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        CableNetwork.markChanged(level, worldPosition);
    }


    @Override
    public void serverSideUpdateWhenChanged(HolderLookup.Provider registries) {
        BlockState state = this.getBlockState();
        boolean hasTape = !this.getDisplayedItem().isEmpty();
        if (state.getValue(CassettePlayerBlock.HAS_TAPE) != hasTape) {
            level.setBlock(worldPosition, state.setValue(CassettePlayerBlock.HAS_TAPE, hasTape), Block.UPDATE_ALL);
        }
        CableNetwork.markChanged(level, worldPosition);
    }


    @Override
    public void clientSideUpdateWhenChanged(HolderLookup.Provider registries) {
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_IMMEDIATE);
    }

    @Override
    public boolean canPlaceItem(int index, ItemStack stack) {
        return this.isEmpty() && (stack.getItem() instanceof ITvCassette);
    }

    @Override
    public boolean canPlaceItemThroughFace(int index, ItemStack stack, @Nullable Direction direction) {
        return true;
    }

    @Override
    public boolean canTakeItemThroughFace(int index, ItemStack stack, Direction direction) {
        return true;
    }


    @Override
    public SoundEvent getAddItemSound() {
        return VistaMod.CASSETTE_INSERT_SOUND.get();
    }

    @Override
    public void onItemRemoved(Player player, ItemStack stack, int slot) {
        super.onItemRemoved(player, stack, slot);
        level.playSound(player, worldPosition, VistaMod.CASSETTE_EJECT_SOUND.get(), SoundSource.BLOCKS, 1, 1);
    }

}
