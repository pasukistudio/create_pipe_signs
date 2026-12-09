package de.pasuki.create.pipe_signs;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SignBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public class PipeLabelItem extends BlockItem {
    public PipeLabelItem(PipeLabelBlock block, Properties properties) {
        super(block, properties);
    }

    /** Like vanilla signs: open the text editor right after placing. */
    @Override
    protected boolean updateCustomBlockEntityTag(BlockPos pos, Level level, @Nullable Player player, ItemStack stack, BlockState state) {
        boolean changed = super.updateCustomBlockEntityTag(pos, level, player, stack, state);
        if (!level.isClientSide && !changed && player != null
                && level.getBlockEntity(pos) instanceof SignBlockEntity sign
                && level.getBlockState(pos).getBlock() instanceof SignBlock signBlock) {
            signBlock.openTextEdit(player, sign, true);
        }
        return changed;
    }
}
