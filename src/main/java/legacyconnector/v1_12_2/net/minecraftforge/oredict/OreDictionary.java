package legacyconnector.v1_12_2.net.minecraftforge.oredict;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.item.Item;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.util.NonNullList;
import legacyconnector.v1_12_2.net.minecraftforge.common.MinecraftForge;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.eventhandler.Event;

/** The 1.12.2 ore dictionary: names to stacks (metadata {@link #WILDCARD_VALUE} matches any). */
public class OreDictionary {
    public static final int WILDCARD_VALUE = Short.MAX_VALUE;
    /** The list returned for names nobody registered (shared; mods compare against it). */
    public static final NonNullList<ItemStack> EMPTY_LIST = NonNullList.create();

    private static final List<String> idToName = new ArrayList<>();
    private static final Map<String, Integer> nameToId = new HashMap<>();
    // Older Connector builds exposed these names to reflective consumers.
    private static final List<String> ID_TO_NAME = idToName;
    private static final Map<String, Integer> NAME_TO_ID = nameToId;
    /** Index = ore id, like Forge's field of the same name (mods remove an ore by reflection: RebornCore's OreUtil.remove replaces the list at the id). */
    private static final List<NonNullList<ItemStack>> idToStack = new ArrayList<>();
    // Forge exposes the same backing ore lists in two independently indexed tables.
    private static final List<NonNullList<ItemStack>> idToStackUn = new ArrayList<>();
    private static final Map<Integer, List<Integer>> stackToId = new HashMap<>();
    /** Items added from migration rows; an explicit legacy registration replaces these fallbacks. */
    private static final Map<String, List<ItemStack>> MIGRATED = new HashMap<>();

    static {
        VanillaOres.register();
    }

    public static synchronized int getOreID(String name) {
        Integer id = nameToId.get(name);
        if (id == null) {
            id = idToName.size();
            idToName.add(name);
            nameToId.put(name, id);
            NonNullList<ItemStack> stacks = NonNullList.create();
            idToStack.add(stacks);
            idToStackUn.add(stacks);
        }
        return id;
    }

    public static synchronized void rebakeMap() {
        stackToId.clear();
        for (int id = 0; id < idToStack.size(); id++) {
            for (ItemStack stack : idToStack.get(id)) {
                if (!stack.isEmpty()) indexStack(id, stack);
            }
        }
    }

    private static void indexStack(int oreId, ItemStack stack) {
        int key = Item.getIdFromItem(stack.getItem());
        int damage = stack.getItemDamage();
        if (damage != WILDCARD_VALUE) key |= (damage + 1) << 16;
        List<Integer> ids = stackToId.computeIfAbsent(key, unused -> new ArrayList<>());
        if (!ids.contains(oreId)) ids.add(oreId);
    }

    public static synchronized String getOreName(int id) {
        return id >= 0 && id < idToName.size() ? idToName.get(id) : "Unknown";
    }

    public static synchronized String[] getOreNames() {
        return idToName.toArray(new String[0]);
    }

    public static synchronized boolean doesOreNameExist(String name) {
        return nameToId.containsKey(name);
    }

    public static synchronized int[] getOreIDs(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return new int[0];
        List<Integer> ids = new ArrayList<>();
        for (int oreId = 0; oreId < idToStack.size(); oreId++) {
            for (ItemStack ore : idToStack.get(oreId)) {
                if (!ore.isEmpty() && itemMatches(ore, stack, false)) {
                    ids.add(oreId);
                    break;
                }
            }
        }
        int[] out = new int[ids.size()];
        for (int i = 0; i < out.length; i++) out[i] = ids.get(i);
        return out;
    }

    public static synchronized NonNullList<ItemStack> getOres(String name) {
        return getOres(name, true);
    }

    public static NonNullList<ItemStack> getOres(String name, boolean alwaysCreateEntry) {
        Integer id;
        synchronized (OreDictionary.class) {
            id = alwaysCreateEntry ? Integer.valueOf(getOreID(name)) : nameToId.get(name);
        }
        if (id == null && !org.kylepitcock.legacyconnector.v1_12_2.bridge.OreDictionaryMigrations1122.hasAliases(name)) return EMPTY_LIST;
        if (id == null) id = getOreID(name);
        NonNullList<ItemStack> entries = getOres(id);
        if (entries.isEmpty()) org.kylepitcock.legacyconnector.v1_12_2.bridge.OreDictionaryMigrations1122.populate(name, entries);
        return entries;
    }

    public static synchronized NonNullList<ItemStack> getOres(Integer id) {
        return id != null && id >= 0 && id < idToStackUn.size() ? idToStackUn.get(id) : EMPTY_LIST;
    }

    public static boolean itemMatches(ItemStack target, ItemStack input, boolean strict) {
        if (input.isEmpty() && !target.isEmpty() || !input.isEmpty() && target.isEmpty()) return false;
        return target.getItem() == input.getItem()
                && (target.getMetadata() == WILDCARD_VALUE || target.getMetadata() == input.getMetadata() || (input.getMetadata() == WILDCARD_VALUE && !strict));
    }

    public static boolean containsMatch(boolean strict, List<ItemStack> inputs, ItemStack... targets) {
        for (ItemStack input : inputs) for (ItemStack target : targets) if (itemMatches(target, input, strict)) return true;
        return false;
    }

    public static void registerOre(String name, Item ore) {
        registerOre(name, new ItemStack(ore));
    }

    public static void registerOre(String name, Block ore) {
        registerOre(name, new ItemStack(ore));
    }

    public static void registerOre(String name, ItemStack ore) {
        if (ore == null || ore.isEmpty()) return;
        int id = getOreID(name);
        ItemStack stored;
        synchronized (OreDictionary.class) {
            removeMigrated(name, id);
            for (ItemStack have : idToStack.get(id)) if (ItemStack.areItemsEqual(have, ore)) return;
            stored = ore.copy();
            indexStack(id, stored);
            idToStack.get(id).add(stored);
        }
        MinecraftForge.EVENT_BUS.post(new OreRegisterEvent(name, stored));
    }

    /** Adds a synthetic migration fallback and indexes it like a normal OreDict member. */
    public static synchronized void mcc$indexMigrated(String name, ItemStack stack) {
        int id = getOreID(name);
        for (ItemStack have : idToStack.get(id)) if (ItemStack.areItemsEqual(have, stack)) return;
        ItemStack stored = stack.copy();
        idToStack.get(id).add(stored);
        indexStack(id, stored);
        MIGRATED.computeIfAbsent(name, unused -> new ArrayList<>()).add(stored);
        MinecraftForge.EVENT_BUS.post(new OreRegisterEvent(name, stored));
    }

    private static void removeMigrated(String name, int id) {
        List<ItemStack> migrated = MIGRATED.remove(name);
        if (migrated == null || id < 0 || id >= idToStack.size()) return;
        var entries = idToStack.get(id);
        entries.removeIf(entry -> migrated.stream().anyMatch(old -> old.getItem() == entry.getItem()
                && old.getMetadata() == entry.getMetadata()));
        rebakeMap();
    }

    public static synchronized Map<String, List<ItemStack>> mcc$registrations() {
        Map<String, List<ItemStack>> out = new LinkedHashMap<>();
        for (int i = 0; i < idToStack.size(); i++) {
            List<ItemStack> live = new ArrayList<>();
            for (ItemStack s : idToStack.get(i)) if (!s.isEmpty()) live.add(s);
            out.put(idToName.get(i), live);
        }
        return out;
    }

    public static class OreRegisterEvent extends Event {
        private final String name;
        private final ItemStack ore;

        public OreRegisterEvent(String name, ItemStack ore) {
            this.name = name;
            this.ore = ore;
        }

        public String getName() {
            return name;
        }

        public ItemStack getOre() {
            return ore;
        }
    }

    /** Forge's NonNullList form of {@link #containsMatch(boolean, List, ItemStack...)}. */
    public static boolean containsMatch(boolean strict, legacyconnector.v1_12_2.net.minecraft.util.NonNullList<ItemStack> inputs, ItemStack... targets) {
        return containsMatch(strict, (List<ItemStack>) inputs, targets);
    }
}
