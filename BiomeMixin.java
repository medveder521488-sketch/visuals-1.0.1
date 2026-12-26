package dev.visualcustomizer.mixin;

import dev.visualcustomizer.ModConfig;
import net.minecraft.client.color.world.BiomeColors;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.BlockRenderView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Biome tint only. The server-side Biome class is deliberately left alone. */
@Mixin(BiomeColors.class)
public abstract class BiomeMixin {
    @Inject(method = "getGrassColor", at = @At("HEAD"), cancellable = true)
    private static void visualcustomizer$grass(BlockRenderView world, BlockPos pos, CallbackInfoReturnable<Integer> cir) {
        if (ModConfig.get().snowyColors) cir.setReturnValue(0xEAF4FA);
    }

    @Inject(method = "getFoliageColor", at = @At("HEAD"), cancellable = true)
    private static void visualcustomizer$foliage(BlockRenderView world, BlockPos pos, CallbackInfoReturnable<Integer> cir) {
        if (ModConfig.get().snowyColors) cir.setReturnValue(0xD5E8F0);
    }
}
