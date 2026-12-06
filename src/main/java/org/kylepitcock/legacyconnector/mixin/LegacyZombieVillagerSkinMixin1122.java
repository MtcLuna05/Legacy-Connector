package org.kylepitcock.legacyconnector.mixin;

import legacyconnector.v1_12_2.net.minecraftforge.fml.common.registry.VillagerRegistry;
import net.minecraft.client.renderer.entity.ZombieVillagerRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.monster.ZombieVillager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ZombieVillagerRenderer.class)
public abstract class LegacyZombieVillagerSkinMixin1122 {
    @Inject(method = "getTextureLocation(Lnet/minecraft/world/entity/monster/ZombieVillager;)Lnet/minecraft/resources/ResourceLocation;", at = @At("HEAD"), cancellable = true)
    private void legacyconnector$skin(ZombieVillager entity, CallbackInfoReturnable<ResourceLocation> result) {
        var profession = VillagerRegistry.mcc$legacySkin(entity.getVillagerData().getProfession());
        if (profession != null) result.setReturnValue(profession.getZombieSkin().mcc$modern());
    }
}
