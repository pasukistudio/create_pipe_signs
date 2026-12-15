package de.pasuki.create.pipe_signs;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** A plain sign block entity of its own type, so the label can have its own renderer. */
public class PipeLabelBlockEntity extends SignBlockEntity {
    public PipeLabelBlockEntity(BlockPos pos, BlockState state) {
        super(CreatePipeSigns.PIPE_LABEL_ENTITY.get(), pos, state);
    }

    /** Only the front is drawn (the back lies against the pipe), so every player edits the front. */
    @Override
    public boolean isFacingFrontText(Player player) {
        return true;
    }
}
