package de.pasuki.create.pipe_signs;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.decoration.bracket.BracketedBlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

/**
 * The sign models use tint index 0. Create draws a bracket's quads as part of the pipe, so the
 * pipe's colour handler decides the tint: take the colour from the sign stored in the pipe.
 */
@EventBusSubscriber(modid = CreatePipeSigns.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class PipeSignsClient {
    @SubscribeEvent
    public static void registerBlockColors(RegisterColorHandlersEvent.Block event) {
        event.register((state, level, pos, tintIndex) -> {
            if (tintIndex != 0 || level == null || pos == null)
                return -1;
            BracketedBlockEntityBehaviour bracket = BlockEntityBehaviour.get(level, pos, BracketedBlockEntityBehaviour.TYPE);
            if (bracket == null || !bracket.isBracketPresent())
                return -1;
            BlockState sign = bracket.getBracket();
            if (sign.getBlock() != CreatePipeSigns.PIPE_SIGN.get())
                return -1;
            return sign.getValue(PipeSignBlock.COLOR).getTextureDiffuseColor();
        }, AllBlocks.FLUID_PIPE.get(), AllBlocks.GLASS_FLUID_PIPE.get());
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(CreatePipeSigns.PIPE_LABEL_ENTITY.get(), PipeLabelRenderer::new);
    }
}
