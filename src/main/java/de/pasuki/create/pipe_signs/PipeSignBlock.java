package de.pasuki.create.pipe_signs;

import com.simibubi.create.content.decoration.bracket.BracketBlock;
import net.minecraft.core.Direction;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

import java.util.Optional;

/**
 * A flow-arrow plate that sits on a straight fluid pipe. It is a Create bracket, so the pipe's
 * BracketedBlockEntityBehaviour stores and renders it; it never exists as a block in the world.
 * <p>
 * FACING is the pipe side the plate sits on. AXIS_ALONG_FIRST_COORDINATE says which of the two
 * remaining axes the pipe runs along (first = the earlier one of X, Y, Z). The arrow points towards
 * the positive direction of the pipe axis unless REVERSED is set. SYMBOL is 0 (none), 1-10 = 0-9, 11-36 = A-Z.

 */
public class PipeSignBlock extends BracketBlock {
    public static final int SYMBOLS = 37;
    public static final BooleanProperty REVERSED = BooleanProperty.create("reversed");
    public static final EnumProperty<DyeColor> COLOR = EnumProperty.create("color", DyeColor.class);
    public static final IntegerProperty SYMBOL = IntegerProperty.create("symbol", 0, SYMBOLS - 1);

    public PipeSignBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(REVERSED, false).setValue(COLOR, DyeColor.WHITE).setValue(SYMBOL, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(REVERSED, COLOR, SYMBOL);
    }

    /** The axis the pipe runs along, derived from FACING and AXIS_ALONG_FIRST_COORDINATE. */
    public static Direction.Axis pipeAxis(BlockState state) {
        Direction.Axis face = state.getValue(FACING).getAxis();
        boolean first = state.getValue(AXIS_ALONG_FIRST_COORDINATE);
        return switch (face) {
            case X -> first ? Direction.Axis.Y : Direction.Axis.Z;
            case Y, Z -> first ? Direction.Axis.X : (face == Direction.Axis.Y ? Direction.Axis.Z : Direction.Axis.Y);
        };
    }

    public BlockState stateFor(Direction face, Direction.Axis pipeAxis, boolean reversed, DyeColor color, int symbol) {
        boolean first = switch (face.getAxis()) {
            case X -> pipeAxis == Direction.Axis.Y;
            case Y, Z -> pipeAxis == Direction.Axis.X;
        };
        return defaultBlockState().setValue(FACING, face).setValue(AXIS_ALONG_FIRST_COORDINATE, first)
                .setValue(REVERSED, reversed).setValue(COLOR, color).setValue(SYMBOL, symbol);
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
