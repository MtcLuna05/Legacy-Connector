package org.kylepitcock.legacyconnector.mixin;

import legacyconnector.v1_12_2.net.minecraftforge.fml.common.registry.VillagerRegistry;
import net.minecraft.client.renderer.entity.VillagerRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.npc.Villager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(VillagerRenderer.class)
public abstract class LegacyVillagerSkinMixin1122 {
    @Inject(method = "getTextureLocation(Lnet/minecraft/world/entity/npc/Villager;)Lnet/minecraft/resources/ResourceLocation;", at = @At("HEAD"), cancellable = true)
    private void legacyconnector$skin(Villager entity, CallbackInfoReturnable<ResourceLocation> result) {
        var profession = VillagerRegistry.mcc$legacySkin(entity.getVillagerData().getProfession());
        if (profession != null) result.setReturnValue(profession.getSkin().mcc$modern());
    }
}
