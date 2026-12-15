package de.pasuki.create.pipe_signs;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.decoration.bracket.BracketedBlockEntityBehaviour;
import com.simibubi.create.content.fluids.pipes.FluidPipeBlock;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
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

    private static void sign(ServerLevel level, BlockPos pos, Direction face, Direction.Axis axis, boolean rev, DyeColor color) {
        BracketedBlockEntityBehaviour b = BlockEntityBehaviour.get(level, pos, BracketedBlockEntityBehaviour.TYPE);
        if (b != null)
            b.applyBracket(CreatePipeSigns.PIPE_SIGN.get().stateFor(face, axis, rev, color).setValue(PipeSignBlock.STACKED, PipeLinks.hasLabel(level, pos)));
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
        for (int i = 0; i < 8; i++) {
            BlockPos p = new BlockPos(-4 + i, 120, 0);
            level.setBlock(p, pipe(Direction.Axis.X), 3);
            sign(level, p, Direction.UP, Direction.Axis.X, i % 2 == 1, colors[i]);
        }
        // labels hanging in front of the pipe (south side), text on the front
        String[] texts = {"WATER", "LAVA", "OIL", "PUMP 1"};
        for (int i = 0; i < 4; i++) {
            BlockPos lp = new BlockPos(-2 + i, 120, 1);
            level.setBlock(lp, CreatePipeSigns.PIPE_LABELS.get(new DyeColor[]{DyeColor.WHITE, DyeColor.ORANGE, DyeColor.LIGHT_BLUE, DyeColor.LIME}[i]).get().defaultBlockState().setValue(PipeLabelBlock.FACING, Direction.SOUTH), 3);
            if (level.getBlockEntity(lp) instanceof SignBlockEntity sbe)
                sbe.setText(new SignText().setMessage(0, Component.literal(texts[i])).setMessage(1, Component.literal("-> line 2")), true);
        }
        // row 2: pipe along Z at x=6 with signs on the east side and on top
        for (int i = 0; i < 4; i++) {
            BlockPos p = new BlockPos(6, 120, -5 + i);
            level.setBlock(p, pipe(Direction.Axis.Z), 3);
            sign(level, p, i % 2 == 0 ? Direction.UP : Direction.WEST, Direction.Axis.Z, i >= 2, colors[i + 2]);
        }
        // row 3: vertical pipe at x=-6
        for (int i = 0; i < 3; i++) {
            BlockPos p = new BlockPos(-6, 120 + i, -3);
            level.setBlock(p, pipe(Direction.Axis.Y), 3);
            sign(level, p, Direction.SOUTH, Direction.Axis.Y, false, colors[i]);
        }
        // row 4: pipe at z=-3, y=121 with labels on all four sides, and a vertical pipe with a label
        String[][] t4 = {{"TOP", "line 2"}, {"BOTTOM", "line 2"}, {"FRONT", "line 2"}, {"BACK", "line 2"}};
        Direction[] faces = {Direction.UP, Direction.DOWN, Direction.SOUTH, Direction.NORTH};
        DyeColor[] c4 = {DyeColor.WHITE, DyeColor.ORANGE, DyeColor.LIME, DyeColor.BLUE};
        for (int x = -3; x <= 5; x++)
            level.setBlock(new BlockPos(x, 121, -3), pipe(Direction.Axis.X), 3);
        for (int i = 0; i < 4; i++) {
            BlockPos lp = new BlockPos(-2 + i * 2, 121, -3).relative(faces[i]);
            level.setBlock(lp, CreatePipeSigns.PIPE_LABELS.get(c4[i]).get().defaultBlockState().setValue(PipeLabelBlock.FACING, faces[i]), 3);
            if (level.getBlockEntity(lp) instanceof SignBlockEntity sbe)
                sbe.setText(new SignText().setMessage(0, Component.literal(t4[i][0])).setMessage(1, Component.literal(t4[i][1])), true);
        }
        // an arrow on the same pipe as each label (they form one unit)
        for (int i = 0; i < 4; i++)
            sign(level, new BlockPos(-2 + i * 2, 121, -3), i == 0 ? Direction.SOUTH : Direction.UP, Direction.Axis.X, i % 2 == 1, new DyeColor[]{DyeColor.RED, DyeColor.YELLOW, DyeColor.PURPLE, DyeColor.CYAN}[i]);
        for (int i = 0; i < 3; i++)
            level.setBlock(new BlockPos(-6, 120 + i, -3), pipe(Direction.Axis.Y), 3);
        BlockPos vl = new BlockPos(-5, 121, -3);
        level.setBlock(vl, CreatePipeSigns.PIPE_LABELS.get(DyeColor.RED).get().defaultBlockState().setValue(PipeLabelBlock.FACING, Direction.EAST), 3);
        if (level.getBlockEntity(vl) instanceof SignBlockEntity sbe)
            sbe.setText(new SignText().setMessage(0, Component.literal("VERT")).setMessage(1, Component.literal("line 2")), true);
        // row 5: the eight hazard symbols
        PipeSymbol[] symbols = PipeSymbol.values();
        DyeColor[] symColors = {DyeColor.YELLOW, DyeColor.YELLOW, DyeColor.LIME, DyeColor.WHITE, DyeColor.RED, DyeColor.ORANGE, DyeColor.YELLOW, DyeColor.CYAN, DyeColor.YELLOW};
        for (int i = 1; i < symbols.length; i++) {
            BlockPos p = new BlockPos(-5 + i, 121, 1);
            level.setBlock(p, pipe(Direction.Axis.X), 3);
            BracketedBlockEntityBehaviour b = BlockEntityBehaviour.get(level, p, BracketedBlockEntityBehaviour.TYPE);
            if (b != null)
                b.applyBracket(CreatePipeSigns.PIPE_SIGN.get().stateFor(Direction.UP, Direction.Axis.X, false, symColors[i]).setValue(PipeSignBlock.SYMBOL, symbols[i]));
        }
        player.teleportTo(level, -0.5, 123.6, 1.9, 180f, 85f);
    }
}
