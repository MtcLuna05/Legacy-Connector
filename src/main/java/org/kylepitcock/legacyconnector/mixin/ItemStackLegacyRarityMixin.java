package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import org.kylepitcock.legacyconnector.v1_12_2.adapter.ItemRarity1122;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemStack.class)
public abstract class ItemStackLegacyRarityMixin {
    @Inject(method = "getRarity", at = @At("HEAD"), cancellable = true)
    private void legacyconnector$legacyRarity(CallbackInfoReturnable<Rarity> cir) {
        Rarity rarity = ItemRarity1122.rarity((ItemStack) (Object) this);
        if (rarity != null) cir.setReturnValue(rarity);
    }
}
