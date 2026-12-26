package dev.visualcustomizer.mixin;

import dev.visualcustomizer.ModConfig;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @Inject(method = "showFloatingItem", at = @At("HEAD"), cancellable = true)
    private void visualcustomizer$disable(ItemStack stack, CallbackInfo ci) {
        if (!ModConfig.get().totemPop && stack.isOf(Items.TOTEM_OF_UNDYING)) ci.cancel();
    }

    // Scale around the screen centre. HEAD and RETURN keep push/pop balanced.
    @Inject(method = "renderFloatingItem", at = @At("HEAD"))
    private void visualcustomizer$push(DrawContext context, float delta, CallbackInfo ci) {
        float s = ModConfig.get().totemPopScale;
        float x = context.getScaledWindowWidth() / 2f, y = context.getScaledWindowHeight() / 2f;
        context.getMatrices().push();
        context.getMatrices().translate(x, y, 0f);
        context.getMatrices().scale(s, s, 1f);
        context.getMatrices().translate(-x, -y, 0f);
    }

    @Inject(method = "renderFloatingItem", at = @At("RETURN"))
    private void visualcustomizer$pop(DrawContext context, float delta, CallbackInfo ci) {
        context.getMatrices().pop();
    }
}
