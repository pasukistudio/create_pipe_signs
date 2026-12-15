package de.pasuki.create.pipe_signs;

import com.simibubi.create.content.fluids.FluidPropagator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import org.jetbrains.annotations.Nullable;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.WoodType;

/**
 * A vanilla-style wall sign (so text, dyes, glow ink and the editing screen all work) that hangs
 * next to a straight fluid pipe instead of on a solid wall. Its board is drawn right on the
 * pipe's surface by {@link PipeLabelRenderer}.
 */
public class PipeLabelBlock extends WallSignBlock {
    private final DyeColor color;

    public PipeLabelBlock(WoodType type, Properties properties, DyeColor color) {
        super(type, properties);
        this.color = color;
    }

    public DyeColor getColor() {
        return color;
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

    /** Vanilla wall signs ask their item for the name; ours is a normal BlockItem, which asks the block back. */
    @Override
    public String getDescriptionId() {
        return net.minecraft.Util.makeDescriptionId("block", net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(this));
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
