package net.mehvahdjukaar.vista_aero.common.cable;

import com.mojang.serialization.MapCodec;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import net.mehvahdjukaar.moonlight.api.util.Utils;
import net.mehvahdjukaar.moonlight.api.util.math.MthUtils;
import net.mehvahdjukaar.vista.common.cable.CableNetwork;
import net.mehvahdjukaar.vista_aero.VistaAero;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DiodeBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class VideoSwitchBlock extends DiodeBlock implements ICablePlugBlock, IWrenchable {


    public static final MapCodec<VideoSwitchBlock> CODEC = simpleCodec(VideoSwitchBlock::new);
    public static final BooleanProperty INVERTED = BlockStateProperties.INVERTED;


    //facing north
    private static final VoxelShape SHAPE = Shapes.or(Block.box(0, 0, 0, 16, 2, 16),
            Block.box(5, 2, 13, 11, 5, 16),
            Block.box(0, 2, 5, 3, 5, 11),
            Block.box(13, 2, 5, 16, 5, 11));

    public VideoSwitchBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(POWERED, false)
                .setValue(INVERTED, false));
    }

    @Override
    protected MapCodec<VideoSwitchBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, POWERED, INVERTED);
    }

    @Override
    public BlockState getRotatedBlockState(BlockState originalState, Direction targetedFace) {
        return originalState.cycle(INVERTED);
    }


    @Override
    protected int getDelay(BlockState state) {
        return 2;
    }

    @Override
    protected int getOutputSignal(BlockGetter level, BlockPos pos, BlockState state) {
        return 0;
    }


    @Override
    public boolean canConnectRedstone(BlockState state, BlockGetter level, BlockPos pos, @Nullable Direction side) {
        return side == state.getValue(FACING).getOpposite();
    }


    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return MthUtils.rotateVoxelShape(SHAPE, state.getValue(FACING));
    }

    public boolean isRouted(BlockState state, Direction side) {
        Direction front = state.getValue(FACING).getOpposite();

        if (side == front) return true;
        boolean flipped = state.getValue(POWERED) != state.getValue(INVERTED);
        return side == (flipped ? front.getClockWise() : front.getCounterClockWise());
    }

    @Override
    public void addConnectedPositions(Level level, BlockPos pos, BlockState state, List<BlockPos> out) {
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            if (this.isRouted(state, dir)) {
                out.add(pos.relative(dir));
            }
        }
        if (level.getBlockEntity(pos) instanceof VideoSwitchBlockEntity be) {
            for (int i = 0; i < be.getPlugCount(); i++) {
                BlockPos link = be.getLink(i);
                if (link != null && this.isRouted(state, be.getPlugSide(i))) {
                    out.add(link);
                }
            }
        }
    }

    @Override
    public boolean canConnectFrom(Level level, BlockPos pos, BlockState state, BlockPos from) {
        if (level.getBlockEntity(pos) instanceof VideoSwitchBlockEntity be) {
            int plug = be.getPlug(from);
            if (plug != -1) {
                return this.isRouted(state, be.getPlugSide(plug));
            }
        }
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            if (pos.relative(dir).equals(from)) {
                return this.isRouted(state, dir);
            }
        }
        return false;
    }

    //also runs when it flips
    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        CableNetwork.markChanged(level, pos);
        //far ends are too far to notice on their own
        if (level.getBlockEntity(pos) instanceof VideoSwitchBlockEntity be) {
            for (int i = 0; i < be.getPlugCount(); i++) {
                BlockPos link = be.getLink(i);
                if (link != null) {
                    CableNetwork.markChanged(level, link);
                }
            }
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof VideoSwitchBlockEntity be) {
            be.onBlockRemoved();
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
        CableNetwork.markChanged(level, pos);
    }


    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new VideoSwitchBlockEntity(pos, state);
    }

    @Override
    public @Nullable <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) return null;
        return Utils.getTicker(type, VistaAero.VIDEO_SWITCH_TILE.get(), CablePlugBlockEntity::tick);
    }
}
