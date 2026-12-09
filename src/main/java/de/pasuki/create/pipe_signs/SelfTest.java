package de.pasuki.create.pipe_signs;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.decoration.bracket.BracketedBlockEntityBehaviour;
import com.simibubi.create.content.fluids.pipes.FluidPipeBlock;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/** Dev-only demo scene for screenshots: active with -Dpipesigns.selftest=true. Not part of releases. */
public class SelfTest {
    public SelfTest() {
        if (FMLEnvironment.dist.isClient())
            NeoForge.EVENT_BUS.register(new SelfTestClient());
    }

    private static BlockState pipe(Direction.Axis axis) {
        BlockState s = AllBlocks.FLUID_PIPE.get().defaultBlockState();
        for (Direction d : Direction.values())
            s = s.setValue(FluidPipeBlock.PROPERTY_BY_DIRECTION.get(d), d.getAxis() == axis);
        return s;
    }

    private static void sign(ServerLevel level, BlockPos pos, Direction face, Direction.Axis axis, boolean rev, DyeColor color, int symbol) {
        BracketedBlockEntityBehaviour b = BlockEntityBehaviour.get(level, pos, BracketedBlockEntityBehaviour.TYPE);
        if (b != null)
            b.applyBracket(CreatePipeSigns.PIPE_SIGN.get().stateFor(face, axis, rev, color, symbol));
    }

    @SubscribeEvent
    public void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player))
            return;
        ServerLevel level = player.serverLevel();
        player.setGameMode(GameType.CREATIVE);
        for (int x = -7; x <= 7; x++)
            for (int z = -6; z <= 4; z++)
                level.setBlock(new BlockPos(x, 119, z), Blocks.SMOOTH_STONE.defaultBlockState(), 3);
        // row 1: pipe along X at z=0, signs on top, various colours and symbols (arrow +x / -x)
        DyeColor[] colors = {DyeColor.WHITE, DyeColor.RED, DyeColor.ORANGE, DyeColor.YELLOW, DyeColor.LIME, DyeColor.CYAN, DyeColor.BLUE, DyeColor.MAGENTA};
        int[] symbols = {0, 1, 2, 11, 12, 13, 36, 20};
        for (int i = 0; i < 8; i++) {
            BlockPos p = new BlockPos(-4 + i, 120, 0);
            level.setBlock(p, pipe(Direction.Axis.X), 3);
            sign(level, p, Direction.UP, Direction.Axis.X, i % 2 == 1, colors[i], symbols[i]);
        }
        // row 2: pipe along Z at x=6 with signs on the east side and on top
        for (int i = 0; i < 4; i++) {
            BlockPos p = new BlockPos(6, 120, -5 + i);
            level.setBlock(p, pipe(Direction.Axis.Z), 3);
            sign(level, p, i % 2 == 0 ? Direction.UP : Direction.WEST, Direction.Axis.Z, i >= 2, colors[i + 2], symbols[i + 2]);
        }
        // row 3: vertical pipe at x=-6
        for (int i = 0; i < 3; i++) {
            BlockPos p = new BlockPos(-6, 120 + i, -3);
            level.setBlock(p, pipe(Direction.Axis.Y), 3);
            sign(level, p, Direction.SOUTH, Direction.Axis.Y, false, colors[i], symbols[i + 3]);
        }
        player.teleportTo(level, 0.5, 121.3, 1.7, 180f, 50f);
    }
}
