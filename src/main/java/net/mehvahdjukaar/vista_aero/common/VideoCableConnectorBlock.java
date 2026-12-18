package net.mehvahdjukaar.vista_aero.common;

import com.mojang.serialization.MapCodec;
import dev.ryanhcode.sable.api.block.BlockSubLevelAssemblyListener;
import net.mehvahdjukaar.moonlight.api.util.Utils;
import net.mehvahdjukaar.moonlight.api.util.math.MthUtils;
import net.mehvahdjukaar.vista.common.cable.CableNetwork;
import net.mehvahdjukaar.vista.common.cable.ICableNode;
import net.mehvahdjukaar.vista_aero.VistaAero;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.FaceAttachedHorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.List;

public class VideoCableConnectorBlock extends FaceAttachedHorizontalDirectionalBlock implements EntityBlock, ICableNode, BlockSubLevelAssemblyListener {

    public static final MapCodec<VideoCableConnectorBlock> CODEC = simpleCodec(VideoCableConnectorBlock::new);

    private static final EnumMap<Direction, VoxelShape> SHAPES = MthUtils.getAllRotatedVoxelShapes(
            Block.box(4, 4, 11, 12, 12, 16));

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
        return SHAPES.get(getConnectedDirection(state));
    }

    public static Direction getFacing(BlockState state) {
        return getConnectedDirection(state);
    }

    @Override
    public void addConnectedPositions(Level level, BlockPos pos, BlockState state, List<BlockPos> out) {
        for (Direction dir : Direction.values()) {
            out.add(pos.relative(dir));
        }
        if (level.getBlockEntity(pos) instanceof VideoCableConnectorBlockEntity be) {
            for (int i = 0; i < 2; i++) {
                BlockPos link = be.getLink(i);
                if (link != null) out.add(link);
            }
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if ((!state.is(newState.getBlock())) && level.getBlockEntity(pos) instanceof VideoCableConnectorBlockEntity be && !be.assembling) {
            int cut = be.unlinkAll();
            if (cut > 0) {
                popResource(level, pos, new ItemStack(VistaAero.VIDEO_CABLE.get(), cut));
            }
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
        return Utils.getTicker(type, VistaAero.VIDEO_CABLE_CONNECTOR_TILE.get(), VideoCableConnectorBlockEntity::tick);
    }

    @Override
    public void beforeMove(final ServerLevel originLevel, final ServerLevel newLevel, final BlockState newState, final BlockPos oldPos, final BlockPos newPos) {
        if (newLevel.getBlockEntity(oldPos) instanceof final VideoCableConnectorBlockEntity cable) {
            cable.assembling = true;
        }
    }

    @Override
    public void afterMove(final ServerLevel oldLevel, final ServerLevel newLevel, final BlockState state, final BlockPos oldPos, final BlockPos newPos) {
        if (newLevel.getBlockEntity(newPos) instanceof final VideoCableConnectorBlockEntity cable) {
            for (int i = 0; i < 2; i++) {
                BlockPos l = cable.getLink(i);
                if (l != null && newLevel.getBlockEntity(l) instanceof VideoCableConnectorBlockEntity partner) {
                    partner.setPartnerPos(oldPos, newPos);
                }
            }
            CableNetwork.markChanged(newLevel, newPos);
        }
    }


}
