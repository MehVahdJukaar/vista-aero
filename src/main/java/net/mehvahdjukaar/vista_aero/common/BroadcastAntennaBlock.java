package net.mehvahdjukaar.vista_aero.common;

import com.mojang.serialization.MapCodec;
import net.mehvahdjukaar.moonlight.api.util.Utils;
import net.mehvahdjukaar.moonlight.api.util.math.MthUtils;
import net.mehvahdjukaar.vista.common.cable.ICableNode;
import net.mehvahdjukaar.vista.common.cable.ICableSupport;
import net.mehvahdjukaar.vista_aero.VistaAero;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.List;

public class BroadcastAntennaBlock extends DirectionalBlock implements EntityBlock, ICableNode, ICableSupport {

    public static final MapCodec<BroadcastAntennaBlock> CODEC = simpleCodec(BroadcastAntennaBlock::new);
    private static final EnumMap<Direction, VoxelShape> SHAPES = MthUtils.getAllRotatedVoxelShapes(Shapes.or(
            Block.box(1, 1, 0, 15, 15, 3), Block.box(5, 5, 3, 11, 11, 6),
            Block.box(3, 3, 6, 13, 13, 7),
            Block.box(0, 0, 7, 16, 16, 9), Block.box(7, 7, 8, 9, 9, 16)));

    public BroadcastAntennaBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.UP));
    }

    @Override
    protected MapCodec<BroadcastAntennaBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES.get(state.getValue(FACING).getOpposite());
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(FACING, context.getClickedFace());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    public void addConnectedPositions(Level level, BlockPos pos, BlockState state, List<BlockPos> out) {
        for (Direction dir : Direction.values()) {
            out.add(pos.relative(dir));
        }
        out.addAll(BroadcastAntennaBlockEntity.getAntennasInRange(level, pos));
    }

    @Override
    public float getConnectionStrength(Level level, BlockPos pos, BlockState state, BlockPos to) {
        if (level.getBlockEntity(pos) instanceof BroadcastAntennaBlockEntity a &&
                level.getBlockEntity(to) instanceof BroadcastAntennaBlockEntity b) {
            return a.getStrengthTo(b);
        }

        return 1;
    }


    @Override
    public boolean canSupportCable(BlockState state, Direction side) {
        return side != state.getValue(FACING);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BroadcastAntennaBlockEntity(pos, state);
    }

    @Override
    public @Nullable <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return Utils.getTicker(type, VistaAero.BROADCAST_ANTENNA_TILE.get(), BroadcastAntennaBlockEntity::tick);
    }
}
