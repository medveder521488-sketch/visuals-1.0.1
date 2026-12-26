package dev.visualcustomizer;

import net.minecraft.client.gui.DrawContext;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public final class MenuSnowRenderer {
    private static final Random RANDOM = new Random();
    private static final List<float[]> FLAKES = new ArrayList<>(); // x, y (0..1), size, phase
    private static long last = System.nanoTime();

    public static void render(DrawContext context, int width, int height) {
        ModConfig cfg = ModConfig.get();
        long now = System.nanoTime();
        float dt = Math.min((now - last) / 1e9f, 0.05f);
        last = now;
        if (!cfg.menuSnow) return;

        while (FLAKES.size() < cfg.flakeCount) {
            FLAKES.add(new float[]{RANDOM.nextFloat(), RANDOM.nextFloat(),
                    1 + RANDOM.nextInt(3), RANDOM.nextFloat() * 6.28f});
        }
        while (FLAKES.size() > cfg.flakeCount) FLAKES.removeLast();

        for (float[] f : FLAKES) {
            f[1] += dt * cfg.fallSpeed * (0.04f + f[2] * 0.025f);
            f[3] += dt;
            if (f[1] > 1f) { f[1] = 0f; f[0] = RANDOM.nextFloat(); }
            context.getMatrices().push();
            // Sub-pixel translation gives smooth movement.
            context.getMatrices().translate(f[0] * width + (float) Math.sin(f[3]) * 4f, f[1] * height, 300f);
            context.fill(0, 0, (int) f[2], (int) f[2], 0xCCFFFFFF);
            context.getMatrices().pop();
        }
    }
}
