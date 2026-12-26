package dev.visualcustomizer;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Util;
import net.minecraft.util.math.Vec3d;

public final class TargetESP {
    private static LivingEntity target;
    private static long lastSeen;

    /** The entity under the crosshair or last hit; kept for two seconds. */
    public static LivingEntity target() {
        var client = MinecraftClient.getInstance();
        if (target == null || client.player == null) return null;
        boolean valid = target.isAlive() && !target.isInvisible() && target.getWorld() == client.world
                && client.player.distanceTo(target) < 8f && Util.getMeasuringTimeMs() - lastSeen < 2000;
        return valid ? target : null;
    }

    public static void mark(LivingEntity entity) {
        target = entity;
        lastSeen = Util.getMeasuringTimeMs();
    }

    public static void tick(MinecraftClient client) {
        if (client.targetedEntity instanceof LivingEntity living) mark(living);
    }

    public static void render(WorldRenderContext context) {
        ModConfig c = ModConfig.get();
        LivingEntity entity = target();
        MatrixStack matrices = context.matrixStack();
        if (!c.espOn || entity == null || matrices == null) return;
        Vec3d pos = entity.getLerpedPos(context.tickCounter().getTickDelta(false))
                .subtract(context.camera().getPos());
        double time = Util.getMeasuringTimeMs() / 1000.0 * c.espSpeed;
        double height = entity.getHeight() * (0.5 + 0.45 * Math.sin(time * 2.4));
        int color = entity.hurtTime > 0 ? 0xFF2838 : RenderUtils.COLORS[c.accent];

        matrices.push();
        matrices.translate(pos.x, pos.y + height, pos.z);
        RenderUtils.glowRing(matrices.peek().getPositionMatrix(),
                entity.getWidth() * 0.9f * c.espRadius, (float) (time * 2), color);
        matrices.pop();
    }
}
