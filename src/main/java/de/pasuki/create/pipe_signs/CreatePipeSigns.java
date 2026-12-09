package de.pasuki.create.pipe_signs;

import com.simibubi.create.content.decoration.bracket.BracketedBlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BlockEntityTypeAddBlocksEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(CreatePipeSigns.MOD_ID)
public class CreatePipeSigns {
    public static final String MOD_ID = "create_pipe_signs";

    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MOD_ID);
    /** Wood type of the label sign; it only provides the sign texture "entity/signs/label". */
    public static final WoodType LABEL_WOOD = WoodType.register(new WoodType(MOD_ID + ":label", BlockSetType.IRON));

    public static final DeferredBlock<PipeLabelBlock> PIPE_LABEL = BLOCKS.register("pipe_label",
            () -> new PipeLabelBlock(LABEL_WOOD, BlockBehaviour.Properties.of().noCollission().noOcclusion()
                    .strength(0.5F).sound(SoundType.COPPER)));
    public static final DeferredItem<PipeLabelItem> PIPE_LABEL_ITEM = ITEMS.register("pipe_label",
            () -> new PipeLabelItem(PIPE_LABEL.get(), new Item.Properties()));

    public static final DeferredBlock<PipeSignBlock> PIPE_SIGN = BLOCKS.register("pipe_sign",
            () -> new PipeSignBlock(BlockBehaviour.Properties.of().noOcclusion().noCollission()
                    .strength(0.5F).sound(SoundType.COPPER)));
    public static final DeferredItem<PipeSignItem> PIPE_SIGN_ITEM = ITEMS.register("pipe_sign",
            () -> new PipeSignItem(PIPE_SIGN.get(), new Item.Properties()));

    public CreatePipeSigns(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        modEventBus.addListener(this::addToCreativeTab);
        modEventBus.addListener((BlockEntityTypeAddBlocksEvent e) -> e.modify(BlockEntityType.SIGN, PIPE_LABEL.get()));
        NeoForge.EVENT_BUS.addListener(this::onRightClickBlock);
        if (Boolean.getBoolean("pipesigns.selftest"))
            NeoForge.EVENT_BUS.register(new SelfTest());
    }

    private void addToCreativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS)
        {
            event.accept(PIPE_SIGN_ITEM);
            event.accept(PIPE_LABEL_ITEM);
        }
    }

    /** Right-clicking a pipe sign with a dye colours it. */
    @SubscribeEvent
    public void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        ItemStack stack = event.getItemStack();
        if (!(stack.getItem() instanceof DyeItem dye))
            return;
        Level level = event.getLevel();
        BlockPos pos = event.getPos();
        BracketedBlockEntityBehaviour bracket = BlockEntityBehaviour.get(level, pos, BracketedBlockEntityBehaviour.TYPE);
        if (bracket == null || !bracket.isBracketPresent())
            return;
        BlockState sign = bracket.getBracket();
        if (sign.getBlock() != PIPE_SIGN.get() || sign.getValue(PipeSignBlock.COLOR) == dye.getDyeColor())
            return;
        if (!level.isClientSide) {
            bracket.applyBracket(sign.setValue(PipeSignBlock.COLOR, dye.getDyeColor()));
            if (!event.getEntity().isCreative())
                stack.shrink(1);
        }
        event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
        event.setCanceled(true);
    }
}
