package de.pasuki.create.pipe_signs;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.SignRenderer;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;

/** The vanilla sign renderer, moved 4 pixels towards the pipe so the board sits right on its surface. */
public class PipeLabelRenderer extends SignRenderer {
    public PipeLabelRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(SignBlockEntity sign, float partialTick, PoseStack pose, MultiBufferSource buffer, int light, int overlay) {
        pose.pushPose();
        if (sign.getBlockState().hasProperty(WallSignBlock.FACING)) {
            Direction facing = sign.getBlockState().getValue(WallSignBlock.FACING);
            pose.translate(-facing.getStepX() * 0.25, 0, -facing.getStepZ() * 0.25);
        }
        super.render(sign, partialTick, pose, buffer, light, overlay);
        pose.popPose();
    }
}
