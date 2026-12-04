package legacyconnector.v1_12_2.net.minecraftforge.registries;

import com.google.common.collect.BiMap;
import com.google.common.collect.HashBiMap;
import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.item.Item;

/** Forge's registry bookkeeping; mods read the block to item association (Quark swaps entries in it). */
public class GameData {
    private static final BiMap<Block, Item> BLOCK_ITEM = HashBiMap.create();

    /** An item block was created for a block. */
    public static void mcc$blockItem(Block block, Item item) {
        synchronized (BLOCK_ITEM) {
            BLOCK_ITEM.forcePut(block, item);
        }
    }

    public static BiMap<Block, Item> getBlockItemMap() {
        return BLOCK_ITEM;
    }

    /** {@code GameRegistry.register}'s implementation: the entry goes into the registry of its type (an unknown type is logged, not thrown). */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static <V extends IForgeRegistryEntry<V>> V register_impl(V value) {
        if (value == null) throw new IllegalArgumentException("Attempted to register a null object");
        if (value.getRegistryName() == null) throw new IllegalArgumentException("Attempted to register an object without a registry name: " + value);
        IForgeRegistry registry = legacyconnector.v1_12_2.net.minecraftforge.fml.common.registry.GameRegistry.findRegistry((Class) value.getRegistryType());
        if (registry != null) registry.register(value); // findRegistry logged a registry the layer does not have
        return value;
    }

    private static final java.util.Map<IForgeRegistry<?>, legacyconnector.v1_12_2.net.minecraft.util.registry.RegistryNamespaced<?, ?>> WRAPPERS =
            new java.util.IdentityHashMap<>();

    /** Forge's vanilla-style view over the live registry for this entry type. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static <V extends IForgeRegistryEntry<V>> legacyconnector.v1_12_2.net.minecraft.util.registry.RegistryNamespaced<legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation, V> getWrapper(Class<V> type) {
        // Class literals do not initialize the enclosing VillagerRegistry; do this outside registry and wrapper locks.
        if (type == legacyconnector.v1_12_2.net.minecraftforge.fml.common.registry.VillagerRegistry.VillagerProfession.class)
            legacyconnector.v1_12_2.net.minecraftforge.fml.common.registry.VillagerRegistry.mcc$registerVanilla();
        var registry = legacyconnector.v1_12_2.net.minecraftforge.fml.common.registry.GameRegistry.findRegistry(type);
        java.util.Objects.requireNonNull(registry, "Attempted to get vanilla wrapper for unknown registry: " + type);
        synchronized (WRAPPERS) {
            return (legacyconnector.v1_12_2.net.minecraft.util.registry.RegistryNamespaced) WRAPPERS.computeIfAbsent(registry, ignored ->
                    new RegistryView<>((org.kylepitcock.legacyconnector.v1_12_2.bridge.Registries1122.Reg) registry));
        }
    }

    private static final class RegistryView<V extends IForgeRegistryEntry<V>>
            extends legacyconnector.v1_12_2.net.minecraft.util.registry.RegistryNamespaced<legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation, V> implements ILockableRegistry {
        private volatile boolean locked;
        @Override public void lock() { locked = true; }
        private final org.kylepitcock.legacyconnector.v1_12_2.bridge.Registries1122.Reg<V> registry;
        private RegistryView(org.kylepitcock.legacyconnector.v1_12_2.bridge.Registries1122.Reg<V> registry) { this.registry = registry; }
        @Override public V getObject(legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation name) { return registry.getValue(name); }
        @Override public legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation getNameForObject(V value) { return registry.getKey(value); }
        @Override public java.util.Set<legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation> getKeys() { return registry.getKeys(); }
        @Override public boolean containsKey(legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation name) { return registry.containsKey(name); }
        @Override public int getIDForObject(V value) { return registry.getID(value); }
        @Override public V getObjectById(int id) { return registry.getValue(id); }
        @Override public java.util.Iterator<V> iterator() { return registry.iterator(); }
        @Override public void putObject(legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation name, V value) { register(-1, name, value); }
        @Override public void register(int id, legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation name, V value) {
            if (locked) throw new IllegalStateException("Can not register to a locked registry. Modder should use Forge Register methods.");
            java.util.Objects.requireNonNull(value, "value");
            if (value.getRegistryName() == null) value.setRegistryName(name);
            registry.register(value);
            // Reg numbers entries in registration order; explicit sparse Forge IDs are not yet represented.
            if (id >= 0 && registry.getID(value) != id) org.slf4j.LoggerFactory.getLogger("LegacyConnector/Registry")
                    .warn("Registry entry {} requested numeric ID {}, assigned {}", name, id, registry.getID(value));
        }
    }

    /** Forge and Block expose the same global state registry. */
    public static legacyconnector.v1_12_2.net.minecraft.util.ObjectIntIdentityMap<legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState> getBlockStateIDMap() {
        return Block.BLOCK_STATE_IDS;
    }

    public static final legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation BLOCKS = new legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation("minecraft:blocks");
    public static final legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation ITEMS = new legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation("minecraft:items");
    public static final legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation POTIONS = new legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation("minecraft:potions");
    public static final legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation BIOMES = new legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation("minecraft:biomes");
    public static final legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation SOUNDEVENTS = new legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation("minecraft:soundevents");
    public static final legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation POTIONTYPES = new legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation("minecraft:potiontypes");
    public static final legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation ENCHANTMENTS = new legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation("minecraft:enchantments");
    public static final legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation ENTITIES = new legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation("minecraft:entities");
    public static final legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation RECIPES = new legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation("minecraft:recipes");
    public static final legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation PROFESSIONS = new legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation("minecraft:villagerprofessions");
    public static final legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation SERIALIZERS = new legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation("minecraft:dataserializers");

    /** The entity registry (the numeric ids of entity types are its registration order). */
    @SuppressWarnings("unchecked")
    public static ForgeRegistry<legacyconnector.v1_12_2.net.minecraftforge.fml.common.registry.EntityEntry> getEntityRegistry() {
        return (ForgeRegistry<legacyconnector.v1_12_2.net.minecraftforge.fml.common.registry.EntityEntry>) (ForgeRegistry<?>)
                org.kylepitcock.legacyconnector.v1_12_2.bridge.Registries1122.ENTITIES;
    }

    public static legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation checkPrefix(String name) {
        return checkPrefix(name, true);
    }

    /**
     * A registry name for {@code name}: its own namespace when it has one, else the active mod's id ("minecraft" outside mod loading).
     * A namespace other than the active mod's is kept (1.12 warned about it).
     */
    public static legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation checkPrefix(String name, boolean warnOverrides) {
        int index = name.lastIndexOf(':');
        String oldPrefix = index == -1 ? "" : name.substring(0, index).toLowerCase(java.util.Locale.ROOT);
        String path = index == -1 ? name : name.substring(index + 1);
        var active = legacyconnector.v1_12_2.net.minecraftforge.fml.common.Loader.instance().activeModContainer();
        String prefix = active == null || active.getModId() == null ? "minecraft" : active.getModId().toLowerCase(java.util.Locale.ROOT);
        if (!oldPrefix.isEmpty() && !oldPrefix.equals(prefix)) {
            if (warnOverrides) {
                org.slf4j.LoggerFactory.getLogger("LegacyConnector/Registry").debug("Mod {} registers {} in the namespace {}", prefix, path, oldPrefix);
            }
            prefix = oldPrefix;
        }
        return new legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation(prefix, path);
    }
}
