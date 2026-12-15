package de.pasuki.create.pipe_signs;

import com.simibubi.create.content.decoration.bracket.BracketedBlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Keeps an arrow sign and the labels on the same pipe together as one unit. */
public final class PipeLinks {
    private PipeLinks() {
    }

    /** Is there a label next to this pipe, wrapped around it (on any side)? */
    public static boolean hasLabel(BlockGetter level, BlockPos pipePos) {
        for (Direction d : Direction.values()) {
            BlockState s = level.getBlockState(pipePos.relative(d));
            if (s.getBlock() instanceof PipeLabelBlock && s.getValue(PipeLabelBlock.FACING) == d)
                return true;
        }
        return false;
    }

    /** The arrow sign on this pipe, or null. */
    public static BlockState arrowOn(BlockGetter level, BlockPos pipePos) {
        BracketedBlockEntityBehaviour bracket = BlockEntityBehaviour.get(level, pipePos, BracketedBlockEntityBehaviour.TYPE);
        if (bracket == null || !bracket.isBracketPresent())
            return null;
        BlockState state = bracket.getBracket();
        return state.getBlock() instanceof PipeSignBlock ? state : null;
    }

    /** With a label on the pipe the arrow only adds its plate on top of the label's ring. */
    public static void refresh(Level level, BlockPos pipePos) {
        if (level.isClientSide)
            return;
        BlockState arrow = arrowOn(level, pipePos);
        boolean stacked = hasLabel(level, pipePos);
        if (arrow == null || arrow.getValue(PipeSignBlock.STACKED) == stacked)
            return;
        BracketedBlockEntityBehaviour bracket = BlockEntityBehaviour.get(level, pipePos, BracketedBlockEntityBehaviour.TYPE);
        bracket.applyBracket(arrow.setValue(PipeSignBlock.STACKED, stacked));
    }
}
