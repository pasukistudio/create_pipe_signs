package de.pasuki.create.pipe_signs;

import com.mojang.logging.LogUtils;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.decoration.bracket.BracketedBlockEntityBehaviour;
import com.simibubi.create.content.fluids.pipes.FluidPipeBlock;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import org.slf4j.Logger;

import java.util.List;

/** Dev-only automated check of placing, recolouring, breaking and crafting: active with -Dpipesigns.logictest=true. */
public class LogicTest {
    private static final Logger LOG = LogUtils.getLogger();
    private int failures;

    private void check(String name, boolean ok) {
        if (!ok) failures++;
        LOG.info("LOGICTEST {} {}", ok ? "PASS" : "FAIL", name);
    }

    private static BlockState pipe(Direction.Axis axis) {
        BlockState s = AllBlocks.FLUID_PIPE.get().defaultBlockState();
        for (Direction d : Direction.values())
            s = s.setValue(FluidPipeBlock.PROPERTY_BY_DIRECTION.get(d), d.getAxis() == axis);
        return s;
    }

    private static boolean useItem(ServerLevel level, net.minecraft.world.entity.player.Player player, ItemStack stack, BlockPos pos, Direction face) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        var hit = new BlockHitResult(Vec3.atCenterOf(pos), face, pos, false);
        return stack.useOn(new UseOnContext(level, player, InteractionHand.MAIN_HAND, stack, hit)).consumesAction();
    }

    private static PlayerInteractEvent.RightClickBlock rightClick(net.minecraft.world.entity.player.Player player, BlockPos pos, Direction face) {
        var event = new PlayerInteractEvent.RightClickBlock(player, InteractionHand.MAIN_HAND, pos, new BlockHitResult(Vec3.atCenterOf(pos), face, pos, false));
        NeoForge.EVENT_BUS.post(event);
        return event;
    }

    @SubscribeEvent
    public void onStarted(ServerStartedEvent event) {
        try {
            run(event.getServer().overworld());
        } catch (Throwable t) {
            failures++;
            LOG.error("LOGICTEST exception", t);
        }
        LOG.info("LOGICTEST done, failures={}", failures);
        event.getServer().halt(false);
    }

    private void run(ServerLevel level) {
        level.getChunkAt(BlockPos.ZERO);
        var player = FakePlayerFactory.getMinecraft(level);
        player.setPos(0.5, 130, 0.5);
        player.setYRot(-90f); // looking east (+x)
        BlockPos pipePos = new BlockPos(0, 120, 0);
        level.setBlock(pipePos, Blocks.AIR.defaultBlockState(), 3); // the test world is saved: start without leftovers
        BlockPos labelPos = pipePos.south();
        level.setBlock(pipePos, pipe(Direction.Axis.X), 3);

        // --- names (a vanilla wall sign would recurse between block and item here)
        for (DyeColor c : DyeColor.values()) {
            String key = new ItemStack(CreatePipeSigns.PIPE_LABEL_ITEMS.get(c).get()).getDescriptionId();
            if (!key.equals("block.create_pipe_signs." + CreatePipeSigns.labelName(c))) {
                check("label name key " + c, false);
            }
        }
        check("all 16 label items have a usable name key", true);

        // --- label placement
        ItemStack label = new ItemStack(CreatePipeSigns.PIPE_LABEL_ITEMS.get(DyeColor.WHITE).get(), 3);
        check("label placed on the side of a straight pipe", useItem(level, player, label, pipePos, Direction.SOUTH)
                && level.getBlockState(labelPos).getBlock() == CreatePipeSigns.PIPE_LABELS.get(DyeColor.WHITE).get()
                && level.getBlockState(labelPos).getValue(PipeLabelBlock.FACING) == Direction.SOUTH);
        check("label item consumed", label.getCount() == 2);
        check("label has a sign block entity", level.getBlockEntity(labelPos) instanceof SignBlockEntity);

        BlockPos stone = new BlockPos(6, 120, 0);
        level.setBlock(stone, Blocks.STONE.defaultBlockState(), 3);
        useItem(level, player, new ItemStack(CreatePipeSigns.PIPE_LABEL_ITEMS.get(DyeColor.WHITE).get()), stone, Direction.SOUTH);
        check("label not placed against a plain block", level.getBlockState(stone.south()).isAir());

        level.setBlock(new BlockPos(10, 120, 0), pipe(Direction.Axis.Z), 3);
        useItem(level, player, new ItemStack(CreatePipeSigns.PIPE_LABEL_ITEMS.get(DyeColor.WHITE).get()), new BlockPos(10, 120, 0), Direction.SOUTH);
        check("label not placed on the end of a pipe (axis along facing)", level.getBlockState(new BlockPos(10, 120, 1)).isAir());

        // --- recolouring keeps text
        SignBlockEntity sbe = (SignBlockEntity) level.getBlockEntity(labelPos);
        sbe.setText(new SignText().setMessage(0, Component.literal("WATER")), true);
        ItemStack dye = new ItemStack(Items.ORANGE_DYE, 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, dye);
        player.setShiftKeyDown(false);
        var plain = rightClick(player, labelPos, Direction.SOUTH);
        check("dye without sneaking leaves the sign alone (vanilla dyes the text)", !plain.isCanceled()
                && level.getBlockState(labelPos).getBlock() == CreatePipeSigns.PIPE_LABELS.get(DyeColor.WHITE).get() && dye.getCount() == 2);
        player.setShiftKeyDown(true);
        var sneak = rightClick(player, labelPos, Direction.SOUTH);
        BlockState recoloured = level.getBlockState(labelPos);
        check("sneaking + dye recolours the board", sneak.isCanceled()
                && recoloured.getBlock() == CreatePipeSigns.PIPE_LABELS.get(DyeColor.ORANGE).get()
                && recoloured.getValue(PipeLabelBlock.FACING) == Direction.SOUTH);
        check("recolouring keeps the text",
                level.getBlockEntity(labelPos) instanceof SignBlockEntity s2 && s2.getFrontText().getMessage(0, false).getString().equals("WATER"));
        check("recolouring consumed one dye", dye.getCount() == 1);
        player.setShiftKeyDown(false);

        // --- labels on top and below the pipe, like the arrow signs
        for (Direction side : new Direction[]{Direction.UP, Direction.DOWN, Direction.NORTH}) {
            BlockPos at = pipePos.relative(side);
            ItemStack extra = new ItemStack(CreatePipeSigns.PIPE_LABEL_ITEMS.get(DyeColor.WHITE).get(), 1);
            boolean placed = useItem(level, player, extra, pipePos, side);
            BlockState st = level.getBlockState(at);
            check("label placed on the " + side + " side of the pipe", placed
                    && st.getBlock() == CreatePipeSigns.PIPE_LABELS.get(DyeColor.WHITE).get() && st.getValue(PipeLabelBlock.FACING) == side
                    && level.getBlockEntity(at) instanceof SignBlockEntity);
            level.removeBlock(at, false);
        }

        // --- breaking drops the right item, losing the pipe removes the label
        level.destroyBlock(labelPos, true);
        List<ItemEntity> drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(labelPos).inflate(2));
        check("breaking the coloured label drops that label", drops.stream().anyMatch(e ->
                e.getItem().getItem() == CreatePipeSigns.PIPE_LABEL_ITEMS.get(DyeColor.ORANGE).get()));
        useItem(level, player, new ItemStack(CreatePipeSigns.PIPE_LABEL_ITEMS.get(DyeColor.LIME).get()), pipePos, Direction.SOUTH);
        check("label placed again", level.getBlockState(labelPos).getBlock() == CreatePipeSigns.PIPE_LABELS.get(DyeColor.LIME).get());
        level.setBlock(pipePos, Blocks.AIR.defaultBlockState(), 3);
        level.getBlockState(labelPos); // neighbour update has run during setBlock
        check("label falls off when the pipe is removed", level.getBlockState(labelPos).isAir());

        // --- arrow sign
        level.setBlock(pipePos, pipe(Direction.Axis.X), 3);
        ItemStack arrow = new ItemStack(CreatePipeSigns.PIPE_SIGN_ITEM.get(), 2);
        check("arrow sign placed on top of the pipe", useItem(level, player, arrow, pipePos, Direction.UP));
        BracketedBlockEntityBehaviour b = BlockEntityBehaviour.get(level, pipePos, BracketedBlockEntityBehaviour.TYPE);
        BlockState sign = b == null ? null : b.getBracket();
        check("arrow sign stored on the pipe, pointing along +x", sign != null && sign.getBlock() == CreatePipeSigns.PIPE_SIGN.get()
                && sign.getValue(PipeSignBlock.FACING) == Direction.UP && !sign.getValue(PipeSignBlock.REVERSED)
                && PipeSignBlock.pipeAxis(sign) == Direction.Axis.X);
        check("arrow sign item consumed", arrow.getCount() == 1);
        ItemStack red = new ItemStack(Items.RED_DYE, 1);
        player.setItemInHand(InteractionHand.MAIN_HAND, red);
        var arrowDye = rightClick(player, pipePos, Direction.UP);
        check("dye colours the arrow sign", arrowDye.isCanceled() && b.getBracket().getValue(PipeSignBlock.COLOR) == DyeColor.RED && red.getCount() == 0);
        BlockState flipped = b.getBracket().rotate(net.minecraft.world.level.block.Rotation.CLOCKWISE_90);
        check("wrench rotation flips the arrow", flipped.getValue(PipeSignBlock.REVERSED));
        check("a second sign is refused while one is present", !useItem(level, player, new ItemStack(CreatePipeSigns.PIPE_SIGN_ITEM.get()), pipePos, Direction.UP));

        // --- hazard symbols: a second sign in hand switches the picture
        player.setItemInHand(InteractionHand.MAIN_HAND, arrow);
        check("arrow sign shows the arrow at first", b.getBracket().getValue(PipeSignBlock.SYMBOL) == PipeSymbol.ARROW);
        var cyc = rightClick(player, pipePos, Direction.UP);
        check("a sign in hand switches to the next symbol", cyc.isCanceled() && b.getBracket().getValue(PipeSignBlock.SYMBOL) == PipeSymbol.RADIOACTIVE);
        check("switching keeps the colour", b.getBracket().getValue(PipeSignBlock.COLOR) == DyeColor.RED);
        check("switching consumes nothing", arrow.getCount() == 1);
        player.setShiftKeyDown(true);
        rightClick(player, pipePos, Direction.UP);
        rightClick(player, pipePos, Direction.UP);
        player.setShiftKeyDown(false);
        check("sneaking switches backwards (wraps to the last symbol)", b.getBracket().getValue(PipeSignBlock.SYMBOL) == PipeSymbol.VOLTAGE);
        for (int i = 0; i < 1; i++) rightClick(player, pipePos, Direction.UP);
        check("and forward again wraps to the arrow", b.getBracket().getValue(PipeSignBlock.SYMBOL) == PipeSymbol.ARROW);
        for (PipeSymbol sym : PipeSymbol.values())
            check("symbol name key " + sym, sym.translationKey().startsWith("symbol."));

        // --- arrow and label on the same pipe form one unit
        check("arrow alone is not stacked", !b.getBracket().getValue(PipeSignBlock.STACKED));
        BlockPos sideLabel = pipePos.south();
        check("label on the same pipe placed", useItem(level, player, new ItemStack(CreatePipeSigns.PIPE_LABEL_ITEMS.get(DyeColor.CYAN).get()), pipePos, Direction.SOUTH));
        check("the arrow becomes a plate on the label's ring", b.getBracket().getValue(PipeSignBlock.STACKED));
        check("label refused where the arrow sits", !useItem(level, player, new ItemStack(CreatePipeSigns.PIPE_LABEL_ITEMS.get(DyeColor.CYAN).get()), pipePos, Direction.UP));
        level.destroyBlock(sideLabel, false);
        check("arrow is back to its own ring after the label is gone", !b.getBracket().getValue(PipeSignBlock.STACKED));

        // --- recipes
        var recipes = level.getServer().getRecipeManager();
        for (String id : List.of("pipe_label", "pipe_sign", "orange_pipe_label_from_dye", "black_pipe_label_from_dye"))
            check("recipe exists: " + id, recipes.byKey(ResourceLocation.fromNamespaceAndPath(CreatePipeSigns.MOD_ID, id)).isPresent());
        var input = CraftingInput.of(2, 1, List.of(new ItemStack(CreatePipeSigns.PIPE_LABEL_ITEMS.get(DyeColor.GREEN).get()), new ItemStack(Items.ORANGE_DYE)));
        var result = recipes.getRecipeFor(RecipeType.CRAFTING, input, level);
        check("any label + orange dye crafts an orange label", result.isPresent()
                && result.get().value().assemble(input, level.registryAccess()).getItem() == CreatePipeSigns.PIPE_LABEL_ITEMS.get(DyeColor.ORANGE).get());
        var plainInput = CraftingInput.of(2, 2, List.of(new ItemStack(Items.PAPER), new ItemStack(Items.IRON_NUGGET), new ItemStack(Items.IRON_NUGGET), new ItemStack(Items.IRON_NUGGET)));
        var plainResult = recipes.getRecipeFor(RecipeType.CRAFTING, plainInput, level);
        check("paper + 3 iron nuggets crafts 2 labels", plainResult.isPresent()
                && plainResult.get().value().assemble(plainInput, level.registryAccess()).getCount() == 2);
    }
}
