package dev.visualcustomizer;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.*;
import org.joml.Matrix4f;

public final class RenderUtils {
    public static final int[] COLORS = {0x8A7BFF, 0x4FE3FF, 0x39D98A, 0xFFFFFF};

    public static int argb(float alpha, int rgb) {
        return Math.max(0, Math.min(255, (int) (alpha * 255))) << 24 | rgb;
    }

    public static void rounded(DrawContext g, int x, int y, int w, int h, int r, int color) {
        for (int row = 0; row < h; row++) {
            int d = Math.min(row, h - 1 - row);
            int in = d >= r ? 0 : r - (int) Math.sqrt(r * r - (r - d) * (r - d));
            g.fill(x + in, y + row, x + w - in, y + row + 1, color);
        }
    }

    /** Glowing ring around the origin of the matrix: a bright core with two fading ribbons. */
    public static void glowRing(Matrix4f m, float radius, float spin, int rgb) {
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SrcFactor.SRC_ALPHA, GlStateManager.DstFactor.ONE);
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);

        BufferBuilder buffer = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
        int segments = 64;
        for (int i = 0; i < segments; i++) {
            double a = spin + i * Math.PI * 2 / segments, b = spin + (i + 1) * Math.PI * 2 / segments;
            float x0 = (float) Math.cos(a) * radius, z0 = (float) Math.sin(a) * radius;
            float x1 = (float) Math.cos(b) * radius, z1 = (float) Math.sin(b) * radius;
            // Four bright comets make the rotation visible.
            float strength = 0.35f + 0.65f * (i % 16) / 15f;
            for (float h : new float[]{-0.14f, 0.14f}) {
                buffer.vertex(m, x0, 0f, z0).color(argb(strength, rgb));
                buffer.vertex(m, x1, 0f, z1).color(argb(strength, rgb));
                buffer.vertex(m, x1, h, z1).color(argb(0f, rgb));
                buffer.vertex(m, x0, h, z0).color(argb(0f, rgb));
            }
            buffer.vertex(m, x0, -0.015f, z0).color(argb(strength, rgb));
            buffer.vertex(m, x1, -0.015f, z1).color(argb(strength, rgb));
            buffer.vertex(m, x1, 0.015f, z1).color(argb(strength, rgb));
            buffer.vertex(m, x0, 0.015f, z0).color(argb(strength, rgb));
        }
        BufferRenderer.drawWithGlobalProgram(buffer.end());

        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }
}
