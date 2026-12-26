package dev.visualcustomizer.mixin;

import dev.visualcustomizer.ModConfig;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientWorld.class)
public abstract class ClientWorldMixin {
    @Inject(method = "getSkyColor", at = @At("HEAD"), cancellable = true)
    private void visualcustomizer$sky(Vec3d camera, float delta, CallbackInfoReturnable<Integer> cir) {
        ModConfig c = ModConfig.get();
        if (c.skyTint) cir.setReturnValue(0xFF000000 | c.skyR << 16 | c.skyG << 8 | c.skyB);
    }
}
