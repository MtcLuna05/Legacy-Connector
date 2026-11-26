package org.kylepitcock.legacyconnector.v1_12_2.bridge;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;
import legacyconnector.v1_12_2.net.minecraft.item.Item;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.util.NonNullList;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Data-backed migration for OreDict names whose original item provider has been replaced. */
public final class OreDictionaryMigrations1122 {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/OreDictionaryMigrations");
    private static final Pattern ORE_NAME = Pattern.compile("[^\\t\\r\\n ]+");
    private static final int MAX_CONCRETE_METADATA = Short.MAX_VALUE;
    private static final Map<String, List<Mapping>> BY_ORE = new LinkedHashMap<>();
    private static final Map<LegacyKey, Binding> BY_LEGACY = new LinkedHashMap<>();
    private static final Map<net.minecraft.world.item.Item, LegacyRef> BY_MODERN = new java.util.IdentityHashMap<>();
    private static final java.util.Set<net.minecraft.world.item.Item> AMBIGUOUS_MODERN =
            java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
    private static boolean loaded;

    private OreDictionaryMigrations1122() {}

    private record LegacyKey(String id, int metadata) {}
    record Mapping(String oreName, String legacyId, int metadata, String modernId) {}
    private record Binding(Item item, int metadata, net.minecraft.world.item.Item modern) {}
    public record LegacyRef(Item item, int metadata) {}

    /** Loads the external table before legacy lifecycle handlers run. Missing files leave ordinary Forge behavior unchanged. */
    public static synchronized void load() {
        if (loaded) return;
        loaded = true;
        Path config = net.neoforged.fml.loading.FMLPaths.CONFIGDIR.get().resolve("legacyconnector/ore-dictionary-migrations.tsv");
        if (!Files.isRegularFile(config)) return;
        try (Reader in = Files.newBufferedReader(config)) {
            List<Mapping> rows = parse(in);
            for (Mapping row : rows) {
                BY_ORE.computeIfAbsent(row.oreName(), unused -> new ArrayList<>()).add(row);
            }
            LOG.info("Loaded {} legacy OreDict migration row(s) from {}", rows.size(), config);
        } catch (IOException | IllegalArgumentException ex) {
            BY_ORE.clear();
            BY_LEGACY.clear();
            LOG.warn("Ignoring invalid legacy OreDict migration table {}: {}", config, ex.toString());
        }
    }

    /**
     * Binds configured old IDs after legacy item registry callbacks have run and before recipes/postInit.
     * Existing legacy items are reused; absent items receive a minimal registry-visible legacy identity.
     */
    public static synchronized void bindItems() {
        load();
        if (BY_ORE.isEmpty()) return;
        Map<LegacyKey, String> targets = new LinkedHashMap<>();
        for (List<Mapping> rows : BY_ORE.values()) {
            for (Mapping row : rows) targets.put(new LegacyKey(row.legacyId(), row.metadata()), row.modernId());
        }
        for (var e : targets.entrySet()) {
            LegacyKey key = e.getKey();
            var modernId = net.minecraft.resources.ResourceLocation.tryParse(e.getValue());
            var modern = modernId == null ? null : net.minecraft.core.registries.BuiltInRegistries.ITEM.getOptional(modernId).orElse(null);
            if (modern == null || modern == net.minecraft.world.item.Items.AIR) {
                LOG.warn("OreDict migration {}@{} has no registered native item {}", key.id(), key.metadata(), e.getValue());
                continue;
            }
            ResourceLocation legacyId = new ResourceLocation(key.id());
            Item item = Registries1122.ITEMS.getValue(legacyId);
            if (item == null) {
                item = new MigratedItem(key.id());
                item.setRegistryName(legacyId);
                item.setHasSubtypes(true);
            }
            bind(item, key.metadata(), modern);
            if (item instanceof MigratedItem && !Registries1122.ITEMS.containsValue(item)) Registries1122.ITEMS.register(item);
        }
        int ores = BY_ORE.size();
        if (ores > 0) LOG.info("Bound native item identities for {} configured legacy OreDict name(s)", ores);
    }

    private static synchronized void bind(Item item, int metadata, net.minecraft.world.item.Item modern) {
        LegacyKey key = new LegacyKey(Objects.requireNonNull(item.getRegistryName()).toString(), metadata);
        BY_LEGACY.put(key, new Binding(item, metadata, modern));
        var previous = BY_MODERN.get(modern);
        LegacyRef ref = new LegacyRef(item, metadata);
        if (previous == null && !AMBIGUOUS_MODERN.contains(modern)) BY_MODERN.put(modern, ref);
        else if (previous != null && (previous.item() != item || previous.metadata() != metadata)) {
            BY_MODERN.remove(modern);
            AMBIGUOUS_MODERN.add(modern);
        }
        ItemBridge1122.bindMigrated(item, metadata, modern);
    }

    /** Returns all data-backed fallback stacks for a name, or an empty list when no alias is configured. */
    public static synchronized List<ItemStack> stacks(String oreName) {
        load();
        List<Mapping> rows = BY_ORE.get(oreName);
        if (rows == null || rows.isEmpty()) return List.of();
        List<ItemStack> out = new ArrayList<>();
        for (Mapping row : rows) {
            Binding binding = BY_LEGACY.get(new LegacyKey(row.legacyId(), row.metadata()));
            if (binding == null) continue;
            boolean duplicate = out.stream().anyMatch(existing -> existing.getItem() == binding.item() && existing.getMetadata() == binding.metadata());
            if (!duplicate) out.add(new ItemStack(binding.item(), 1, binding.metadata()));
        }
        return out;
    }

    public static synchronized boolean hasAliases(String oreName) {
        load();
        return BY_ORE.containsKey(oreName);
    }

    /** Empty-key-only, lazy OreDict fallback. Explicit registrations always win. */
    public static synchronized boolean populate(String oreName, NonNullList<ItemStack> destination) {
        if (!destination.isEmpty()) return false;
        List<ItemStack> stacks = stacks(oreName);
        if (stacks.isEmpty()) return false;
        for (ItemStack stack : stacks) {
            legacyconnector.v1_12_2.net.minecraftforge.oredict.OreDictionary.mcc$indexMigrated(oreName, stack);
        }
        return !destination.isEmpty();
    }

    /** Reverse legacy identity for a native item only when exactly one concrete legacy stack maps to it. */
    public static synchronized LegacyRef legacyFor(net.minecraft.world.item.Item modern) {
        return AMBIGUOUS_MODERN.contains(modern) ? null : BY_MODERN.get(modern);
    }

    /** Pure table parser shared by startup loading and focused format tests. */
    static List<Mapping> parse(Reader input) throws IOException {
        List<Mapping> rows = new ArrayList<>();
        Map<LegacyKey, String> stackTargets = new LinkedHashMap<>();
        try (BufferedReader reader = new BufferedReader(input)) {
            String header = reader.readLine();
            if (!"ore_name\tlegacy_id\tmetadata\tmodern_id".equals(header)) {
                throw new IllegalArgumentException("expected header ore_name, legacy_id, metadata, modern_id");
            }
            String line;
            int lineNumber = 1;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (line.isBlank() || line.startsWith("#")) continue;
                String[] fields = line.split("\t", -1);
                if (fields.length != 4 || !ORE_NAME.matcher(fields[0]).matches()) {
                    throw new IllegalArgumentException("invalid row at line " + lineNumber);
                }
                net.minecraft.resources.ResourceLocation oldId = parseId(fields[1], lineNumber);
                net.minecraft.resources.ResourceLocation newId = parseId(fields[3], lineNumber);
                int metadata;
                try {
                    metadata = Integer.parseInt(fields[2]);
                } catch (NumberFormatException ex) {
                    throw new IllegalArgumentException("invalid metadata at line " + lineNumber, ex);
                }
                if (metadata < 0 || metadata >= MAX_CONCRETE_METADATA) {
                    throw new IllegalArgumentException("metadata must be concrete at line " + lineNumber);
                }
                LegacyKey key = new LegacyKey(oldId.toString(), metadata);
                String target = newId.toString();
                String prior = stackTargets.putIfAbsent(key, target);
                if (prior != null && !prior.equals(target)) {
                    throw new IllegalArgumentException("conflicting native targets for " + key.id() + "@" + metadata);
                }
                rows.add(new Mapping(fields[0], key.id(), metadata, target));
            }
        }
        return List.copyOf(rows);
    }

    private static net.minecraft.resources.ResourceLocation parseId(String value, int line) {
        net.minecraft.resources.ResourceLocation id = net.minecraft.resources.ResourceLocation.tryParse(value);
        if (id == null || value.indexOf(':') <= 0 || value.indexOf(':') == value.length() - 1) {
            throw new IllegalArgumentException("invalid namespaced item ID at line " + line);
        }
        return id;
    }

    private static final class MigratedItem extends Item {
        private final String id;

        private MigratedItem(String id) {
            this.id = id;
            setUnlocalizedName("legacyconnector.migrated." + id.replace(':', '.'));
        }

        @Override
        public void getSubItems(legacyconnector.v1_12_2.net.minecraft.creativetab.CreativeTabs tab, NonNullList<ItemStack> items) {
            if (tab == null || tab == legacyconnector.v1_12_2.net.minecraft.creativetab.CreativeTabs.SEARCH) {
                for (Mapping mapping : BY_ORE.values().stream().flatMap(List::stream).toList()) {
                    if (mapping.legacyId().equals(id)) items.add(new ItemStack(this, 1, mapping.metadata()));
                }
            }
        }
    }
}
