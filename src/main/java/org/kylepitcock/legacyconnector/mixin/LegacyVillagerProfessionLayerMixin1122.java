package org.kylepitcock.legacyconnector.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.registry.VillagerRegistry;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.VillagerProfessionLayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.VillagerDataHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(VillagerProfessionLayer.class)
public abstract class LegacyVillagerProfessionLayerMixin1122 {
    @Inject(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V", at = @At("HEAD"), cancellable = true)
    private void legacyconnector$fullBodySkin(PoseStack pose, MultiBufferSource buffer, int light, LivingEntity entity,
            float limbSwing, float limbAmount, float partialTick, float age, float headYaw, float headPitch, CallbackInfo ci) {
        if (entity instanceof VillagerDataHolder holder && VillagerRegistry.mcc$legacySkin(holder.getVillagerData().getProfession()) != null) ci.cancel();
    }
}
