package de.pasuki.create.pipe_signs;


import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;

import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(CreatePipeSigns.MOD_ID)
public class CreatePipeSigns {
    public static final String MOD_ID = "create_pipe_signs";

    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MOD_ID);

    public static final DeferredBlock<PipeSignBlock> PIPE_SIGN = BLOCKS.register("pipe_sign",
            () -> new PipeSignBlock(BlockBehaviour.Properties.of().noOcclusion().noCollission()
                    .strength(0.5F).sound(SoundType.COPPER)));
    public static final DeferredItem<PipeSignItem> PIPE_SIGN_ITEM = ITEMS.register("pipe_sign",
            () -> new PipeSignItem(PIPE_SIGN.get(), new Item.Properties()));

    public CreatePipeSigns(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        modEventBus.addListener(this::addToCreativeTab);
        if (Boolean.getBoolean("pipesigns.selftest"))
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.register(new SelfTest());
    }

    private void addToCreativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS)
            event.accept(PIPE_SIGN_ITEM);
    }
}
