package dev.visualcustomizer;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.Random;

/** Draws every snowflake as its own camera-facing, slowly spinning crystal. */
public final class WorldSnowRenderer {
    private static final int VARIANTS = 4, SIZE = 64, MAX = 4000;
    private static final float BOX = 24f, TALL = 16f;
    private static final float[][] SEEDS = new float[MAX][6];
    private static final Identifier TEXTURE = Identifier.of(VisualCustomizerClient.ID, "snowflakes");
    private static boolean created;

    static {
        Random r = new Random(42);
        for (float[] s : SEEDS) for (int i = 0; i < s.length; i++) s[i] = r.nextFloat();
    }

    public static void render(WorldRenderContext context) {
        ModConfig cfg = ModConfig.get();
        ClientWorld world = context.world();
        if (!cfg.worldSnow || world.getRegistryKey() != World.OVERWORLD || context.consumers() == null) return;
        createTexture();

        Camera camera = context.camera();
        Vec3d cam = camera.getPos();
        double time = (world.getTime() % 240000L + context.tickCounter().getTickDelta(false)) / 20.0;
        VertexConsumer buffer = context.consumers().getBuffer(RenderLayer.getEntityTranslucent(TEXTURE));
        Matrix4f matrix = context.matrixStack().peek().getPositionMatrix();
        BlockPos.Mutable pos = new BlockPos.Mutable();

        for (int i = 0; i < Math.min(cfg.worldFlakes, MAX); i++) {
            float[] s = SEEDS[i];
            double sway = Math.sin(time * (0.6 + s[3]) + s[4] * 6.28) * 0.35;
            double fall = time * cfg.fallSpeed * (0.7 + s[5] * 0.6);
            // Wrapping around the camera keeps flakes fixed in the world while you move.
            double x = cam.x + MathHelper.floorMod(s[0] * BOX + sway - cam.x, (double) BOX) - BOX / 2;
            double y = cam.y + MathHelper.floorMod(s[1] * TALL - fall - cam.y, (double) TALL) - TALL / 2;
            double z = cam.z + MathHelper.floorMod(s[2] * BOX + sway * 0.6 - cam.z, (double) BOX) - BOX / 2;

            pos.set(x, y, z);
            // Nothing under roofs or underground.
            if (y < world.getTopY(Heightmap.Type.MOTION_BLOCKING, pos.getX(), pos.getZ())) continue;
            int light = WorldRenderer.getLightmapCoordinates(world, pos);

            float half = cfg.flakeSize * (0.6f + s[3] * 0.8f) / 2f;
            float angle = (float) (time * (s[4] - 0.5) * 2.0 + s[5] * 6.28);
            float cos = MathHelper.cos(angle) * half, sin = MathHelper.sin(angle) * half;
            Vector3f a = new Vector3f(cos, sin, 0).rotate(camera.getRotation());
            Vector3f b = new Vector3f(-sin, cos, 0).rotate(camera.getRotation());
            float cx = (float) (x - cam.x), cy = (float) (y - cam.y), cz = (float) (z - cam.z);
            float u0 = (i % VARIANTS) / (float) VARIANTS, u1 = u0 + 1f / VARIANTS;

            vertex(buffer, matrix, cx - a.x - b.x, cy - a.y - b.y, cz - a.z - b.z, u0, 1, light);
            vertex(buffer, matrix, cx + a.x - b.x, cy + a.y - b.y, cz + a.z - b.z, u1, 1, light);
            vertex(buffer, matrix, cx + a.x + b.x, cy + a.y + b.y, cz + a.z + b.z, u1, 0, light);
            vertex(buffer, matrix, cx - a.x + b.x, cy - a.y + b.y, cz - a.z + b.z, u0, 0, light);
        }
    }

    private static void vertex(VertexConsumer buffer, Matrix4f m, float x, float y, float z, float u, float v, int light) {
        buffer.vertex(m, x, y, z).color(0xFFFFFFFF).texture(u, v)
                .overlay(OverlayTexture.DEFAULT_UV).light(light).normal(0f, 1f, 0f);
    }

    /** Six-fold crystals generated in code: {position along the arm, branch length}. */
    private static void createTexture() {
        if (created) return;
        created = true;
        float[][][] branches = {
                {{0.35f, 0.25f}, {0.60f, 0.22f}, {0.80f, 0.13f}},
                {{0.50f, 0.38f}, {0.78f, 0.18f}},
                {{0.30f, 0.14f}, {0.55f, 0.30f}, {0.75f, 0.24f}},
                {{0.65f, 0.32f}, {0.85f, 0.14f}}
        };
        NativeImage image = new NativeImage(SIZE * VARIANTS, SIZE, true);
        for (int n = 0; n < VARIANTS; n++) {
            for (int py = 0; py < SIZE; py++) {
                for (int px = 0; px < SIZE; px++) {
                    float x = (px + 0.5f) / SIZE * 2 - 1, y = (py + 0.5f) / SIZE * 2 - 1;
                    float radius = (float) Math.hypot(x, y);
                    // Fold the whole circle onto one half-arm: that gives perfect symmetry.
                    double sector = Math.PI / 3;
                    double angle = Math.abs(MathHelper.floorMod(Math.atan2(y, x) + sector / 2, sector) - sector / 2);
                    float fx = (float) (Math.cos(angle) * radius), fy = (float) (Math.sin(angle) * radius);

                    float distance = segment(fx, fy, 0, 0, 0.92f, 0);
                    for (float[] br : branches[n]) {
                        distance = Math.min(distance, segment(fx, fy, br[0], 0,
                                br[0] + br[1] * 0.5f, br[1] * 0.866f));
                    }
                    float alpha = MathHelper.clamp((0.065f - distance) * SIZE / 2f, 0f, 1f);
                    if (radius < 0.14f) alpha = 1f;
                    int color = distance < 0.02f ? 0xFFFFFF : 0xD6ECFF;
                    image.setColorArgb(n * SIZE + px, py, (int) (alpha * 240) << 24 | color);
                }
            }
        }
        MinecraftClient.getInstance().getTextureManager().registerTexture(TEXTURE, new NativeImageBackedTexture(image));
    }

    private static float segment(float px, float py, float ax, float ay, float bx, float by) {
        float dx = bx - ax, dy = by - ay;
        float t = MathHelper.clamp(((px - ax) * dx + (py - ay) * dy) / (dx * dx + dy * dy), 0f, 1f);
        return (float) Math.hypot(px - ax - dx * t, py - ay - dy * t);
    }
}
