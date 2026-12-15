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
        if (facing.getAxis().isHorizontal()) {
            u = new Vector3f(0, 1, 0);
            r = new Vector3f(u).cross(n);
        } else {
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
        // board on the pipe's surface (textured), ring behind and beside the pipe (plain edge colour)
        box(vc, p, -0.5F, -boardHalfY, SURFACE, 0.5F, boardHalfY, SURFACE + T, PZ, light, overlay);
        float far = SURFACE - 0.5F - T;
        if (axisIsX) {
            box(vc, p, -0.5F, -HALF, far, 0.5F, HALF, far + T, NZ, light, overlay);
            box(vc, p, -0.5F, 0.25F, far, 0.5F, HALF, SURFACE, PY, light, overlay);
            box(vc, p, -0.5F, -HALF, far, 0.5F, -0.25F, SURFACE, NY, light, overlay);
        } else {
            box(vc, p, -HALF, -bandHalf, far, HALF, bandHalf, far + T, NZ, light, overlay);
            box(vc, p, 0.25F, -bandHalf, far, HALF, bandHalf, SURFACE, PX, light, overlay);
            box(vc, p, -HALF, -bandHalf, far, -0.25F, bandHalf, SURFACE, NX, light, overlay);
        }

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

    // faces of a box, as bit mask
    private static final int PX = 1, NX = 2, PY = 4, NY = 8, PZ = 16, NZ = 32;

    // the sign texture is 64x32; the board area (with its dark outline) is x 2..26, y 2..14, a plain board pixel at (6,6)
    private static final float U0 = 2F / 64F, U1 = 26F / 64F, V0 = 2F / 32F, V1 = 14F / 32F, PU = 6.5F / 64F, PV = 6.5F / 32F;

    /** A box; the faces in {@code outlined} show the board area with its dark outline, the others the plain board colour. */
    private static void box(VertexConsumer vc, PoseStack.Pose p, float x0, float y0, float z0, float x1, float y1, float z1,
                            int outlined, int light, int overlay) {
        face(vc, p, PZ, outlined, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, light, overlay);
        face(vc, p, NZ, outlined, x0, y0, z0, x1, y0, z0, x1, y1, z0, x0, y1, z0, light, overlay);
        face(vc, p, NX, outlined, x0, y0, z0, x0, y1, z0, x0, y1, z1, x0, y0, z1, light, overlay);
        face(vc, p, PX, outlined, x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1, light, overlay);
        face(vc, p, NY, outlined, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, light, overlay);
        face(vc, p, PY, outlined, x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1, light, overlay);
    }

    private static void face(VertexConsumer vc, PoseStack.Pose p, int bit, int outlined, float... c) {
        int light = (int) c[12], overlay = (int) c[13];
        boolean tex = (outlined & bit) != 0;
        // the long side of the face runs along u of the texture region, the short side along v
        float[] min = {Float.MAX_VALUE, Float.MAX_VALUE, Float.MAX_VALUE}, max = {-Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE};
        for (int i = 0; i < 4; i++)
            for (int k = 0; k < 3; k++) {
                min[k] = Math.min(min[k], c[i * 3 + k]);
                max[k] = Math.max(max[k], c[i * 3 + k]);
            }
        int fixed = bit == PX || bit == NX ? 0 : bit == PY || bit == NY ? 1 : 2;
        int ua = -1, va = -1;
        for (int k = 0; k < 3; k++) {
            if (k == fixed)
                continue;
            if (ua < 0)
                ua = k;
            else if (max[k] - min[k] > max[ua] - min[ua]) {
                va = ua;
                ua = k;
            } else
                va = k;
        }
        for (int i = 0; i < 4; i++) {
            float u = PU, v = PV;
            if (tex) {
                float fu = (c[i * 3 + ua] - min[ua]) / Math.max(1e-6F, max[ua] - min[ua]);
                float fv = (c[i * 3 + va] - min[va]) / Math.max(1e-6F, max[va] - min[va]);
                u = U0 + fu * (U1 - U0);
                v = V1 + fv * (V0 - V1);
            }
            vc.addVertex(p, c[i * 3], c[i * 3 + 1], c[i * 3 + 2]).setColor(-1).setUv(u, v).setOverlay(overlay).setLight(light)
                    .setNormal(p, lightX, lightY, lightZ);   // same lighting on every plate
        }
    }
}
