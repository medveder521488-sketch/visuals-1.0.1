package dev.visualcustomizer.mixin;

import dev.visualcustomizer.Catalog;
import dev.visualcustomizer.ModConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.util.SkinTextures;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractClientPlayerEntity.class)
public abstract class PlayerSkinMixin {
    @Inject(method = "getSkinTextures", at = @At("RETURN"), cancellable = true)
    private void visualcustomizer$skin(CallbackInfoReturnable<SkinTextures> cir) {
        int skin = ModConfig.get().skin;
        if (skin == 0 || (Object) this != MinecraftClient.getInstance().player) return;
        SkinTextures old = cir.getReturnValue();
        cir.setReturnValue(new SkinTextures(Catalog.skin(skin), null, old.capeTexture(), old.elytraTexture(),
                SkinTextures.Model.WIDE, true));
    }
}
