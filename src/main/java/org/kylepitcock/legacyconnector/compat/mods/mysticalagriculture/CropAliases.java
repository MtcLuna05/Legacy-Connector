package org.kylepitcock.legacyconnector.compat.mods.mysticalagriculture;

import java.util.List;
import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.item.Item;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import net.minecraft.core.registries.BuiltInRegistries;
import net.neoforged.fml.ModList;
import org.kylepitcock.legacyconnector.core.LegacyConfig;
import org.kylepitcock.legacyconnector.core.LegacyMods;
import org.kylepitcock.legacyconnector.v1_12_2.bridge.ItemBridge1122;
import org.kylepitcock.legacyconnector.v1_12_2.bridge.Vanilla1122;

/** Registry names moved by Mystical Agradditions when crop entries moved into Mystical Agriculture. */
public final class CropAliases {
    private static final String BASE = "mysticalagriculture", ADDON = "mysticalagradditions";
    private static final List<String> CROPS = List.of("nether_star", "dragon_egg", "awakened_draconium", "neutronium");
    private static final Map<Integer, String> STORAGE = Map.of(0, "insanium_block", 1, "insanium_ingot_block", 2, "insanium_coal_block");

    private CropAliases() {}

    public static Object lookup(ResourceLocation id, Class<?> type) {
        if (!BASE.equals(id.getNamespace()) && !ADDON.equals(id.getNamespace())) return null;
        // Hosted 1.12 mods also appear in NeoForge's ModList. The native crop API and these
        // aliases must only be used when both selected containers are native providers.
        if (!LegacyConfig.bridgeEnabled("crops1122") || !nativeProvider(ADDON) || !nativeProvider(BASE)) return null;
        String path = id.getPath();
        if (BASE.equals(id.getNamespace())) return path.equals("crafting") && type == Item.class ? Items.CRAFTING : null;
        if (path.equals("storage")) return type == Item.class ? Items.STORAGE : StorageBlockHolder.INSTANCE;
        String cropName = null;
        String suffix = null;
        for (String ending : List.of("_seeds", "_essence", "_crop")) {
            if (path.endsWith(ending)) {
                suffix = ending;
                cropName = path.substring(0, path.length() - ending.length());
                break;
            }
        }
        if (cropName == null) return null;
        if (cropName.equals("tier6_inferium")) cropName = "inferium";
        else if (!CROPS.contains(cropName)) return null;
        // Query the Crop API itself: registered crop blocks need not have block items or public standalone IDs.
        var crop = com.blakebr0.mysticalagriculture.registry.CropRegistry.getInstance().getCropByName(cropName);
        if (crop == null || !crop.isEnabled()) return null;
        if (type == Block.class && suffix.equals("_crop")) return Vanilla1122.standInBlock(crop.getCropBlock());
        if (type != Item.class) return null;
        return switch (suffix) {
            case "_seeds" -> Vanilla1122.itemForModern(crop.getSeedsItem());
            case "_essence" -> Vanilla1122.itemForModern(crop.getEssenceItem());
            default -> null;
        };
    }

    private static boolean nativeProvider(String modId) {
        var candidate = ModList.get().getModContainerById(modId).orElse(null);
        return isNativeProvider(candidate, LegacyMods.all().stream().map(record -> record.container).toList());
    }

    /** Containers of translated legacy mods are NeoForge containers too; mod ID presence alone is insufficient. */
    static boolean isNativeProvider(Object candidate, Iterable<?> legacyContainers) {
        if (candidate == null) return false;
        for (Object legacy : legacyContainers) if (candidate == legacy) return false;
        return true;
    }

    private static class VariantItem extends Item implements ItemBridge1122.NativeItemWithVariants {
        private final String namespace;
        private final Map<Integer, String> variants;
        VariantItem(String ns, String path, Map<Integer, String> variants) {
            namespace = ns;
            this.variants = variants;
            setRegistryName(ns, path);
            setHasSubtypes(true);
        }
        @Override public net.minecraft.world.item.Item nativeVariant(int meta) {
            String path = variants.get(meta);
            return path == null ? null : BuiltInRegistries.ITEM.getOptional(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(namespace, path)).orElse(null);
        }
    }

    private static class StorageBlock extends Block implements ItemBridge1122.NativeBlockWithVariants {
        StorageBlock() {
            super(Material.IRON);
            setRegistryName(ADDON, "storage");
            mcc$modern = BuiltInRegistries.BLOCK.getOptional(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(ADDON, STORAGE.get(0))).orElseThrow();
        }
        @Override public Item legacyItem() { return Items.STORAGE; }
        @Override public legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState getStateFromMeta(int meta) {
            String path = STORAGE.get(meta);
            if (path == null) return super.getStateFromMeta(meta);
            var block = BuiltInRegistries.BLOCK.getOptional(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(ADDON, path));
            return block.isPresent() ? Vanilla1122.standInBlock(block.get()).getDefaultState() : super.getStateFromMeta(meta);
        }
    }

    private static class Items {
        static final Item CRAFTING = new VariantItem(BASE, "crafting", Map.of(
                0, "inferium_essence", 1, "prudentium_essence", 2, "intermedium_essence",
                3, "superium_essence", 4, "supremium_essence", 5, "prosperity_shard"));
        static final Item STORAGE = new VariantItem(ADDON, "storage", CropAliases.STORAGE);
    }

    private static class StorageBlockHolder {
        static final Block INSTANCE = new StorageBlock();
    }
}
