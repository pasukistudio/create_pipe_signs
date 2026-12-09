package de.pasuki.create.pipe_signs;

import com.mojang.logging.LogUtils;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.decoration.bracket.BracketedBlockEntityBehaviour;
import com.simibubi.create.content.fluids.pipes.FluidPipeBlock;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.bus.api.SubscribeEvent;
import org.slf4j.Logger;

/** Temporary prototype check: only active with -Dpipesigns.selftest=true. */
public class SelfTest {
    private static final Logger LOG = LogUtils.getLogger();

    @SubscribeEvent
    public void onStarted(ServerStartedEvent event) {
        ServerLevel level = event.getServer().overworld();
        BlockPos pos = new BlockPos(0, 120, 0);
        level.getChunkAt(pos);
        BlockState straightX = AllBlocks.FLUID_PIPE.get().defaultBlockState();
        for (Direction d : Direction.values())
            straightX = straightX.setValue(FluidPipeBlock.PROPERTY_BY_DIRECTION.get(d), d.getAxis() == Direction.Axis.X);
        level.setBlock(pos, straightX, 3);
        var player = FakePlayerFactory.getMinecraft(level);
        player.setPos(pos.getX() + 0.5, pos.getY() + 3, pos.getZ() + 0.5);
        for (int run = 0; run < 3; run++) {
            // run 0: looking +x, click top; run 1: looking -x, click north; run 2: click along pipe
            level.setBlock(pos, straightX, 3);
            Direction click = run == 0 ? Direction.UP : run == 1 ? Direction.NORTH : Direction.EAST;
            float yaw = run == 1 ? 90f : -90f; // yaw -90 = looking east (+x), 90 = looking west (-x)
            player.setYRot(yaw);
            player.setXRot(0);
            ItemStack stack = new ItemStack(CreatePipeSigns.PIPE_SIGN_ITEM.get(), 4);
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);
            BracketedBlockEntityBehaviour b0 = BlockEntityBehaviour.get(level, pos, BracketedBlockEntityBehaviour.TYPE);
            LOG.info("SELFTEST gates: state={} axis={} behaviour={} canHave={} present={}", level.getBlockState(pos), com.simibubi.create.content.fluids.FluidPropagator.getStraightPipeAxis(level.getBlockState(pos)), b0 != null, b0 != null && b0.canHaveBracket(), b0 != null && b0.isBracketPresent());
            var hit = new BlockHitResult(Vec3.atCenterOf(pos), click, pos, false);
            InteractionResult r = stack.useOn(new UseOnContext(level, player, InteractionHand.MAIN_HAND, stack, hit));
            BracketedBlockEntityBehaviour b = BlockEntityBehaviour.get(level, pos, BracketedBlockEntityBehaviour.TYPE);
            LOG.info("SELFTEST run {} click {} -> result {} bracket={} stackLeft={}", run, click, r,
                    b == null ? "no-behaviour" : b.getBracket(), stack.getCount());
        }
        LOG.info("SELFTEST done");
        event.getServer().halt(false);
    }
}
