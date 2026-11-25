package legacyconnector.v1_12_2.blusunrize.immersiveengineering.api.tool;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;
import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.item.Item;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.item.crafting.Ingredient;
import legacyconnector.v1_12_2.net.minecraftforge.oredict.OreIngredient;
import net.minecraft.core.registries.BuiltInRegistries;
import org.kylepitcock.legacyconnector.v1_12_2.bridge.StatesBridge1122;
import org.kylepitcock.legacyconnector.v1_12_2.bridge.RecipeBridge1122;
import org.kylepitcock.legacyconnector.v1_12_2.bridge.Stacks1122;

/** A standard 1.12 crop registration becomes a recipe for the native garden cloche. */
public class BelljarHandler {
    public static final DefaultPlantHandler cropHandler = new DefaultPlantHandler();
    private static final Map<String, byte[]> RECIPES = new LinkedHashMap<>();
    private static long revision;

    public static synchronized long revision() { return revision; }

    public static synchronized void generate(Map<String, Supplier<byte[]>> out) {
        RECIPES.forEach((path, json) -> out.put(path, () -> json));
    }

    public static class DefaultPlantHandler {
        public void register(ItemStack seed, ItemStack[] outputs, Object soil, IBlockState... renderStates) {
            if (renderStates.length != 1) throw new IllegalArgumentException("Native crop renderer needs one crop state");
            var plant = StatesBridge1122.toModern(renderStates[0]).getBlock();
            if (!(plant instanceof net.minecraft.world.level.block.CropBlock))
                throw new IllegalArgumentException("Cloche crop renderer needs a registered CropBlock: " + plant);
            Ingredient base;
            if (soil instanceof ItemStack stack) base = Ingredient.fromStacks(stack);
            else if (soil instanceof Item item) base = Ingredient.fromItems(item);
            else if (soil instanceof Block block) base = Ingredient.fromStacks(new ItemStack(block));
            else if (soil instanceof String ore) base = new OreIngredient(ore);
            else throw new IllegalArgumentException("Unsupported cloche soil: " + soil);
            var seedIngredient = RecipeBridge1122.ingredient(Ingredient.fromStacks(seed));
            var soilIngredient = RecipeBridge1122.ingredient(base);
            if (seedIngredient == null || soilIngredient == null || outputs.length == 0)
                throw new IllegalArgumentException("Missing native cloche seed, soil or output for " + seed);
            var json = new JsonObject();
            json.addProperty("type", "immersiveengineering:cloche");
            json.add("input", seedIngredient);
            json.add("soil", soilIngredient);
            var results = new JsonArray();
            for (var stack : outputs) results.add(RecipeBridge1122.result(stack));
            json.add("results", results);
            // DefaultPlantHandler.getGrowthStep grew by 0.003125 per tick before fertilizer and config modifiers.
            json.addProperty("time", 320);
            var render = new JsonObject();
            render.addProperty("type", "immersiveengineering:crop");
            render.addProperty("block", BuiltInRegistries.BLOCK.getKey(plant).toString());
            json.add("render", render);
            var id = BuiltInRegistries.ITEM.getKey(Stacks1122.toModern(seed).getItem());
            synchronized (BelljarHandler.class) {
                // In 1.12 register replaces the previous output/soil mapping for this seed.
                RECIPES.put("data/legacyconnector/recipe/cloche_1122/" + id.getNamespace() + "/" + id.getPath() + ".json",
                        json.toString().getBytes(StandardCharsets.UTF_8));
                revision++;
            }
        }
    }
}
