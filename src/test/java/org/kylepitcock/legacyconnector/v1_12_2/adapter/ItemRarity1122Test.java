package org.kylepitcock.legacyconnector.v1_12_2.adapter;

import static org.junit.jupiter.api.Assertions.*;
import java.util.List;
import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.item.EnumRarity;
import legacyconnector.v1_12_2.net.minecraft.item.Item;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import net.minecraft.SharedConstants;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.CustomData;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class ItemRarity1122Test {
    private static Legacy1122Item dynamic;
    private static Legacy1122Item plain;
    private static Legacy1122BlockItem block;

    @BeforeAll static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        var registry = (net.minecraft.core.MappedRegistry<net.minecraft.world.item.Item>) net.minecraft.core.registries.BuiltInRegistries.ITEM;
        registry.unfreeze();
        dynamic = new Legacy1122Item(new Dynamic(), 0, new net.minecraft.world.item.Item.Properties());
        plain = new Legacy1122Item(new Item(), 0, new net.minecraft.world.item.Item.Properties());
        block = new Legacy1122BlockItem(new Dynamic(), 0, net.minecraft.world.level.block.Blocks.STONE,
                new net.minecraft.world.item.Item.Properties());
        net.minecraft.core.Registry.register(net.minecraft.core.registries.BuiltInRegistries.ITEM, "test:dynamic", dynamic);
        net.minecraft.core.Registry.register(net.minecraft.core.registries.BuiltInRegistries.ITEM, "test:plain", plain);
        net.minecraft.core.Registry.register(net.minecraft.core.registries.BuiltInRegistries.ITEM, "test:block", block);
        registry.freeze();
    }

    static class Dynamic extends Item {
        @Override public EnumRarity getRarity(ItemStack stack) {
            return stack.getTagCompound() != null && stack.getTagCompound().getBoolean("special") ? EnumRarity.EPIC : EnumRarity.UNCOMMON;
        }
    }

    @Test void honorsStackDataAndModernComponentOverrides() {
        var stack = new net.minecraft.world.item.ItemStack(dynamic);
        assertEquals(Rarity.UNCOMMON, ItemRarity1122.rarity(stack));
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putBoolean("special", true));
        assertEquals(Rarity.EPIC, ItemRarity1122.rarity(stack));
        stack.set(DataComponents.RARITY, Rarity.RARE);
        assertNull(ItemRarity1122.rarity(stack));
        assertEquals(Rarity.RARE, stack.getRarity());
    }

    @Test void supportsBlockItemsAndLeavesOrdinaryItemsAlone() {
        assertEquals(Rarity.UNCOMMON, ItemRarity1122.rarity(new net.minecraft.world.item.ItemStack(block)));
        assertNull(ItemRarity1122.rarity(new net.minecraft.world.item.ItemStack(plain)));
        assertNull(ItemRarity1122.rarity(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STONE)));
    }
}
