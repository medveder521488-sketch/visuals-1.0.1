package dev.visualcustomizer;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Util;
import net.minecraft.util.math.RotationAxis;
import org.joml.Matrix4f;

import java.util.List;

public class CosmeticFeature extends FeatureRenderer<PlayerEntityRenderState, PlayerEntityModel> {
    // corner index bits: 1 = +x, 2 = +y, 4 = +z
    private static final int[][] FACES = {{0, 1, 3, 2}, {4, 6, 7, 5}, {0, 4, 5, 1}, {2, 3, 7, 6}, {0, 2, 6, 4}, {1, 5, 7, 3}};
    private static final float[] SHADE = {0.9f, 0.75f, 1f, 0.6f, 0.8f, 0.8f};

    public CosmeticFeature(FeatureRendererContext<PlayerEntityRenderState, PlayerEntityModel> context) {
        super(context);
    }

    @Override
    public void render(MatrixStack matrices, VertexConsumerProvider consumers, int light,
                       PlayerEntityRenderState state, float limbAngle, float limbDistance) {
        var player = MinecraftClient.getInstance().player;
        if (player == null || state.id != player.getId() || state.invisible) return;
        ModConfig c = ModConfig.get();
        VertexConsumer buffer = consumers.getBuffer(RenderLayer.getDebugQuads());

        matrices.push();
        getContextModel().body.rotate(matrices);
        wings(buffer, matrices, c.wings);
        matrices.pop();

        matrices.push();
        getContextModel().head.rotate(matrices);
        boxes(buffer, matrices, Catalog.hat(c.hat));
        halo(buffer, matrices, c.halo);
        matrices.pop();
    }

    /** Each wing swings on its own hinge at the back, so it has real depth and flaps. */
    public static void wings(VertexConsumer buffer, MatrixStack matrices, int type) {
        List<float[]> all = Catalog.wings(type);
        float angle = 30f + 18f * (float) Math.sin(Util.getMeasuringTimeMs() / 350.0);
        for (int side : new int[]{-1, 1}) {
            matrices.push();
            matrices.translate(side / 16f, 0f, 3f / 16f);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-side * angle));
            matrices.translate(-side / 16f, 0f, -3f / 16f);
            boxes(buffer, matrices, all.stream().filter(b -> Math.signum(b[0]) == side).toList());
            matrices.pop();
        }
    }

    public static void halo(VertexConsumer buffer, MatrixStack matrices, int type) {
        matrices.push();
        matrices.translate(0f, (float) Math.sin(Util.getMeasuringTimeMs() / 500.0) * 0.6f / 16f, 0f);
        boxes(buffer, matrices, Catalog.halo(type));
        matrices.pop();
    }

    public static void boxes(VertexConsumer buffer, MatrixStack matrices, List<float[]> boxes) {
        Matrix4f m = matrices.peek().getPositionMatrix();
        for (float[] b : boxes) {
            int rgb = (int) b[6];
            for (int f = 0; f < 6; f++) {
                int color = 0xFF000000 | (int) ((rgb >> 16 & 255) * SHADE[f]) << 16
                        | (int) ((rgb >> 8 & 255) * SHADE[f]) << 8 | (int) ((rgb & 255) * SHADE[f]);
                for (int corner : FACES[f]) {
                    buffer.vertex(m, (b[0] + b[3] * (corner & 1)) / 16f, (b[1] + b[4] * (corner >> 1 & 1)) / 16f,
                            (b[2] + b[5] * (corner >> 2 & 1)) / 16f).color(color);
                }
            }
        }
    }
}
