# Localized item migration for legacy OreDict names

When a legacy provider is replaced by a native mod, an old OreDict name may have no runtime registration even though the pack has an evidence-backed legacy-stack-to-native-item mapping. A pack can provide those missing associations in:

```text
config/legacyconnector/ore-dictionary-migrations.tsv
```

The file is read before legacy `preInit`. Item bindings are completed after legacy item registry callbacks and before recipe registry callbacks or `postInit`.

The table has four tab-separated columns:

```text
ore_name    legacy_id    metadata    modern_id
```

Each row associates one old OreDict key with one concrete legacy item stack and its already-resolved native item ID. Use only rows whose legacy ID and metadata are `resolved` by the localized item-ID migration workflow. Do not use wildcards, NBT-dependent stacks, or unresolved/ambiguous rows. Several rows can populate one OreDict name; one legacy stack cannot point to conflicting native IDs.

At runtime, Connector reuses a registered legacy item when available or creates a lightweight legacy identity when its provider was replaced. Stack conversion maps the configured metadata to the native item in both directions when the reverse mapping is unique. A fallback is inserted lazily only when the OreDict name currently has no entries. If a legacy mod later explicitly registers an entry under that name, the synthetic fallback is removed and the explicit registration takes precedence.

The table is pack data; it is not bundled with Legacy Connector. The test fixture contains one DJ2 row backed by the captured original OreDict member and the localized resolver's unique native match.
