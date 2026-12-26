package dev.visualcustomizer.mixin;

import dev.visualcustomizer.ModConfig;
import net.minecraft.client.render.WeatherRendering;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** In 1.21.4 WorldRenderer delegates weather to WeatherRendering, so that is the target.
 *  Vanilla streaks are hidden; WorldSnowRenderer draws the flakes instead. */
@Mixin(WeatherRendering.class)
public abstract class WorldRendererMixin {
    @Inject(method = "getPrecipitationAt", at = @At("HEAD"), cancellable = true)
    private void visualcustomizer$hideVanilla(World world, BlockPos pos, CallbackInfoReturnable<Biome.Precipitation> cir) {
        if (ModConfig.get().worldSnow && world.getRegistryKey() == World.OVERWORLD) {
            cir.setReturnValue(Biome.Precipitation.NONE);
        }
    }
}
