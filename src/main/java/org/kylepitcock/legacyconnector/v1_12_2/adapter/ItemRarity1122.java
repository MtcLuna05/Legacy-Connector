package org.kylepitcock.legacyconnector.v1_12_2.adapter;

import legacyconnector.v1_12_2.net.minecraft.item.Item;
import legacyconnector.v1_12_2.net.minecraft.util.text.TextFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import org.kylepitcock.legacyconnector.v1_12_2.bridge.Stacks1122;

/** Resolve a legacy item's stack-sensitive rarity without changing modern item components. */
public final class ItemRarity1122 {
    private ItemRarity1122() {}

    private static final ClassValue<Boolean> OVERRIDES = new ClassValue<>() {
        @Override protected Boolean computeValue(Class<?> type) {
            try {
                Class<?> stack = legacyconnector.v1_12_2.net.minecraft.item.ItemStack.class;
                return type.getMethod("getRarity", stack).getDeclaringClass() != Item.class
                        || type.getMethod("getForgeRarity", stack).getDeclaringClass() != Item.class;
            } catch (ReflectiveOperationException | LinkageError e) {
                return false;
            }
        }
    };
    private static final ThreadLocal<Boolean> ACTIVE = ThreadLocal.withInitial(() -> false);

    /** Null leaves vanilla's component and enchantment behavior intact. */
    public static Rarity rarity(ItemStack stack) {
        if (stack == null || stack.isEmpty() || ACTIVE.get() || stack.getComponentsPatch().get(DataComponents.RARITY) != null) return null;
        Item legacy;
        if (stack.getItem() instanceof Legacy1122Item item) legacy = item.legacy();
        else if (stack.getItem() instanceof Legacy1122BlockItem item) legacy = item.legacy();
        else return null;
        if (legacy == null || !OVERRIDES.get(legacy.getClass())) return null;
        ACTIVE.set(true);
        try {
            var rarity = legacy.getForgeRarity(Stacks1122.fromModern(stack));
            if (rarity == null) return null;
            TextFormatting color = rarity.getColor();
            if (color == null) return null;
            return switch (color) {
                case WHITE -> Rarity.COMMON;
                case YELLOW -> Rarity.UNCOMMON;
                case AQUA -> Rarity.RARE;
                case LIGHT_PURPLE -> Rarity.EPIC;
                default -> null;
            };
        } catch (RuntimeException | LinkageError e) {
            return null;
        } finally {
            ACTIVE.remove();
        }
    }
}
