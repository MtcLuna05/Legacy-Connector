package legacyconnector.v1_12_2.net.minecraftforge.registries;

import java.util.LinkedHashMap;
import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.registry.ForgeRegistries;

/** Forge's registries by name ({@code minecraft:blocks}, mods' own) and by entry type. */
public class RegistryManager {
    public static final RegistryManager ACTIVE = new RegistryManager("ACTIVE");
    public static final RegistryManager VANILLA = new RegistryManager("VANILLA");
    public static final RegistryManager FROZEN = new RegistryManager("FROZEN");

    private final String name;
    private volatile Map<ResourceLocation, ForgeRegistry<?>> staged = Map.of();
    private final ThreadLocal<Map<ResourceLocation, ForgeRegistry<?>>> staging = new ThreadLocal<>();

    private Map<ResourceLocation, ForgeRegistry<?>> mcc$visibleStage() {
        var building = staging.get();
        return building == null ? staged : building;
    }

    public RegistryManager(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    /** Publish a complete set only after every stage registry has been built successfully. */
    public void mcc$publishStage(Map<ResourceLocation, ForgeRegistry<?>> registries) {
        if (this == ACTIVE) throw new IllegalStateException("cannot replace active registry manager");
        var copy = new LinkedHashMap<ResourceLocation, ForgeRegistry<?>>();
        var types = new java.util.HashSet<Class<?>>();
        registries.forEach((key, registry) -> {
            java.util.Objects.requireNonNull(key);
            java.util.Objects.requireNonNull(registry);
            if (registry.stage != this) throw new IllegalArgumentException("registry belongs to a different stage");
            var type = registry.getRegistrySuperType();
            if (type != null && !types.add(type)) throw new IllegalArgumentException("duplicate registry type " + type);
            copy.put(key, registry);
        });
        staged = java.util.Collections.unmodifiableMap(copy);
    }

    /** Rebuilds the available legacy registry set before publishing any of it. */
    public void mcc$captureActive() {
        if (this == ACTIVE) throw new IllegalStateException("cannot capture into active registry manager");
        var source = new LinkedHashMap<ResourceLocation, IForgeRegistry<?>>(vanilla());
        for (var registry : org.kylepitcock.legacyconnector.v1_12_2.bridge.Registries1122.customRegistries()) {
            var key = org.kylepitcock.legacyconnector.v1_12_2.bridge.Registries1122.customName(registry);
            if (key != null && source.putIfAbsent(key, registry) != null) throw new IllegalStateException("duplicate registry name " + key);
        }
        mcc$capture(source);
    }

    /** Replay callbacks see this thread's staged registries; other threads see the last complete stage. */
    public void mcc$capture(Map<ResourceLocation, ? extends IForgeRegistry<?>> source) {
        if (this == ACTIVE || staging.get() != null) throw new IllegalStateException("invalid nested registry capture");
        var result = new LinkedHashMap<ResourceLocation, ForgeRegistry<?>>();
        staging.set(result);
        try {
            for (var entry : source.entrySet()) {
                if (!(entry.getValue() instanceof org.kylepitcock.legacyconnector.v1_12_2.bridge.Registries1122.Reg<?> registry)) {
                    throw new IllegalStateException("cannot replay registry " + entry.getKey());
                }
                var copied = registry.mcc$replayForStage(this, value -> result.put(entry.getKey(), value));
                copied.freeze();
            }
            mcc$publishStage(result);
        } finally {
            staging.remove();
        }
    }

    private static Map<ResourceLocation, IForgeRegistry<?>> vanilla() {
        Map<ResourceLocation, IForgeRegistry<?>> out = new LinkedHashMap<>();
        out.put(new ResourceLocation("blocks"), ForgeRegistries.BLOCKS);
        out.put(new ResourceLocation("items"), ForgeRegistries.ITEMS);
        out.put(new ResourceLocation("potions"), ForgeRegistries.POTIONS);
        out.put(new ResourceLocation("biomes"), ForgeRegistries.BIOMES);
        out.put(new ResourceLocation("soundevents"), ForgeRegistries.SOUND_EVENTS);
        out.put(new ResourceLocation("dataserializers"), ForgeRegistries.DATA_SERIALIZERS);
        out.put(new ResourceLocation("potiontypes"), ForgeRegistries.POTION_TYPES);
        out.put(new ResourceLocation("enchantments"), ForgeRegistries.ENCHANTMENTS);
        out.put(new ResourceLocation("villagerprofessions"), ForgeRegistries.VILLAGER_PROFESSIONS);
        out.put(new ResourceLocation("entities"), ForgeRegistries.ENTITIES);
        out.put(new ResourceLocation("recipes"), ForgeRegistries.RECIPES);
        return out;
    }

    @SuppressWarnings("unchecked")
    public <V extends IForgeRegistryEntry<V>> ForgeRegistry<V> getRegistry(ResourceLocation key) {
        if (key == null) return null;
        if (this != ACTIVE) return (ForgeRegistry<V>) mcc$visibleStage().get(key);
        IForgeRegistry<?> reg = vanilla().get(key);
        if (reg == null) {
            for (var custom : org.kylepitcock.legacyconnector.v1_12_2.bridge.Registries1122.customRegistries()) {
                if (key.equals(org.kylepitcock.legacyconnector.v1_12_2.bridge.Registries1122.customName(custom))) reg = custom;
            }
        }
        return reg instanceof ForgeRegistry<?> f ? (ForgeRegistry<V>) f : null;
    }

    public <V extends IForgeRegistryEntry<V>> IForgeRegistry<V> getRegistry(Class<? super V> cls) {
        if (this != ACTIVE) {
            for (var registry : mcc$visibleStage().values()) if (registry.getRegistrySuperType() == cls) {
                @SuppressWarnings("unchecked") IForgeRegistry<V> found = (IForgeRegistry<V>) registry;
                return found;
            }
            return null;
        }
        @SuppressWarnings({"unchecked", "rawtypes"})
        IForgeRegistry<V> reg = (IForgeRegistry<V>) legacyconnector.v1_12_2.net.minecraftforge.fml.common.registry.GameRegistry.findRegistry((Class) cls);
        return reg;
    }

    public <V extends IForgeRegistryEntry<V>> ResourceLocation getName(IForgeRegistry<V> reg) {
        if (this != ACTIVE) {
            for (var e : mcc$visibleStage().entrySet()) if (e.getValue() == reg) return e.getKey();
            return null;
        }
        for (var e : vanilla().entrySet()) if (e.getValue() == reg) return e.getKey();
        return org.kylepitcock.legacyconnector.v1_12_2.bridge.Registries1122.customName(reg);
    }

    /** The registries' contents by name (what Forge saved into the world); ids are the modern game's business here. */
    public Map<ResourceLocation, Object> takeSnapshot(boolean savingToDisc) {
        Map<ResourceLocation, Object> out = new LinkedHashMap<>();
        if (this == ACTIVE) {
            for (var e : vanilla().entrySet()) out.put(e.getKey(), e.getValue().getKeys());
        } else {
            for (var e : mcc$visibleStage().entrySet()) out.put(e.getKey(), e.getValue().getKeys());
        }
        return out;
    }
}
