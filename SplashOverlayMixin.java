package dev.visualcustomizer.mixin;

import dev.visualcustomizer.ModConfig;
import dev.visualcustomizer.PackTextureManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.SplashOverlay;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.math.MathHelper;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SplashOverlay.class)
public abstract class SplashOverlayMixin {
    @Shadow @Final private MinecraftClient client;
    @Shadow private float progress;
    @Shadow private long reloadCompleteTime;

    // Paints over the vanilla splash after it has run, so its reload logic stays untouched.
    @Inject(method = "render", at = @At("TAIL"))
    private void visualcustomizer$render(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        ModConfig cfg = ModConfig.get();
        if (!cfg.customLoading) return;
        float done = reloadCompleteTime > -1L ? (Util.getMeasuringTimeMs() - reloadCompleteTime) / 1000f : -1f;
        float alpha = 1f - MathHelper.clamp(done - 1f, 0f, 1f);
        if (alpha <= 0f) return;
        int a = (int) (alpha * 255) << 24;
        int w = client.getWindow().getScaledWidth();
        int h = client.getWindow().getScaledHeight();

        context.draw(); // flush vanilla layers first
        context.getMatrices().push();
        context.getMatrices().translate(0f, 0f, 200f);
        context.fill(0, 0, w, h, a | cfg.loadingColor);

        Identifier logo = PackTextureManager.logo();
        if (logo != null) {
            int tw = PackTextureManager.logoWidth(), th = PackTextureManager.logoHeight();
            float fit = Math.min(Math.min(cfg.logoWidth, w * 0.8f) / tw, h * 0.5f / th);
            int dw = (int) (tw * fit), dh = (int) (th * fit);
            context.drawTexture(RenderLayer::getGuiTextured, logo, (w - dw) / 2, (h - dh) / 2,
                    0f, 0f, dw, dh, tw, th, tw, th, a | 0xFFFFFF);
        }

        int barW = Math.min(w / 2, 240), x = (w - barW) / 2, y = (int) (h * 0.82f);
        context.fill(x, y, x + barW, y + 8, a | 0xFFFFFF);
        context.fill(x + 1, y + 1, x + barW - 1, y + 7, a | cfg.loadingColor);
        context.fill(x + 2, y + 2, x + 2 + (int) ((barW - 4) * progress), y + 6, a | 0xFFFFFF);
        context.getMatrices().pop();
        context.draw();
    }
}
