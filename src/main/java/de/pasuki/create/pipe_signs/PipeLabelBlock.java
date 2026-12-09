package de.pasuki.create.pipe_signs;

import com.simibubi.create.content.fluids.FluidPropagator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.WoodType;

/**
 * A vanilla-style wall sign (so text, dyes, glow ink and the editing screen all work) that hangs
 * next to a straight fluid pipe instead of on a solid wall. Its block model adds two small pegs
 * that reach across the gap to the pipe.
 */
public class PipeLabelBlock extends WallSignBlock {
    public PipeLabelBlock(WoodType type, Properties properties) {
        super(type, properties);
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        Direction facing = state.getValue(FACING);
        BlockState pipe = level.getBlockState(pos.relative(facing.getOpposite()));
        Direction.Axis axis = FluidPropagator.getStraightPipeAxis(pipe);
        return axis != null && axis != facing.getAxis();
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }
}
