package dev.visualcustomizer;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.util.math.MathHelper;

/** Target card, watermark, FPS/ping and coordinates. Drag them while the chat is open. */
public final class Hud {
    private static final int[][] SIZES = {{TargetHUD.WIDTH, TargetHUD.HEIGHT}, {110, 18}, {100, 18}, {140, 18}};
    private static int dragged = -1;
    private static double grabX, grabY;

    private static boolean visible(int i) {
        ModConfig c = ModConfig.get();
        return new boolean[]{c.hudOn, c.watermark, c.infoHud, c.coordsHud}[i];
    }

    private static int[] position(int i) {
        var window = MinecraftClient.getInstance().getWindow();
        float[] p = ModConfig.get().hudPos[i];
        return new int[]{Math.round(p[0] * (window.getScaledWidth() - SIZES[i][0])),
                Math.round(p[1] * (window.getScaledHeight() - SIZES[i][1]))};
    }

    public static void render(DrawContext g) {
        var client = MinecraftClient.getInstance();
        if (client.player == null || client.options.hudHidden) return;
        boolean editing = client.currentScreen instanceof ChatScreen;
        if (!editing) dragged = -1;
        for (int i = 0; i < SIZES.length; i++) {
            if (!visible(i)) continue;
            int[] p = position(i);
            if (i == 0) {
                TargetHUD.render(g, p[0], p[1], editing);
            } else {
                String text = switch (i) {
                    case 1 -> "VisualCustomizer";
                    case 2 -> {
                        var entry = client.getNetworkHandler() == null ? null
                                : client.getNetworkHandler().getPlayerListEntry(client.player.getUuid());
                        yield client.getCurrentFps() + " FPS · " + (entry == null ? 0 : entry.getLatency()) + " ms";
                    }
                    default -> String.format("XYZ %d %d %d", client.player.getBlockX(),
                            client.player.getBlockY(), client.player.getBlockZ());
                };
                RenderUtils.rounded(g, p[0], p[1], SIZES[i][0], SIZES[i][1], 6, 0xB00A0A10);
                g.fill(p[0] + 5, p[1] + 5, p[0] + 7, p[1] + 13, 0xFF000000 | RenderUtils.COLORS[ModConfig.get().accent]);
                g.drawTextWithShadow(client.textRenderer, Fonts.of(text), p[0] + 11, p[1] + 5, 0xFFFFFF);
            }
            if (editing) g.drawBorder(p[0] - 1, p[1] - 1, SIZES[i][0] + 2, SIZES[i][1] + 2, 0x80FFFFFF);
        }
    }

    public static boolean press(double mx, double my) {
        for (int i = SIZES.length - 1; i >= 0; i--) {
            if (!visible(i)) continue;
            int[] p = position(i);
            if (mx >= p[0] && mx < p[0] + SIZES[i][0] && my >= p[1] && my < p[1] + SIZES[i][1]) {
                dragged = i;
                grabX = mx - p[0];
                grabY = my - p[1];
                return true;
            }
        }
        return false;
    }

    public static void drag(double mx, double my) {
        if (dragged < 0) return;
        var window = MinecraftClient.getInstance().getWindow();
        float[] p = ModConfig.get().hudPos[dragged];
        p[0] = MathHelper.clamp((float) (mx - grabX) / (window.getScaledWidth() - SIZES[dragged][0]), 0f, 1f);
        p[1] = MathHelper.clamp((float) (my - grabY) / (window.getScaledHeight() - SIZES[dragged][1]), 0f, 1f);
    }

    public static void release() {
        if (dragged >= 0) ModConfig.save();
        dragged = -1;
    }
}
