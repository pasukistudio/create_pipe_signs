package de.pasuki.create.pipe_signs;

import com.simibubi.create.content.decoration.bracket.BracketedBlockEntityBehaviour;
import com.simibubi.create.content.fluids.FluidPropagator;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public class PipeSignItem extends BlockItem {
    public PipeSignItem(PipeSignBlock block, Properties properties) {
        super(block, properties);
    }

    @Override
    public PipeSignBlock getBlock() {
        return (PipeSignBlock) super.getBlock();
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Player player = context.getPlayer();
        BlockState pipe = level.getBlockState(pos);
        ItemStack held = context.getItemInHand();

        Direction.Axis axis = FluidPropagator.getStraightPipeAxis(pipe);
        BracketedBlockEntityBehaviour bracket = BlockEntityBehaviour.get(level, pos, BracketedBlockEntityBehaviour.TYPE);
        if (axis == null || bracket == null)
            return InteractionResult.PASS;

        if (bracket.isBracketPresent())
            return InteractionResult.PASS;
        if (!bracket.canHaveBracket())
            return InteractionResult.PASS;

        // Clicked along the pipe: put the sign on the side the player is looking at instead.
        Direction face = context.getClickedFace();
        if (face.getAxis() == axis) {
            face = null;
            if (player != null) {
                for (Direction d : Direction.orderedByNearest(player)) {
                    if (d.getAxis() != axis) {
                        face = d.getOpposite();
                        break;
                    }
                }
            }
            if (face == null)
                return InteractionResult.PASS;
        }

        // A label already covers that side of the pipe.
        BlockState there = level.getBlockState(pos.relative(face));
        if (there.getBlock() instanceof PipeLabelBlock && there.getValue(PipeLabelBlock.FACING) == face)
            return InteractionResult.PASS;

        // The arrow points the way the player is looking along the pipe.
        Vec3 look = player != null ? player.getLookAngle() : Vec3.ZERO;
        boolean reversed = look.get(axis) < 0;

        if (level.isClientSide)
            return InteractionResult.SUCCESS;

        BlockState sign = getBlock().stateFor(face, axis, reversed, DyeColor.WHITE).setValue(PipeSignBlock.STACKED, PipeLinks.hasLabel(level, pos));
        bracket.applyBracket(sign);
        level.playSound(null, pos, sign.getSoundType().getPlaceSound(), SoundSource.BLOCKS, 0.75F, 1.0F);
        if (player == null || !player.isCreative())
            held.shrink(1);
        return InteractionResult.SUCCESS;
    }
}
