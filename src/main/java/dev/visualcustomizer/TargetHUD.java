package dev.visualcustomizer;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;

public final class TargetHUD {
    public static final int WIDTH = 120, HEIGHT = 44;
    private static LivingEntity shown;
    private static float anim, health = 1f;
    private static long last = System.nanoTime();

    public static void render(DrawContext g, int x, int y, boolean editing) {
        var client = MinecraftClient.getInstance();
        long now = System.nanoTime();
        float dt = Math.min((now - last) / 1e9f, 0.05f);
        last = now;

        LivingEntity target = TargetESP.target();
        if (target == null && editing) target = client.player; // sample card while arranging
        if (target != null && target != shown) {
            shown = target;
            health = MathHelper.clamp(target.getHealth() / target.getMaxHealth(), 0f, 1f);
        }
        anim = MathHelper.lerp(Math.min(1f, dt * 10f), anim, target != null ? 1f : 0f);
        if (shown == null || anim < 0.05f) return;
        health = MathHelper.lerp(Math.min(1f, dt * 6f), health,
                MathHelper.clamp(shown.getHealth() / shown.getMaxHealth(), 0f, 1f));

        float scale = 0.8f + 0.2f * anim;
        g.getMatrices().push();
        g.getMatrices().translate(x + WIDTH / 2f, y + HEIGHT / 2f, 0f);
        g.getMatrices().scale(scale, scale, 1f);
        g.getMatrices().translate(-x - WIDTH / 2f, -y - HEIGHT / 2f, 0f);
        card(g, shown, x, y, health, anim);
        g.getMatrices().pop();
    }

    private static void card(DrawContext g, LivingEntity e, int x, int y, float fill, float alpha) {
        var client = MinecraftClient.getInstance();
        var font = client.textRenderer;
        RenderUtils.rounded(g, x, y, WIDTH, HEIGHT, 7, RenderUtils.argb(alpha * 0.7f, 0x0A0A10));
        int white = RenderUtils.argb(Math.max(alpha, 0.05f), 0xFFFFFF);

        if (e instanceof AbstractClientPlayerEntity player) {
            PlayerSkinDrawer.draw(g, player.getSkinTextures(), x + 6, y + 6, 28, white);
        } else if (alpha > 0.95f) { // live mob model, clipped to its head
            int size = (int) (22f / Math.max(0.5f, e.getWidth()));
            int centre = y + 20 + (int) ((e.getStandingEyeHeight() - e.getHeight() / 2f) * size);
            g.enableScissor(x + 6, y + 6, x + 34, y + 34);
            InventoryScreen.drawEntity(g, x - 30, centre - 60, x + 70, centre + 60, size, 0f, x + 20, centre, e);
            g.disableScissor();
        }
        float distance = client.player == null ? 0f : client.player.distanceTo(e);
        g.drawTextWithShadow(font, Fonts.fit(font, e.getName().getString(), 76), x + 40, y + 7, white);
        g.drawTextWithShadow(font, Fonts.of(String.format("%.1f м · %d HP", distance, MathHelper.ceil(e.getHealth()))),
                x + 40, y + 19, RenderUtils.argb(Math.max(alpha, 0.05f), 0xB8B8C0));
        int barY = y + HEIGHT - 8;
        g.fill(x + 6, barY, x + WIDTH - 6, barY + 4, RenderUtils.argb(alpha * 0.2f, 0xFFFFFF));
        g.fill(x + 6, barY, x + 6 + (int) ((WIDTH - 12) * fill), barY + 4,
                RenderUtils.argb(alpha, RenderUtils.COLORS[ModConfig.get().accent]));
    }
}
