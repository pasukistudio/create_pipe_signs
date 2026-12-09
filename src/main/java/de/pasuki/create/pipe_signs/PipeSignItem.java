package de.pasuki.create.pipe_signs;

import com.simibubi.create.content.decoration.bracket.BracketedBlockEntityBehaviour;
import com.simibubi.create.content.fluids.FluidPropagator;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class PipeSignItem extends BlockItem {
    public PipeSignItem(PipeSignBlock block, Properties properties) {
        super(block, properties);
    }

    public static int symbolOf(ItemStack stack) {
        return stack.getOrDefault(CreatePipeSigns.SYMBOL.get(), 0);
    }

    public static String symbolName(int symbol) {
        if (symbol <= 0)
            return "-";
        return symbol <= 10 ? String.valueOf(symbol - 1) : String.valueOf((char) ('A' + symbol - 11));
    }

    @Override
    public PipeSignBlock getBlock() {
        return (PipeSignBlock) super.getBlock();
    }

    /** Sneak + right click in the air cycles the symbol stored on the item. */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!player.isShiftKeyDown())
            return InteractionResultHolder.pass(stack);
        if (!level.isClientSide) {
            int next = (symbolOf(stack) + 1) % PipeSignBlock.SYMBOLS;
            stack.set(CreatePipeSigns.SYMBOL.get(), next);
            player.displayClientMessage(Component.translatable("message.create_pipe_signs.symbol", symbolName(next)), true);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.create_pipe_signs.symbol", symbolName(symbolOf(stack))).withStyle(net.minecraft.ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.create_pipe_signs.how_to").withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Player player = context.getPlayer();
        BlockState pipe = level.getBlockState(pos);
        ItemStack held = context.getItemInHand();
        int symbol = symbolOf(held);

        Direction.Axis axis = FluidPropagator.getStraightPipeAxis(pipe);
        BracketedBlockEntityBehaviour bracket = BlockEntityBehaviour.get(level, pos, BracketedBlockEntityBehaviour.TYPE);
        if (axis == null || bracket == null)
            return InteractionResult.PASS;

        // Already one of our signs: take over the symbol of the held item.
        if (bracket.isBracketPresent()) {
            BlockState existing = bracket.getBracket();
            if (existing.getBlock() != getBlock() || existing.getValue(PipeSignBlock.SYMBOL) == symbol)
                return InteractionResult.PASS;
            if (!level.isClientSide)
                bracket.applyBracket(existing.setValue(PipeSignBlock.SYMBOL, symbol));
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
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

        // The arrow points the way the player is looking along the pipe.
        Vec3 look = player != null ? player.getLookAngle() : Vec3.ZERO;
        boolean reversed = look.get(axis) < 0;

        if (level.isClientSide)
            return InteractionResult.SUCCESS;

        BlockState sign = getBlock().stateFor(face, axis, reversed, DyeColor.WHITE, symbol);
        bracket.applyBracket(sign);
        level.playSound(null, pos, sign.getSoundType().getPlaceSound(), SoundSource.BLOCKS, 0.75F, 1.0F);
        if (player == null || !player.isCreative())
            held.shrink(1);
        return InteractionResult.SUCCESS;
    }
}
