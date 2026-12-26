package dev.visualcustomizer;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Util;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;

import java.util.*;

/** Client-only death animations. One unit is 1/16 of the player's model height. */
public final class DeathEffects {
    public static final String[] NAMES = {"Нет", "Яма", "Змея", "Шахед"};
    public static final float LENGTH = 4.8f;

    private record Effect(UUID player, Vec3d pos, float yaw, int type, long start, boolean test) {}

    private static final List<Effect> ACTIVE = new ArrayList<>();
    private static final Set<UUID> DEAD = new HashSet<>();

    public static void tick(MinecraftClient client) {
        ACTIVE.removeIf(e -> Util.getMeasuringTimeMs() - e.start > LENGTH * 1000);
        if (client.world == null) {
            ACTIVE.clear();
            DEAD.clear();
            return;
        }
        for (var player : client.world.getPlayers()) {
            if (!player.isDead()) DEAD.remove(player.getUuid());
            else if (DEAD.add(player.getUuid())) play(player, false);
        }
    }

    public static void play(PlayerEntity player, boolean test) {
        int type = ModConfig.get().death;
        if (type == 0) return;
        var camera = MinecraftClient.getInstance().gameRenderer.getCamera();
        Vec3d pos = player.getPos();
        if (test) pos = pos.add(Vec3d.fromPolar(0f, player.getYaw()).multiply(4)); // in front, so it is visible
        ACTIVE.add(new Effect(player.getUuid(), pos, -camera.getYaw(), type, Util.getMeasuringTimeMs(), test));
    }

    /** The real model is replaced by the animated figure while the effect runs. */
    public static boolean hides(Entity entity) {
        for (Effect e : ACTIVE)
            if (!e.test && e.player.equals(entity.getUuid()) && entity instanceof PlayerEntity p && p.isDead()) return true;
        return false;
    }

    public static void render(WorldRenderContext context) {
        if (ACTIVE.isEmpty() || context.consumers() == null) return;
        VertexConsumer buffer = context.consumers().getBuffer(RenderLayer.getDebugQuads());
        MatrixStack m = context.matrixStack();
        Vec3d cam = context.camera().getPos();
        for (Effect e : ACTIVE) {
            m.push();
            m.translate(e.pos.x - cam.x, e.pos.y + 0.01 - cam.y, e.pos.z - cam.z);
            m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(e.yaw));
            m.scale(16f / 9f, 16f / 9f, 16f / 9f);
            draw(m, buffer, e.type, (Util.getMeasuringTimeMs() - e.start) / 1000f);
            m.pop();
        }
    }

    public static void draw(MatrixStack m, VertexConsumer out, int type, float t) {
        if (type == 1) pit(m, out, t);
        else if (type == 2) snake(m, out, t);
        else if (type == 3) drone(m, out, t);
    }

    private static void box(MatrixStack m, VertexConsumer out, double x, double y, double z,
                            double w, double h, double d, int color) {
        if (w <= 0 || h <= 0 || d <= 0) return;
        CosmeticFeature.boxes(out, m, List.<float[]>of(new float[]{(float) x, (float) y, (float) z,
                (float) w, (float) h, (float) d, color}));
    }

    private static float smooth(float v) {
        v = MathHelper.clamp(v, 0f, 1f);
        return v * v * (3 - 2 * v);
    }

    /** The victim, shifted by y, scaled, and visible only between min and max. */
    private static void guy(MatrixStack m, VertexConsumer out, float y, float s, float min, float max) {
        float[][] parts = {{-2, 0, -1, 2, 6, 2, 0x222A44}, {0, 0, -1, 2, 6, 2, 0x1C2238}, {-2, 6, -1, 4, 6, 2, 0x7B3FE4},
                {-4, 6, -1, 2, 6, 2, 0x6A32C8}, {2, 6, -1, 2, 6, 2, 0x6A32C8}, {-2, 12, -2, 4, 4, 4, 0xD9B49A},
                {-2, 15, -2, 4, 1.2f, 4, 0x222222}};
        for (float[] p : parts) {
            float low = Math.max(min, y + p[1] * s);
            float high = Math.min(max, y + (p[1] + p[4]) * s);
            box(m, out, p[0] * s, low, p[2] * s, p[3] * s, high - low, p[5] * s, (int) p[6]);
        }
    }

    private static void pit(MatrixStack m, VertexConsumer out, float t) {
        float open = smooth(t / 0.7f) * (1 - smooth((t - 2.8f) / 0.6f));
        float r = 6 * open;
        box(m, out, -r, 0, -r, 2 * r, 0.1, 2 * r, 0x000000);
        float fall = MathHelper.clamp(t - 0.8f, 0f, 1f);
        if (t < 2f) guy(m, out, -fall * fall * 26, 1, fall > 0 ? 0 : -1, 99);
    }

    private static void snake(MatrixStack m, VertexConsumer out, float t) {
        float wrap = smooth(t / 1.6f), turn = smooth((t - 1.4f) / 0.9f), over = smooth((t - 2.2f) / 0.5f);
        float down = smooth((t - 2.8f) / 0.9f), close = smooth((t - 3.7f) / 0.3f);
        float hx = MathHelper.lerp(over, 11, 0);
        float hy = MathHelper.lerp(down, MathHelper.lerp(turn, 8, 19) + MathHelper.sin(over * 3.14f) * 5, 5);
        if (t < 3.75f) guy(m, out, 0, 1, -1, down > 0 ? hy - 6 * over + 3 : 99); // swallowed from above

        float radius = 4.6f - down * 0.8f;
        for (int i = 0; i < (int) (60 * wrap); i++) { // coils
            double a = i * 0.32;
            box(m, out, Math.cos(a) * radius - 0.9, i * 0.18 * (1 - down * 0.55), Math.sin(a) * radius - 0.9,
                    1.8, 1.8, 1.8, i % 4 < 2 ? 0x3F8F2A : 0x2C6A1C);
        }
        if (t <= 1.1f) return;
        // Neck: a curve from the top coil to the back of the head.
        double end = 59 * 0.32;
        double[] from = {Math.cos(end) * 4.6, 10.6 * (1 - down * 0.55), Math.sin(end) * 4.6};
        double[] to = {hx + over, hy + over * 4, 0};
        double[] mid = {12 - over * 5, hy + over * 7, 3 * (1 - over)};
        for (int i = 0; i <= 12; i++) {
            double k = i / 12.0;
            double[] p = new double[3];
            for (int j = 0; j < 3; j++) p[j] = (1 - k) * (1 - k) * from[j] + 2 * k * (1 - k) * mid[j] + k * k * to[j];
            box(m, out, p[0] - 1.2, p[1] - 1.2, p[2] - 1.2, 2.4, 2.4, 2.4, i % 2 == 0 ? 0x2C6A1C : 0x3F8F2A);
        }
        float o = MathHelper.lerp(turn, 0.3f, 4) * (1 - close) + down * 0.6f * (1 - close); // jaw opening
        m.push();
        m.translate(hx / 16f, hy / 16f, 0f);
        m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(90 * (1 - turn))); // turns towards the victim
        m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(90 * over));       // then looks straight down
        box(m, out, -6, o, -4, 9, 2.4, 8, 0x3F8F2A);
        box(m, out, -6, -o - 1.6, -4, 9, 1.6, 8, 0x2C6A1C);
        box(m, out, 2, -o, -4, 1.5, 2 * o, 8, 0x7A1420);
        for (float z : new float[]{-4.2f, 2.2f}) {
            box(m, out, -2, o + 2.4, z, 2, 1.2, 2, 0xFFD000);
            box(m, out, -5.6, o - 1.4, z + 0.6, 0.8, 1.4, 0.8, 0xFFFFFF);
        }
        if (o > 2) box(m, out, -8, -o * 0.3, -0.4, 4 + Math.sin(t * 25), 0.4, 0.8, 0xE0203A);
        m.pop();
    }

    private static void drone(MatrixStack m, VertexConsumer out, float t) {
        float hit = 1.7f;
        if (t < hit) {
            guy(m, out, 0, 1, -1, 99);
            float k = t / hit, q = k * k * 0.5f + k * 0.5f;
            float x = 34 * (1 - q), y = MathHelper.lerp(q, 44, 10);
            m.push();
            m.translate(x / 16f, y / 16f, 0f);
            m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(45)); // nose down, diving at an angle
            box(m, out, -8, -1, -1, 15, 2, 2, 0xB4B8BC);
            box(m, out, -9.5, -0.6, -0.6, 1.5, 1.2, 1.2, 0x555555);
            for (int i = 0; i < 7; i++) {
                box(m, out, -3 + i * 1.5, -0.2, -2 - i * 1.3, 1.5, 0.5, 1.3, 0x8D9296);
                box(m, out, -3 + i * 1.5, -0.2, 0.7 + i * 1.3, 1.5, 0.5, 1.3, 0x8D9296);
            }
            box(m, out, 6, -1, -11, 2.5, 3, 0.8, 0x6D7276);
            box(m, out, 6, -1, 10, 2.5, 3, 0.8, 0x6D7276);
            box(m, out, 7.2, -3, -0.2, 0.5, 6, 0.4, (int) (t * 30) % 2 == 0 ? 0x333333 : 0x777777);
            m.pop();
            for (int i = 1; i < 9; i++) box(m, out, x + i * 2 + 5, y + i * 2 + 5, 0, 1.4, 1.4, 1.4, 0xBBBBBB);
        } else {
            float e = t - hit;
            float scorch = smooth(e * 6);
            box(m, out, -7 * scorch, 0, -6 * scorch, 13 * scorch, 0.3, 12 * scorch, 0x2A1A0C);
            int[] colors = {0xFFD000, 0xFF6A00, 0xC81E00, 0x555555, 0x333333};
            double size = 3.2 * (1 - smooth(e / 2));
            for (int i = 0; i < 90; i++) {
                double a = i * 2.4, v = 6 + (i * 37) % 24, up = (i * 53) % 30;
                box(m, out, Math.cos(a) * v * e, Math.max(0, 8 + up * e - 18 * e * e), Math.sin(a) * v * e,
                        size, size, size, colors[i % 5]);
            }
        }
    }
}
