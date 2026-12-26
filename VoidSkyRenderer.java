package dev.visualcustomizer;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.world.World;
import org.joml.Matrix4f;

import java.util.Random;

/** A box of colour around the camera, drawn behind the terrain thanks to the depth test. */
public final class VoidSkyRenderer {
    // zenith, horizon
    public static final int[][] COLORS = {{0, 0}, {0x000000, 0x000000}, {0x000000, 0x0A0A14},
            {0x02040A, 0x0E5C46}, {0x12020A, 0xB01830},
            {0x050002, 0x3A0610}, {0x10042A, 0x6A1F8A}, {0x07142E, 0x4A86C8}};

    public static void render(WorldRenderContext context) {
        int sky = ModConfig.get().sky;
        if (sky == 0 || context.world().getRegistryKey() != World.OVERWORLD || context.consumers() == null) return;
        float r = MinecraftClient.getInstance().options.getClampedViewDistance() * 16f * 1.6f;
        VertexConsumer buffer = context.consumers().getBuffer(RenderLayer.getDebugQuads());
        Matrix4f m = context.matrixStack().peek().getPositionMatrix();
        int top = 0xFF000000 | COLORS[sky][0], low = 0xFF000000 | COLORS[sky][1];

        float[][] c = {{-r, -r}, {r, -r}, {r, r}, {-r, r}};
        for (int i = 0; i < 4; i++) {
            float[] a = c[i], b = c[(i + 1) % 4];
            buffer.vertex(m, a[0], 0, a[1]).color(low);
            buffer.vertex(m, b[0], 0, b[1]).color(low);
            buffer.vertex(m, b[0], r, b[1]).color(top);
            buffer.vertex(m, a[0], r, a[1]).color(top);
            buffer.vertex(m, a[0], -r, a[1]).color(low);
            buffer.vertex(m, b[0], -r, b[1]).color(low);
            buffer.vertex(m, b[0], 0, b[1]).color(low);
            buffer.vertex(m, a[0], 0, a[1]).color(low);
        }
        for (float y : new float[]{r, -r}) {
            int color = y > 0 ? top : low;
            for (float[] p : c) buffer.vertex(m, p[0], y, p[1]).color(color);
        }
        if (sky == 2 || sky == 3 || sky >= 5) { // stars
            Random random = new Random(7);
            for (int i = 0; i < 500; i++) {
                float x = (random.nextFloat() * 2 - 1) * r * 0.98f, z = (random.nextFloat() * 2 - 1) * r * 0.98f;
                float s = r * (0.001f + random.nextFloat() * 0.002f), y = r * 0.99f;
                buffer.vertex(m, x - s, y, z - s).color(0xFFFFFFFF);
                buffer.vertex(m, x + s, y, z - s).color(0xFFFFFFFF);
                buffer.vertex(m, x + s, y, z + s).color(0xFFFFFFFF);
                buffer.vertex(m, x - s, y, z + s).color(0xFFFFFFFF);
            }
        }
        float wall = -r * 0.98f;
        if (sky == 5 || sky == 7) { // round moon in the north
            int color = sky == 5 ? 0xFFD0182C : 0xFFF2F6FF;
            float size = r * 0.12f, cy = r * 0.45f;
            for (int i = 0; i < 32; i += 2) {
                buffer.vertex(m, 0, cy, wall).color(color);
                for (int j = i; j <= i + 2; j++) {
                    double a = j * Math.PI / 16;
                    buffer.vertex(m, (float) Math.cos(a) * size, cy + (float) Math.sin(a) * size, wall).color(color);
                }
            }
        }
        if (sky == 3) { // moving aurora curtains
            double time = net.minecraft.util.Util.getMeasuringTimeMs() / 2000.0;
            for (int i = 0; i < 40; i++) {
                float x0 = -r + i * r / 20, x1 = x0 + r / 20;
                float y0 = r * (0.3f + 0.1f * (float) Math.sin(i * 0.4 + time));
                float y1 = r * (0.3f + 0.1f * (float) Math.sin((i + 1) * 0.4 + time));
                buffer.vertex(m, x0, y0, wall).color(0xB030FFA0);
                buffer.vertex(m, x1, y1, wall).color(0xB030FFA0);
                buffer.vertex(m, x1, y1 + r * 0.35f, wall).color(0x008040FF);
                buffer.vertex(m, x0, y0 + r * 0.35f, wall).color(0x008040FF);
            }
        }
    }
}
