package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.registry.VillagerRegistry;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.VillagerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.Villager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Legacy villager skins predate the modern hat and hat-rim geometry. */
@Mixin(LivingEntityRenderer.class)
public abstract class LegacyVillagerModelHatMixin1122 {
    @WrapOperation(method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/EntityModel;renderToBuffer(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;III)V"))
    private void legacyconnector$hideModernHat(EntityModel<?> model, PoseStack pose, VertexConsumer vertex, int light, int overlay,
            int color, Operation<Void> original, LivingEntity entity, float yaw, float partialTick, PoseStack outerPose,
            MultiBufferSource buffer, int packedLight) {
        if (!(entity instanceof Villager villager) || !(model instanceof VillagerModel<?> villagerModel)
                || VillagerRegistry.mcc$legacySkin(villager.getVillagerData().getProfession()) == null) {
            original.call(model, pose, vertex, light, overlay, color);
            return;
        }
        ModelPart head = villagerModel.root().getChild("head");
        if (!head.hasChild("hat")) {
            original.call(model, pose, vertex, light, overlay, color);
            return;
        }
        ModelPart hat = head.getChild("hat");
        boolean wasVisible = hat.visible;
        try {
            hat.visible = false;
            original.call(model, pose, vertex, light, overlay, color);
        } finally {
            hat.visible = wasVisible;
        }
    }
}
