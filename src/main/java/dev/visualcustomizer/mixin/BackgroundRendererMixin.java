package dev.visualcustomizer.mixin;

import dev.visualcustomizer.ModConfig;
import net.minecraft.block.enums.CameraSubmersionType;
import net.minecraft.client.render.BackgroundRenderer;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.Fog;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BackgroundRenderer.class)
public abstract class BackgroundRendererMixin {
    @Inject(method = "applyFog", at = @At("RETURN"), cancellable = true)
    private static void visualcustomizer$fog(Camera camera, BackgroundRenderer.FogType type, Vector4f color,
            float viewDistance, boolean thick, float tickDelta, CallbackInfoReturnable<Fog> cir) {
        ModConfig c = ModConfig.get();
        // Water, lava and powder snow keep their own fog.
        if (!c.fog || camera.getSubmersionType() != CameraSubmersionType.NONE) return;
        Fog old = cir.getReturnValue();
        boolean terrain = type == BackgroundRenderer.FogType.FOG_TERRAIN;
        float start = terrain ? c.fogStart : old.start();
        float end = terrain ? Math.max(c.fogEnd, c.fogStart + 1f) : old.end();
        cir.setReturnValue(new Fog(start, end, old.shape(), (c.fogColor >> 16 & 255) / 255f,
                (c.fogColor >> 8 & 255) / 255f, (c.fogColor & 255) / 255f, 1f));
    }
}
