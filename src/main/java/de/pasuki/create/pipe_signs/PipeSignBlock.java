package de.pasuki.create.pipe_signs;

import com.simibubi.create.content.decoration.bracket.BracketBlock;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;

import java.util.Optional;

/**
 * A flow-arrow plate that sits on a straight fluid pipe. It is a Create bracket, so the pipe's
 * BracketedBlockEntityBehaviour stores and renders it; it never exists as a block in the world.
 * The arrow points towards the positive direction of the pipe axis unless REVERSED is set.
 */
public class PipeSignBlock extends BracketBlock {
    public static final BooleanProperty REVERSED = BooleanProperty.create("reversed");
    public static final EnumProperty<Direction.Axis> PIPE_AXIS = EnumProperty.create("pipe_axis", Direction.Axis.class);

    public PipeSignBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(REVERSED, false).setValue(PIPE_AXIS, Direction.Axis.Z));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<net.minecraft.world.level.block.Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(REVERSED, PIPE_AXIS);
    }

    @Override
    public Optional<BlockState> getSuitableBracket(BlockState pipeState, Direction direction) {
        return Optional.empty(); // placed only by PipeSignItem
    }

    /** Wrench: flip the arrow. */
    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.cycle(REVERSED);
    }
}
