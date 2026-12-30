package net.mehvahdjukaar.vista_aero.common.cable;

import com.mojang.serialization.MapCodec;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import net.mehvahdjukaar.moonlight.api.block.IRotatable;
import net.mehvahdjukaar.moonlight.api.util.Utils;
import net.mehvahdjukaar.moonlight.api.util.math.MthUtils;
import net.mehvahdjukaar.vista.common.cable.CableNetwork;
import net.mehvahdjukaar.vista.common.cable.ICableSupport;
import net.mehvahdjukaar.vista_aero.VistaAero;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.List;
import java.util.Optional;

public class VideoCableConnectorBlock extends DirectionalBlock implements ICablePlugBlock, ICableSupport, IRotatable, IWrenchable {

    public static final MapCodec<VideoCableConnectorBlock> CODEC = simpleCodec(VideoCableConnectorBlock::new);
    public static final BooleanProperty TWISTED = BooleanProperty.create("twisted");

    private static final EnumMap<Direction, VoxelShape> SHAPES = MthUtils.getAllRotatedVoxelShapes(
            Block.box(4, 4, 11, 12, 12, 16));

    public VideoCableConnectorBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.UP)
                .setValue(TWISTED, false));
    }

    @Override
    protected MapCodec<VideoCableConnectorBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, TWISTED);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState blockstate = this.defaultBlockState();
        LevelReader levelreader = context.getLevel();
        BlockPos blockpos = context.getClickedPos();
        Direction[] adirection = context.getNearestLookingDirections();

        for (Direction direction : adirection) {
            Direction face = direction.getOpposite();
            boolean twisted = face.getAxis() == Direction.Axis.Y && context.getHorizontalDirection().getAxis() == Direction.Axis.X;
            //if (face == context.getClickedFace().getOpposite()) continue;
            blockstate = blockstate.setValue(FACING, face).setValue(TWISTED, twisted);
            if (blockstate.canSurvive(levelreader, blockpos)) {
                return blockstate;
            }
        }

        return null;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        Direction n = state.getValue(FACING);
        BlockPos behind = pos.relative(n.getOpposite());
        BlockState support = level.getBlockState(behind);
        if (support.getBlock() instanceof ICableSupport s) {
            return s.canSupportCable(support, n);
        }
        return canSupportCenter(level, behind, n);
    }

    @Override
    public boolean canSupportCable(BlockState state, Direction side) {
        return false;
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (direction == state.getValue(FACING).getOpposite() && !state.canSurvive(level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }

        return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES.get(state.getValue(FACING));
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return rotateAround(state, Direction.UP, rotation);
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    public Optional<BlockState> getRotatedState(BlockState state, LevelAccessor world, BlockPos pos, Rotation rotation, Direction axis, @Nullable Vec3 hit) {
        return Optional.of(rotateAround(state, axis, rotation));
    }

    @Override
    public void onRotated(BlockState newState, BlockState oldState, LevelAccessor world, BlockPos pos, Rotation rotation, Direction axis, @Nullable Vec3 hit) {
        if (!world.isClientSide() && world.getBlockEntity(pos) instanceof CablePlugBlockEntity be) {
            be.snapBrokenCables();
        }
    }

    @Override
    public BlockState getRotatedBlockState(BlockState originalState, Direction targetedFace) {
        return originalState.cycle(TWISTED);
    }

    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        InteractionResult result = IWrenchable.super.onWrenched(state, context);
        Level level = context.getLevel();
        if (!level.isClientSide() && level.getBlockEntity(context.getClickedPos()) instanceof CablePlugBlockEntity be) {
            be.snapBrokenCables();
        }
        return result;
    }

    private static BlockState rotateAround(BlockState state, Direction axis, Rotation rotation) {
        Direction d = turn(state.getValue(FACING), axis, rotation);
        Direction plug = turn(getPlugDir(state), axis, rotation);
        BlockState untwisted = state.setValue(FACING, d).setValue(TWISTED, false);
        return untwisted.setValue(TWISTED, getPlugDir(untwisted).getAxis() != plug.getAxis());
    }

    private static Direction turn(Direction d, Direction axis, Rotation rotation) {
        if (d.getAxis() == axis.getAxis()) return d;
        boolean clockwise = (rotation == Rotation.CLOCKWISE_90) == (axis.getAxisDirection() == Direction.AxisDirection.POSITIVE);
        return switch (rotation) {
            case NONE -> d;
            case CLOCKWISE_180 -> d.getOpposite();
            default -> clockwise ? d.getClockWise(axis.getAxis()) : d.getCounterClockWise(axis.getAxis());
        };
    }

    public static Direction getPlugDir(BlockState state) {
        Direction facing = state.getValue(FACING);
        //boolean twisted = state.getValue(TWISTED) && facing != Direction.UP;
        boolean twisted = state.getValue(TWISTED);
        if (facing.getAxis() == Direction.Axis.Y) return twisted ? Direction.EAST : Direction.NORTH;
        if ((twisted)) {
            return Direction.DOWN;
        } else {
            return facing.getClockWise();
        }
    }

    @Override
    public void addConnectedPositions(Level level, BlockPos pos, BlockState state, List<BlockPos> out) {
        out.add(pos.relative(state.getValue(FACING).getOpposite()));
        if (level.getBlockEntity(pos) instanceof VideoCableConnectorBlockEntity be) {
            for (int i = 0; i < 2; i++) {
                BlockPos link = be.getLink(i);
                if (link != null) {
                    out.add(link);
                }
            }
        }
    }

    @Override
    public boolean canConnectFrom(Level level, BlockPos pos, BlockState state, BlockPos from) {
        if (from.equals(pos.relative(state.getValue(FACING).getOpposite()))) return true;
        return level.getBlockEntity(pos) instanceof VideoCableConnectorBlockEntity be && be.getPlug(from) != -1;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if ((!state.is(newState.getBlock())) && level.getBlockEntity(pos) instanceof VideoCableConnectorBlockEntity be) {
            be.onBlockRemoved();
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
        CableNetwork.markChanged(level, pos);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new VideoCableConnectorBlockEntity(pos, state);
    }

    @Override
    public @Nullable <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) {
            return null;
        }
        return Utils.getTicker(type, VistaAero.VIDEO_CABLE_CONNECTOR_TILE.get(), CablePlugBlockEntity::tick);
    }
}
