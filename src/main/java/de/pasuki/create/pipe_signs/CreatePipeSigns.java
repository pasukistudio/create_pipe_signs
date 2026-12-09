package de.pasuki.create.pipe_signs;

import com.mojang.serialization.Codec;
import com.simibubi.create.content.decoration.bracket.BracketedBlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(CreatePipeSigns.MOD_ID)
public class CreatePipeSigns {
    public static final String MOD_ID = "create_pipe_signs";

    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MOD_ID);
    private static final DeferredRegister<DataComponentType<?>> COMPONENTS =
            DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, MOD_ID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> SYMBOL = COMPONENTS.register("symbol",
            () -> DataComponentType.<Integer>builder()
                    .persistent(Codec.intRange(0, PipeSignBlock.SYMBOLS - 1))
                    .networkSynchronized(ByteBufCodecs.VAR_INT).build());

    public static final DeferredBlock<PipeSignBlock> PIPE_SIGN = BLOCKS.register("pipe_sign",
            () -> new PipeSignBlock(BlockBehaviour.Properties.of().noOcclusion().noCollission()
                    .strength(0.5F).sound(SoundType.COPPER)));
    public static final DeferredItem<PipeSignItem> PIPE_SIGN_ITEM = ITEMS.register("pipe_sign",
            () -> new PipeSignItem(PIPE_SIGN.get(), new Item.Properties()));

    public CreatePipeSigns(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        COMPONENTS.register(modEventBus);
        modEventBus.addListener(this::addToCreativeTab);
        NeoForge.EVENT_BUS.addListener(this::onRightClickBlock);
        if (Boolean.getBoolean("pipesigns.selftest"))
            NeoForge.EVENT_BUS.register(new SelfTest());
    }

    private void addToCreativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS)
            event.accept(PIPE_SIGN_ITEM);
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
