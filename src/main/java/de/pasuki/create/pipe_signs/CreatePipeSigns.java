package de.pasuki.create.pipe_signs;

import com.simibubi.create.content.decoration.bracket.BracketedBlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import java.util.EnumMap;
import java.util.Map;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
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
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MOD_ID);
    /** Registry name of the label in a colour: white keeps the plain name. */
    public static String labelName(DyeColor color) {
        return color == DyeColor.WHITE ? "pipe_label" : color.getName() + "_pipe_label";
    }

    /** One wood type per colour; it only provides the sign board texture "entity/signs/label_<colour>". */
    public static final Map<DyeColor, WoodType> LABEL_WOODS = new EnumMap<>(DyeColor.class);
    public static final Map<DyeColor, DeferredBlock<PipeLabelBlock>> PIPE_LABELS = new EnumMap<>(DyeColor.class);
    public static final Map<DyeColor, DeferredItem<PipeLabelItem>> PIPE_LABEL_ITEMS = new EnumMap<>(DyeColor.class);

    static {
        for (DyeColor color : DyeColor.values()) {
            WoodType wood = WoodType.register(new WoodType(MOD_ID + ":label_" + color.getName(), BlockSetType.IRON));
            LABEL_WOODS.put(color, wood);
            DeferredBlock<PipeLabelBlock> block = BLOCKS.register(labelName(color),
                    () -> new PipeLabelBlock(wood, BlockBehaviour.Properties.of().noCollission().noOcclusion()
                            .strength(0.5F).sound(SoundType.COPPER), color));
            PIPE_LABELS.put(color, block);
            PIPE_LABEL_ITEMS.put(color, ITEMS.register(labelName(color),
                    () -> new PipeLabelItem(block.get(), new Item.Properties())));
        }
    }

    public static final java.util.function.Supplier<BlockEntityType<PipeLabelBlockEntity>> PIPE_LABEL_ENTITY = BLOCK_ENTITIES.register("pipe_label",
            () -> BlockEntityType.Builder.of(PipeLabelBlockEntity::new,
                    PIPE_LABELS.values().stream().map(DeferredBlock::get).toArray(Block[]::new)).build(null));

    public static final DeferredBlock<PipeSignBlock> PIPE_SIGN = BLOCKS.register("pipe_sign",
            () -> new PipeSignBlock(BlockBehaviour.Properties.of().noOcclusion().noCollission()
                    .strength(0.5F).sound(SoundType.COPPER)));
    public static final DeferredItem<PipeSignItem> PIPE_SIGN_ITEM = ITEMS.register("pipe_sign",
            () -> new PipeSignItem(PIPE_SIGN.get(), new Item.Properties()));

    /** Our own creative tab: the arrow sign first, then the labels in all 16 colours. */
    public static final java.util.function.Supplier<CreativeModeTab> TAB = TABS.register("pipe_signs",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup." + MOD_ID))
                    .icon(() -> new ItemStack(PIPE_SIGN_ITEM.get()))
                    .displayItems((params, output) -> {
                        output.accept(PIPE_SIGN_ITEM.get());
                        PIPE_LABEL_ITEMS.values().forEach(i -> output.accept(i.get()));
                    })
                    .build());

    public CreatePipeSigns(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        BLOCK_ENTITIES.register(modEventBus);
        TABS.register(modEventBus);
        NeoForge.EVENT_BUS.addListener(this::onRightClickBlock);
        registerDevHelper("pipesigns.logictest", "LogicTest");
        registerDevHelper("pipesigns.selftest", "SelfTest");
    }

    /**
     * Right-clicking an arrow sign with a dye colours it. Sneaking with a dye on a pipe label
     * changes the colour of its board (without sneaking, vanilla dyes the text).
     */
    @SubscribeEvent
    public void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        ItemStack stack = event.getItemStack();
        if (stack.getItem() instanceof PipeSignItem) {
            cycleSymbol(event);
            return;
        }
        if (!(stack.getItem() instanceof DyeItem dye))
            return;
        Level level = event.getLevel();
        BlockPos pos = event.getPos();
        BlockState clicked = level.getBlockState(pos);
        if (clicked.getBlock() instanceof PipeLabelBlock label) {
            if (!event.getEntity().isShiftKeyDown() || label.getColor() == dye.getDyeColor())
                return;
            if (!level.isClientSide && level.getBlockEntity(pos) instanceof SignBlockEntity old) {
                SignText front = old.getFrontText(), back = old.getBackText();
                boolean waxed = old.isWaxed();
                BlockState next = PIPE_LABELS.get(dye.getDyeColor()).get().defaultBlockState()
                        .setValue(PipeLabelBlock.FACING, clicked.getValue(PipeLabelBlock.FACING))
                        .setValue(PipeLabelBlock.WATERLOGGED, clicked.getValue(PipeLabelBlock.WATERLOGGED));
                level.setBlock(pos, next, 3);
                if (level.getBlockEntity(pos) instanceof SignBlockEntity fresh) {
                    fresh.setText(front, true);
                    fresh.setText(back, false);
                    fresh.setWaxed(waxed);
                }
                if (!event.getEntity().isCreative())
                    stack.shrink(1);
            }
            event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
            event.setCanceled(true);
            return;
        }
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

    /** Right-clicking a placed arrow sign with another sign switches its picture (sneak: backwards). */
    private void cycleSymbol(PlayerInteractEvent.RightClickBlock event) {
        Level level = event.getLevel();
        BracketedBlockEntityBehaviour bracket = BlockEntityBehaviour.get(level, event.getPos(), BracketedBlockEntityBehaviour.TYPE);
        if (bracket == null || !bracket.isBracketPresent() || bracket.getBracket().getBlock() != PIPE_SIGN.get())
            return;
        if (!level.isClientSide) {
            BlockState sign = bracket.getBracket();
            PipeSymbol next = sign.getValue(PipeSignBlock.SYMBOL).next(event.getEntity().isShiftKeyDown());
            bracket.applyBracket(sign.setValue(PipeSignBlock.SYMBOL, next));
            event.getEntity().displayClientMessage(Component.translatable(next.translationKey()), true);
        }
        event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
        event.setCanceled(true);
    }

    /** Dev-only helpers (automated checks, screenshot scene); they are left out of the release jar. */
    private static void registerDevHelper(String property, String className) {
        if (!Boolean.getBoolean(property))
            return;
        try {
            NeoForge.EVENT_BUS.register(Class.forName(CreatePipeSigns.class.getPackageName() + "." + className)
                    .getDeclaredConstructor().newInstance());
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Dev helper " + className + " is not available", e);
        }
    }
}
