package de.pasuki.create.pipe_signs;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.simibubi.create.content.fluids.FluidPropagator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SignBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * A vanilla sign block entity (so text, dyes, glow ink and the editing screen all work) that sits in the
 * cell next to a straight fluid pipe, on any of its four sides (top, bottom, left, right). FACING points
 * away from the pipe. {@link PipeLabelRenderer} draws a paper-thin board with a ring around the pipe.
 */
public class PipeLabelBlock extends SignBlock {
    public static final MapCodec<PipeLabelBlock> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            WoodType.CODEC.fieldOf("wood_type").forGetter(SignBlock::type),
            propertiesCodec(),
            DyeColor.CODEC.fieldOf("color").forGetter(PipeLabelBlock::getColor)).apply(i, PipeLabelBlock::new));
    public static final DirectionProperty FACING = BlockStateProperties.FACING;

    private final DyeColor color;

    public PipeLabelBlock(WoodType type, Properties properties, DyeColor color) {
        super(type, properties);
        this.color = color;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(WATERLOGGED, false));
    }

    @Override
    protected MapCodec<? extends SignBlock> codec() {
        return CODEC;
    }

    public DyeColor getColor() {
        return color;
    }

    /** The slab of the cell that touches the pipe; it is what you point at. On a vertical pipe the board stands upright. */
    private static VoxelShape shape(Direction facing, boolean upright) {
        return switch (facing) {
            case NORTH -> upright ? Block.box(4, 0, 14, 12, 16, 16) : Block.box(0, 4, 14, 16, 12, 16);
            case SOUTH -> upright ? Block.box(4, 0, 0, 12, 16, 2) : Block.box(0, 4, 0, 16, 12, 2);
            case EAST -> upright ? Block.box(0, 0, 4, 2, 16, 12) : Block.box(0, 4, 0, 2, 12, 16);
            case WEST -> upright ? Block.box(14, 0, 4, 16, 16, 12) : Block.box(14, 4, 0, 16, 12, 16);
            case UP -> Block.box(0, 0, 0, 16, 2, 16);
            case DOWN -> Block.box(0, 14, 0, 16, 16, 16);
        };
    }

    private static boolean upright(BlockState state, BlockGetter level, BlockPos pos) {
        Direction facing = state.getValue(FACING);
        return facing.getAxis().isHorizontal()
                && FluidPropagator.getStraightPipeAxis(level.getBlockState(pos.relative(facing.getOpposite()))) == Direction.Axis.Y;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shape(state.getValue(FACING), upright(state, level, pos));
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        Direction facing = state.getValue(FACING);
        BlockState pipe = level.getBlockState(pos.relative(facing.getOpposite()));
        Direction.Axis axis = FluidPropagator.getStraightPipeAxis(pipe);
        if (axis == null || axis == facing.getAxis())
            return false;
        // the arrow sign on the same side of the pipe would overlap the board
        BlockPos pipePos = pos.relative(facing.getOpposite());
        BlockState arrow = PipeLinks.arrowOn(level, pipePos);
        return arrow == null || arrow.getValue(PipeSignBlock.FACING) != facing;
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        PipeLinks.refresh(level, pos.relative(state.getValue(FACING).getOpposite()));
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        super.onRemove(state, level, pos, newState, movedByPiston);
        PipeLinks.refresh(level, pos.relative(state.getValue(FACING).getOpposite()));
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        FluidState fluid = context.getLevel().getFluidState(context.getClickedPos());
        BlockState base = defaultBlockState().setValue(WATERLOGGED, fluid.getType() == Fluids.WATER);
        // the side that was clicked first, otherwise the side the player is looking at
        BlockState state = base.setValue(FACING, context.getClickedFace());
        if (state.canSurvive(context.getLevel(), context.getClickedPos()))
            return state;
        for (Direction d : context.getNearestLookingDirections()) {
            state = base.setValue(FACING, d.getOpposite());
            if (state.canSurvive(context.getLevel(), context.getClickedPos()))
                return state;
        }
        return null;
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbour, LevelAccessor level, BlockPos pos, BlockPos neighbourPos) {
        return direction.getOpposite() == state.getValue(FACING) && !state.canSurvive(level, pos)
                ? net.minecraft.world.level.block.Blocks.AIR.defaultBlockState()
                : super.updateShape(state, direction, neighbour, level, pos, neighbourPos);
    }

    @Override
    public float getYRotationDegrees(BlockState state) {
        Direction facing = state.getValue(FACING);
        return facing.getAxis().isHorizontal() ? facing.toYRot() : 0;
    }

    @Override
    public Vec3 getSignHitboxCenterPosition(BlockState state) {
        return shape(state.getValue(FACING), false).bounds().getCenter();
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
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, WATERLOGGED);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    /** Vanilla signs ask their item for the name; ours is a normal BlockItem, which asks the block back. */
    @Override
    public String getDescriptionId() {
        return net.minecraft.Util.makeDescriptionId("block", BuiltInRegistries.BLOCK.getKey(this));
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PipeLabelBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, CreatePipeSigns.PIPE_LABEL_ENTITY.get(), SignBlockEntity::tick);
    }
}
