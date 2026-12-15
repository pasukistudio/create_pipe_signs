package de.pasuki.create.pipe_signs;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.simibubi.create.content.fluids.FluidPropagator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.List;

/**
 * Draws a pipe label: a paper-thin board on the pipe's surface (as thin as the arrow signs), a ring of the
 * same thickness around the rest of the pipe, and the sign's front text on the board.
 * Works in a local frame: x = text direction, y = text up, z = away from the pipe.
 */
public class PipeLabelRenderer implements BlockEntityRenderer<SignBlockEntity> {
    private static final float T = 0.025F;          // plate thickness: 0.4 px, like the arrow sign
    private static final float HALF = 0.25F + T;    // half width of the ring around the 8 px pipe
    private static final float SURFACE = -0.75F;    // the pipe's surface, seen from the label's cell centre
    private static final float TEXT_SCALE = 0.010416667F;

    private final Font font;
    /** The world's "up" in the local frame: every plate is lit like a top face, so all sides look equally bright. */
    private static float lightX, lightY, lightZ = 1;

    public PipeLabelRenderer(BlockEntityRendererProvider.Context context) {
        this.font = context.getFont();
    }

    @Override
    public AABB getRenderBoundingBox(SignBlockEntity sign) {
        return new AABB(sign.getBlockPos()).inflate(1.5);
    }

    @Override
    public void render(SignBlockEntity sign, float partialTick, PoseStack pose, MultiBufferSource buffer, int light, int overlay) {
        BlockState state = sign.getBlockState();
        if (!(state.getBlock() instanceof PipeLabelBlock block) || sign.getLevel() == null)
            return;
        Direction facing = state.getValue(PipeLabelBlock.FACING);
        Direction.Axis pipeAxis = FluidPropagator.getStraightPipeAxis(sign.getLevel().getBlockState(sign.getBlockPos().relative(facing.getOpposite())));
        if (pipeAxis == null)
            return;

        // local frame: r = text direction, u = text up, n = away from the pipe (r x u = n)
        Vector3f n = new Vector3f(facing.step());
        Vector3f u, r;
        if (facing.getAxis().isHorizontal() && pipeAxis != Direction.Axis.Y) {
            u = new Vector3f(0, 1, 0);
            r = new Vector3f(u).cross(n);
        } else {
            // text runs along the pipe: on a vertical pipe the board stands upright and the text reads from bottom to top
            r = new Vector3f(Direction.fromAxisAndDirection(pipeAxis, Direction.AxisDirection.POSITIVE).step());
            u = new Vector3f(n).cross(r);
        }
        boolean axisIsX = Math.abs(new Vector3f(Direction.fromAxisAndDirection(pipeAxis, Direction.AxisDirection.POSITIVE).step()).dot(r)) > 0.5F;
        float bandHalf = axisIsX ? 0.5F : 0.25F;    // how far the ring reaches along the pipe
        float boardHalfY = axisIsX ? HALF : 0.25F;

        lightX = r.y;
        lightY = u.y;
        lightZ = n.y;
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        pose.mulPose(new Quaternionf().setFromNormalized(new Matrix3f(r.x, r.y, r.z, u.x, u.y, u.z, n.x, n.y, n.z)));

        VertexConsumer vc = buffer.getBuffer(RenderType.entityCutoutNoCull(texture(block.getColor())));
        PoseStack.Pose p = pose.last();
        float far = SURFACE - 0.5F - T;
        float front = SURFACE + T;
        // plain plates: the board on the pipe's surface, and the ring behind and beside the pipe
        box(vc, p, -0.5F, -boardHalfY, SURFACE, 0.5F, boardHalfY, front, PLATE, light, overlay);
        if (axisIsX) {
            box(vc, p, -0.5F, -HALF, far, 0.5F, HALF, far + T, PLATE, light, overlay);
            box(vc, p, -0.5F, 0.25F, far, 0.5F, HALF, SURFACE, PLATE, light, overlay);
            box(vc, p, -0.5F, -HALF, far, 0.5F, -0.25F, SURFACE, PLATE, light, overlay);
        } else {
            box(vc, p, -HALF, -bandHalf, far, HALF, bandHalf, far + T, PLATE, light, overlay);
            box(vc, p, 0.25F, -bandHalf, far, HALF, bandHalf, SURFACE, PLATE, light, overlay);
            box(vc, p, -HALF, -bandHalf, far, -0.25F, bandHalf, SURFACE, PLATE, light, overlay);
        }
        // the dark frame: the edges of the whole wrap (where front meets top, bottom, back, and both open ends)
        float ax = axisIsX ? 0.5F : HALF, ay = axisIsX ? HALF : bandHalf;
        frame(vc, p, -ax, -ay, far, ax, ay, front, light, overlay);
        if (!axisIsX)   // the board is wider than the pipe: it gets its own frame on the front
            frame(vc, p, -0.5F, -boardHalfY, SURFACE, 0.5F, boardHalfY, front, light, overlay);

        drawText(sign, pose, buffer, light);
        pose.popPose();
    }

    private void drawText(SignBlockEntity sign, PoseStack pose, MultiBufferSource buffer, int light) {
        SignText text = sign.getFrontText();
        int lineHeight = sign.getTextLineHeight();
        int maxWidth = sign.getMaxTextLineWidth();
        int base = text.getColor().getTextColor();
        int colour;
        int lineLight = light;
        if (text.hasGlowingText()) {
            colour = base;
            lineLight = 15728880;
        } else if (base == DyeColor.BLACK.getTextColor()) {
            colour = base;
        } else {
            colour = ((int) (((base >> 16) & 255) * 0.4) << 16) | ((int) (((base >> 8) & 255) * 0.4) << 8) | (int) ((base & 255) * 0.4);
        }
        FormattedCharSequence[] lines = text.getRenderMessages(Minecraft.getInstance().isTextFilteringEnabled(), c -> {
            List<FormattedCharSequence> parts = font.split(c, maxWidth);
            return parts.isEmpty() ? FormattedCharSequence.EMPTY : parts.get(0);
        });
        pose.pushPose();
        pose.translate(0, 0, SURFACE + T + 0.0015F);
        pose.scale(TEXT_SCALE, -TEXT_SCALE, TEXT_SCALE);
        for (int i = 0; i < 4; i++) {
            float x = -font.width(lines[i]) / 2F;
            font.drawInBatch(lines[i], x, i * lineHeight - 2 * lineHeight + 1, colour, false, pose.last().pose(), buffer,
                    Font.DisplayMode.POLYGON_OFFSET, 0, lineLight);
        }
        pose.popPose();
    }

    private static ResourceLocation texture(DyeColor color) {
        return ResourceLocation.fromNamespaceAndPath(CreatePipeSigns.MOD_ID, "textures/entity/signs/label_" + color.getName() + ".png");
    }

    private static final int PLATE = 0, DARK = 1;
    // the sign texture is 64x32: a plain board pixel at (6,6), the dark outline colour at (2,5)
    private static final float PU = 6.5F / 64F, PV = 6.5F / 32F, DU = 2.5F / 64F, DV = 5.5F / 32F;
    private static final float W = 0.03F, E = 0.003F;   // frame bar width (0.5 px) and how far it stands out of the plates

    /** The 12 edges of a box as thin dark bars. */
    private static void frame(VertexConsumer vc, PoseStack.Pose p, float x0, float y0, float z0, float x1, float y1, float z1, int light, int overlay) {
        float[][] ys = {{y0 - E, y0 + W}, {y1 - W, y1 + E}}, zs = {{z0 - E, z0 + W}, {z1 - W, z1 + E}}, xs = {{x0 - E, x0 + W}, {x1 - W, x1 + E}};
        for (float[] y : ys)
            for (float[] z : zs)
                box(vc, p, x0 - E, y[0], z[0], x1 + E, y[1], z[1], DARK, light, overlay);
        for (float[] x : xs)
            for (float[] z : zs)
                box(vc, p, x[0], y0 - E, z[0], x[1], y1 + E, z[1], DARK, light, overlay);
        for (float[] x : xs)
            for (float[] y : ys)
                box(vc, p, x[0], y[0], z0 - E, x[1], y[1], z1 + E, DARK, light, overlay);
    }

    private static void box(VertexConsumer vc, PoseStack.Pose p, float x0, float y0, float z0, float x1, float y1, float z1,
                            int kind, int light, int overlay) {
        float u = kind == DARK ? DU : PU, v = kind == DARK ? DV : PV;
        quad(vc, p, u, v, light, overlay, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1);
        quad(vc, p, u, v, light, overlay, x0, y0, z0, x1, y0, z0, x1, y1, z0, x0, y1, z0);
        quad(vc, p, u, v, light, overlay, x0, y0, z0, x0, y1, z0, x0, y1, z1, x0, y0, z1);
        quad(vc, p, u, v, light, overlay, x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1);
        quad(vc, p, u, v, light, overlay, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1);
        quad(vc, p, u, v, light, overlay, x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1);
    }

    private static void quad(VertexConsumer vc, PoseStack.Pose p, float u, float v, int light, int overlay, float... c) {
        for (int i = 0; i < 4; i++)
            vc.addVertex(p, c[i * 3], c[i * 3 + 1], c[i * 3 + 2]).setColor(-1).setUv(u, v).setOverlay(overlay).setLight(light)
                    .setNormal(p, lightX, lightY, lightZ);   // same lighting on every plate
    }
}
