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
    private static final List<NonNullList<ItemStack>> idToStack = new OreLists();
    // Forge exposes the same backing ore lists in two independently indexed tables.
    private static final List<NonNullList<ItemStack>> idToStackUn = new ArrayList<>();
    private static final Map<Integer, List<Integer>> stackToId = new HashMap<>();
    /** Items added from migration rows; an explicit legacy registration replaces these fallbacks. */
    private static final Map<String, List<ItemStack>> MIGRATED = new HashMap<>();

    /** Candidate ore IDs by the legacy item's identity. Values are ordered by ore ID. */
    private record Candidates(java.util.IdentityHashMap<Item, int[]> byItem, int[] foreignLists,
            java.util.Set<ItemStack> watchedStacks, int tableVersion) {}
    private static Candidates candidates;

    /** A mod may replace these lists reflectively; only lists we create can signal changes. */
    private static final class LiveOres extends NonNullList<ItemStack> {
        private int structuralVersion;
        @Override public ItemStack set(int i, ItemStack value) {
            synchronized (OreDictionary.class) { ItemStack old = super.set(i, value); candidates = null; return old; }
        }
        @Override public void add(int i, ItemStack value) {
            synchronized (OreDictionary.class) { super.add(i, value); structuralVersion++; candidates = null; }
        }
        @Override public ItemStack remove(int i) {
            synchronized (OreDictionary.class) { ItemStack old = super.remove(i); structuralVersion++; candidates = null; return old; }
        }
        @Override public void clear() {
            synchronized (OreDictionary.class) { super.clear(); candidates = null; }
        }
        // A legacy optimization mixin may replace NonNullList's iterators with
        // direct delegate iterators. Keep all public mutations observable here.
        @Override public java.util.Iterator<ItemStack> iterator() { return listIterator(0); }
        @Override public java.util.ListIterator<ItemStack> listIterator() { return listIterator(0); }
        @Override public java.util.ListIterator<ItemStack> listIterator(int start) {
            if (start < 0 || start > size()) throw new IndexOutOfBoundsException(start);
            return new java.util.ListIterator<>() {
                private int cursor = start, last = -1, expected = structuralVersion;
                private void check() { if (expected != structuralVersion) throw new java.util.ConcurrentModificationException(); }
                @Override public boolean hasNext() { return cursor < LiveOres.this.size(); }
                @Override public ItemStack next() {
                    check(); if (!hasNext()) throw new java.util.NoSuchElementException();
                    last = cursor; return LiveOres.this.get(cursor++);
                }
                @Override public boolean hasPrevious() { return cursor > 0; }
                @Override public ItemStack previous() {
                    check(); if (!hasPrevious()) throw new java.util.NoSuchElementException();
                    last = --cursor; return LiveOres.this.get(cursor);
                }
                @Override public int nextIndex() { return cursor; }
                @Override public int previousIndex() { return cursor - 1; }
                @Override public void remove() {
                    check(); if (last < 0) throw new IllegalStateException();
                    LiveOres.this.remove(last); if (last < cursor) cursor--; last = -1; expected = structuralVersion;
                }
                @Override public void set(ItemStack item) {
                    check(); if (last < 0) throw new IllegalStateException(); LiveOres.this.set(last, item);
                }
                @Override public void add(ItemStack item) {
                    check(); LiveOres.this.add(cursor, item); cursor++; last = -1; expected = structuralVersion;
                }
            };
        }
    }

    /** Preserve Forge's list-shaped reflection API while detecting table edits. */
    private static final class OreLists extends ArrayList<NonNullList<ItemStack>> {
        int version() { return modCount; }
        @Override public boolean add(NonNullList<ItemStack> v) { synchronized (OreDictionary.class) { boolean r=super.add(v); candidates=null; return r; } }
        @Override public void add(int i, NonNullList<ItemStack> v) { synchronized (OreDictionary.class) { super.add(i,v); candidates=null; } }
        @Override public boolean addAll(java.util.Collection<? extends NonNullList<ItemStack>> c) { synchronized (OreDictionary.class) { boolean r=super.addAll(c); if(r)candidates=null; return r; } }
        @Override public boolean addAll(int i, java.util.Collection<? extends NonNullList<ItemStack>> c) { synchronized (OreDictionary.class) { boolean r=super.addAll(i,c); if(r)candidates=null; return r; } }
        @Override public NonNullList<ItemStack> set(int i, NonNullList<ItemStack> v) { synchronized (OreDictionary.class) { var old=super.set(i,v); candidates=null; return old; } }
        @Override public NonNullList<ItemStack> remove(int i) { synchronized (OreDictionary.class) { var old=super.remove(i); candidates=null; return old; } }
        @Override public boolean remove(Object v) { synchronized (OreDictionary.class) { boolean r=super.remove(v); if(r)candidates=null; return r; } }
        @Override public void clear() { synchronized (OreDictionary.class) { if(!isEmpty()){super.clear(); candidates=null;} } }
        @Override protected void removeRange(int from, int to) { synchronized (OreDictionary.class) { super.removeRange(from,to); candidates=null; } }
        @Override public boolean removeAll(java.util.Collection<?> c) { synchronized (OreDictionary.class) { boolean r=super.removeAll(c); if(r)candidates=null; return r; } }
        @Override public boolean retainAll(java.util.Collection<?> c) { synchronized (OreDictionary.class) { boolean r=super.retainAll(c); if(r)candidates=null; return r; } }
        @Override public boolean removeIf(java.util.function.Predicate<? super NonNullList<ItemStack>> f) { synchronized (OreDictionary.class) { boolean r=super.removeIf(f); if(r)candidates=null; return r; } }
        @Override public void replaceAll(java.util.function.UnaryOperator<NonNullList<ItemStack>> f) { synchronized (OreDictionary.class) { super.replaceAll(f); candidates=null; } }
        @Override public void sort(java.util.Comparator<? super NonNullList<ItemStack>> c) { synchronized (OreDictionary.class) { super.sort(c); candidates=null; } }
        @Override public List<NonNullList<ItemStack>> subList(int from, int to) {
            List<NonNullList<ItemStack>> view = super.subList(from, to);
            return new java.util.AbstractList<>() {
                @Override public NonNullList<ItemStack> get(int i) { return view.get(i); }
                @Override public int size() { return view.size(); }
                @Override public NonNullList<ItemStack> set(int i, NonNullList<ItemStack> v) {
                    synchronized (OreDictionary.class) { var old = view.set(i, v); candidates = null; return old; }
                }
                @Override public void add(int i, NonNullList<ItemStack> v) {
                    synchronized (OreDictionary.class) { view.add(i, v); candidates = null; }
                }
                @Override public NonNullList<ItemStack> remove(int i) {
                    synchronized (OreDictionary.class) { var old = view.remove(i); candidates = null; return old; }
                }
            };
        }
    }

    static {
        VanillaOres.register();
        ItemStack.mcc$onOreItemIdentityChanged = OreDictionary::mcc$stackItemChanged;
    }

    public static synchronized int getOreID(String name) {
        Integer id = nameToId.get(name);
        if (id == null) {
            id = idToName.size();
            idToName.add(name);
            nameToId.put(name, id);
            NonNullList<ItemStack> stacks = new LiveOres();
            idToStack.add(stacks);
            idToStackUn.add(stacks);
        }
        return id;
    }

    public static synchronized void rebakeMap() {
        candidates = null;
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
        // A mod can replace the reflected table itself, not just an entry. Unknown
        // table implementations cannot notify our index when they change.
        if (!(idToStack instanceof OreLists)) return linearOreIDs(stack);
        Candidates index = candidates;
        if (index == null || index.tableVersion() != ((OreLists) idToStack).version()) candidates = index = buildCandidates();
        int[] matching = index.byItem().get(stack.getItem());
        int[] foreign = index.foreignLists();
        if (matching == null && foreign.length == 0) return new int[0];
        if (matching == null) matching = new int[0];
        int[] out = new int[matching.length + foreign.length];
        int count = 0, a = 0, b = 0;
        while (a < matching.length || b < foreign.length) {
            int oreId = b >= foreign.length || a < matching.length && matching[a] < foreign[b] ? matching[a++] : foreign[b++];
            NonNullList<ItemStack> ores = idToStack.get(oreId);
            for (int i = 0; i < ores.size(); i++) {
                ItemStack ore = ores.get(i);
                if (!ore.isEmpty() && itemMatches(ore, stack, false)) { out[count++] = oreId; break; }
            }
        }
        return count == out.length ? out : java.util.Arrays.copyOf(out, count);
    }

    private static int[] linearOreIDs(ItemStack stack) {
        List<Integer> ids = new ArrayList<>();
        for (int id = 0; id < idToStack.size(); id++) {
            var ores = idToStack.get(id);
            for (int i = 0; i < ores.size(); i++) {
                ItemStack ore = ores.get(i);
                if (!ore.isEmpty() && itemMatches(ore, stack, false)) { ids.add(id); break; }
            }
        }
        return ids.stream().mapToInt(Integer::intValue).toArray();
    }

    private static Candidates buildCandidates() {
        var byItem = new java.util.IdentityHashMap<Item, List<Integer>>();
        var foreign = new ArrayList<Integer>();
        java.util.Set<ItemStack> watched = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
        for (int id = 0; id < idToStack.size(); id++) {
            NonNullList<ItemStack> ores = idToStack.get(id);
            if (!(ores instanceof LiveOres)) { foreign.add(id); continue; }
            for (int i = 0; i < ores.size(); i++) {
                ItemStack stack = ores.get(i);
                watched.add(stack);
                Item item = stack.getItem();
                if (item == null) continue;
                List<Integer> ids = byItem.computeIfAbsent(item, unused -> new ArrayList<>());
                if (ids.isEmpty() || ids.get(ids.size() - 1) != id) ids.add(id);
            }
        }
        var compact = new java.util.IdentityHashMap<Item, int[]>();
        byItem.forEach((item, ids) -> compact.put(item, ids.stream().mapToInt(Integer::intValue).toArray()));
        return new Candidates(compact, foreign.stream().mapToInt(Integer::intValue).toArray(), watched, ((OreLists) idToStack).version());
    }

    /** Only deserialization can change a registered legacy stack's item identity in place. */
    private static synchronized void mcc$stackItemChanged(ItemStack stack) {
        if (candidates != null && candidates.watchedStacks().contains(stack)) candidates = null;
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
