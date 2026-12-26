package dev.visualcustomizer.mixin;

import dev.visualcustomizer.ModConfig;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import net.minecraft.util.math.RotationAxis;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import dev.visualcustomizer.Catalog;
import dev.visualcustomizer.CosmeticFeature;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ModelTransformationMode;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HeldItemRenderer.class)
public abstract class HeldItemRendererMixin {
    @Redirect(method = "renderFirstPersonItem", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/render/item/HeldItemRenderer;renderItem(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/item/ItemStack;Lnet/minecraft/item/ModelTransformationMode;ZLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V"))
    private void visualcustomizer$voxelSword(HeldItemRenderer self, LivingEntity entity, ItemStack stack,
            ModelTransformationMode mode, boolean leftHanded, MatrixStack matrices, VertexConsumerProvider consumers, int light) {
        int skin = ModConfig.get().swordSkin;
        if (skin == 0 || !stack.isIn(ItemTags.SWORDS)) {
            self.renderItem(entity, stack, mode, leftHanded, matrices, consumers, light);
            return;
        }
        // Same placement as the vanilla "handheld" first-person model.
        matrices.push();
        matrices.translate((leftHanded ? -1.13f : 1.13f) / 16f, 3.2f / 16f, 1.13f / 16f);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-90f));
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(25f));
        matrices.scale(0.68f, 0.68f, 0.68f);
        matrices.translate(-0.5f, -0.5f, -0.5f);
        CosmeticFeature.boxes(consumers.getBuffer(RenderLayer.getDebugQuads()), matrices, Catalog.swordBoxes(skin, true));
        matrices.pop();
    }

    @Inject(method = "renderFirstPersonItem", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/render/item/HeldItemRenderer;renderItem(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/item/ItemStack;Lnet/minecraft/item/ModelTransformationMode;ZLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V"))
    private void visualcustomizer$transform(AbstractClientPlayerEntity player, float tickDelta, float pitch, Hand hand,
            float swingProgress, ItemStack item, float equipProgress, MatrixStack matrices,
            VertexConsumerProvider consumers, int light, CallbackInfo ci) {
        ModConfig.Viewmodel v = item.isIn(ItemTags.SWORDS) ? ModConfig.get().sword
                : item.isOf(Items.TOTEM_OF_UNDYING) ? ModConfig.get().totem : null;
        if (v == null) return;
        Arm arm = hand == Hand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
        int side = arm == Arm.RIGHT ? 1 : -1;
        matrices.translate(v.x * side, v.y, v.z);
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(v.pitch));
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(v.yaw * side));
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(v.roll * side));
        matrices.scale(v.scale, v.scale, v.scale);
    }
}
