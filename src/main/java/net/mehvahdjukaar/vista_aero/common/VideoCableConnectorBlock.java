package net.mehvahdjukaar.vista_aero.common;

import com.mojang.serialization.MapCodec;
import net.mehvahdjukaar.moonlight.api.util.math.MthUtils;
import net.mehvahdjukaar.vista_aero.VistaAero;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.FaceAttachedHorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class VideoCableConnectorBlock extends FaceAttachedHorizontalDirectionalBlock implements EntityBlock {

    public static final MapCodec<VideoCableConnectorBlock> CODEC = simpleCodec(VideoCableConnectorBlock::new);

    private static final VoxelShape SHAPE_NORTH = Block.box(4, 4, 11, 12, 12, 16);
    private static final VoxelShape SHAPE_SOUTH = MthUtils.rotateVoxelShape(SHAPE_NORTH, Direction.SOUTH);
    private static final VoxelShape SHAPE_WEST = MthUtils.rotateVoxelShape(SHAPE_NORTH, Direction.WEST);
    private static final VoxelShape SHAPE_EAST = MthUtils.rotateVoxelShape(SHAPE_NORTH, Direction.EAST);
    private static final VoxelShape SHAPE_UP = MthUtils.rotateVoxelShape(SHAPE_NORTH, Direction.UP);
    private static final VoxelShape SHAPE_DOWN = MthUtils.rotateVoxelShape(SHAPE_NORTH, Direction.DOWN);

    public VideoCableConnectorBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACE, AttachFace.FLOOR)
                .setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<VideoCableConnectorBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACE, FACING);
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        Direction normal = getConnectedDirection(state);
        return canSupportCenter(level, pos.relative(normal.getOpposite()), normal);
    }


    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (getConnectedDirection(state)) {
            case UP -> SHAPE_UP;
            case DOWN -> SHAPE_DOWN;
            case NORTH -> SHAPE_NORTH;
            case SOUTH -> SHAPE_SOUTH;
            case WEST -> SHAPE_WEST;
            case EAST -> SHAPE_EAST;
        };
    }

    public static Direction getFacing(BlockState state) {
        return getConnectedDirection(state);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if ((!state.is(newState.getBlock())) && level.getBlockEntity(pos) instanceof VideoCableConnectorBlockEntity be) {
            VideoCableConnectorBlockEntity other = be.getPairedSpring();
            if (other != null) {
                other.setPartnerPos(null, null);
                //other.setChanged();
                popResource(level, pos, VistaAero.VIDEO_CABLE.get().getDefaultInstance());
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new VideoCableConnectorBlockEntity(pos, state);
    }
}
