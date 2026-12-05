package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The native container click and drag state corresponding to 1.12's GuiContainer fields. */
@Mixin(AbstractContainerScreen.class)
public interface ContainerMouseStateAccess {
    @Accessor("skipNextRelease") boolean legacyconnector$skipNextRelease();
    @Accessor("skipNextRelease") void legacyconnector$skipNextRelease(boolean value);
    @Accessor("isQuickCrafting") boolean legacyconnector$quickCrafting();
    @Accessor("isQuickCrafting") void legacyconnector$quickCrafting(boolean value);
    @Accessor("quickCraftingButton") int legacyconnector$quickCraftingButton();
    @Accessor("quickCraftingButton") void legacyconnector$quickCraftingButton(int value);
}
