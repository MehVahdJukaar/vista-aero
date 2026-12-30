package net.mehvahdjukaar.vista_aero.mixins.compat;

import net.mehvahdjukaar.moonlight.api.util.Utils;
import net.mehvahdjukaar.supplementaries.common.block.blocks.SpeakerBlock;
import net.mehvahdjukaar.supplementaries.common.block.tiles.SpeakerBlockTile;
import net.mehvahdjukaar.supplementaries.reg.ModRegistry;
import net.mehvahdjukaar.vista_aero.integration.supplementaries.ISpeakerWithDiaphragm;
import net.mehvahdjukaar.vista_aero.integration.supplementaries.SpeakerDiaphragm;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(SpeakerBlock.class)
public abstract class CompatSpeakerBlockMixin implements EntityBlock {

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if(!level.isClientSide) return null;
        return Utils.getTicker(type, ModRegistry.SPEAKER_BLOCK_TILE.get(), SpeakerDiaphragm::tick);
    }


    @Inject(method = "triggerEvent", at = @At("HEAD"))
    private void vista_aero$moveDiaphragm(BlockState state, Level world, BlockPos pos, int eventID, int eventParam,
                                          CallbackInfoReturnable<Boolean> cir) {
        if (world.isClientSide && eventID == SpeakerBlock.SPEAK_EVENT && world.getBlockEntity(pos) instanceof SpeakerBlockTile tile) {
            ((ISpeakerWithDiaphragm) tile).vista_aero$getDiaphragm().speak();
        }
    }
}
