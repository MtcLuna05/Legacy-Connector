package legacyconnector.v1_12_2.net.minecraftforge.registries;

import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;

/** The registry implementation mods cast to for numeric ids (ids are the registration order here). */
public abstract class ForgeRegistry<V extends IForgeRegistryEntry<V>> implements IForgeRegistryInternal<V>, IForgeRegistryModifiable<V> {
    /** The builder's dummy factory, used by Forge registry placeholder lifecycle code. */
    private final IForgeRegistry.DummyFactory<V> dummyFactory;
    /** Forge's name index; its inverse and all collection views share mutation tracking. */
    protected final com.google.common.collect.BiMap<ResourceLocation, V> names;
    private final TrackedRegistryBiMap1122<ResourceLocation, V> mcc$names;
    /** Forge keeps numeric IDs and their reservation bits independently of the name index. */
    protected final com.google.common.collect.BiMap<Integer, V> ids;
    private final TrackedRegistryBiMap1122<Integer, V> mcc$ids;
    protected final com.google.common.collect.BiMap<OverrideOwner, V> owners;
    protected final com.google.common.collect.ListMultimap<ResourceLocation, V> overrides = com.google.common.collect.ArrayListMultimap.create();
    protected final java.util.BitSet availabilityMap;
    protected final RegistryManager stage;
    protected Class<V> superType;
    private volatile boolean isFrozen;
    private final int min;
    private final int max;

    /** Lets subclass snapshots detect writes made directly through the registry index. */
    protected final long mcc$namesRevision() { return mcc$names.revision(); }
    protected final long mcc$idsRevision() { return mcc$ids.revision(); }

    protected ForgeRegistry() { this(null, 0, Integer.MAX_VALUE - 1); }

    protected ForgeRegistry(IForgeRegistry.DummyFactory<V> factory) { this(factory, 0, Integer.MAX_VALUE - 1); }

    protected ForgeRegistry(IForgeRegistry.DummyFactory<V> factory, int min, int max) {
        this(factory, min, max, RegistryManager.ACTIVE, null);
    }

    protected ForgeRegistry(IForgeRegistry.DummyFactory<V> factory, int min, int max, RegistryManager stage, Class<V> superType) {
        this.dummyFactory = factory;
        this.stage = java.util.Objects.requireNonNull(stage);
        this.superType = superType;
        this.min = min;
        this.max = max;
        this.mcc$names = new TrackedRegistryBiMap1122<>(this);
        this.names = mcc$names;
        this.mcc$ids = new TrackedRegistryBiMap1122<>(this);
        this.ids = mcc$ids;
        this.owners = new TrackedRegistryBiMap1122<>(this);
        this.availabilityMap = new java.util.BitSet();
    }

    /** Forge retains an owner for each registered value, including values replaced by overrides. */
    protected static final class OverrideOwner {
        final String owner;
        final legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation key;
        OverrideOwner(String owner, legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation key) {
            this.owner = owner;
            this.key = key;
        }
        @Override public boolean equals(Object other) {
            return this == other || other instanceof OverrideOwner that && owner.equals(that.owner) && key.equals(that.key);
        }
        @Override public int hashCode() { return 31 * key.hashCode() + owner.hashCode(); }
    }

    protected final void mcc$recordOwner(legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation key, V value, String owner) {
        owners.put(new OverrideOwner(owner == null ? key.getNamespace() : owner, key), value);
    }

    protected final IForgeRegistry.DummyFactory<V> mcc$dummyFactory() { return dummyFactory; }
    protected final int mcc$minId() { return min; }
    protected final int mcc$maxId() { return max; }

    /** Copies the independent Forge indexes into a fresh, unpublished registry. */
    protected final synchronized void mcc$copyIndexesTo(ForgeRegistry<V> target) {
        if (target == this || !target.names.isEmpty() || !target.ids.isEmpty()
                || !target.owners.isEmpty() || !target.overrides.isEmpty() || !target.availabilityMap.isEmpty()) {
            throw new IllegalArgumentException("registry copy target must be empty and distinct");
        }
        target.names.putAll(names);
        target.ids.putAll(ids);
        target.owners.putAll(owners);
        target.overrides.putAll(overrides);
        target.availabilityMap.or(availabilityMap);
    }

    /** Forge's automatic ID selection starts at the configured minimum and includes the maximum. */
    protected final int mcc$nextRegistryId() {
        int id = availabilityMap.nextClearBit(min);
        if (id > max) throw new IllegalStateException("maximum registry ID range exceeded: " + max);
        return id;
    }

    protected final int mcc$selectRegistryId(int requested) {
        int id = requested < 0 || availabilityMap.get(requested) ? availabilityMap.nextClearBit(min) : requested;
        if (id > max) throw new IllegalStateException("maximum registry ID range exceeded: " + max);
        return id;
    }

    /** The builder's add callbacks (called after each registration). */
    private final java.util.List<IForgeRegistry.AddCallback<V>> mcc$addCallbacks = new java.util.concurrent.CopyOnWriteArrayList<>();
    private final java.util.List<IForgeRegistry.CreateCallback<V>> mcc$createCallbacks = new java.util.concurrent.CopyOnWriteArrayList<>();
    private final java.util.List<IForgeRegistry.ClearCallback<V>> mcc$clearCallbacks = new java.util.concurrent.CopyOnWriteArrayList<>();

    public void mcc$addCallback(IForgeRegistry.AddCallback<V> callback) {
        if (callback != null) mcc$addCallbacks.add(callback);
    }

    public void mcc$addCreateCallback(IForgeRegistry.CreateCallback<V> callback) {
        if (callback != null) mcc$createCallbacks.add(callback);
    }

    public void mcc$addClearCallback(IForgeRegistry.ClearCallback<V> callback) {
        if (callback != null) mcc$clearCallbacks.add(callback);
    }

    public final void mcc$created() {
        for (var callback : mcc$createCallbacks) callback.onCreate(this, stage);
    }

    protected final void mcc$cleared() {
        for (var callback : mcc$clearCallbacks) callback.onClear(this, stage);
    }

    protected final void mcc$copyCallbacksTo(ForgeRegistry<V> target) {
        target.mcc$addCallbacks.addAll(mcc$addCallbacks);
        target.mcc$createCallbacks.addAll(mcc$createCallbacks);
        target.mcc$clearCallbacks.addAll(mcc$clearCallbacks);
    }

    protected final String mcc$ownerOf(V value) {
        OverrideOwner owner = owners.inverse().get(value);
        return owner == null ? null : owner.owner;
    }

    /** Tells the add callbacks about a registered entry. */
    protected void mcc$added(V value) {
        mcc$added(value, null);
    }

    protected void mcc$added(V value, V oldValue) {
        if (mcc$addCallbacks.isEmpty()) return;
        for (IForgeRegistry.AddCallback<V> c : mcc$addCallbacks) c.onAdd(this, stage, getID(value), value, oldValue);
    }

    public abstract int getID(V value);

    // Forge declares these on the concrete target; legacy mixins shadow them on ForgeRegistry itself.
    @Override public abstract void register(V value);
    @Override public abstract V remove(ResourceLocation name);

    @Override public boolean isLocked() { return isFrozen; }
    public void freeze() { isFrozen = true; }
    @Override public void unfreeze() { isFrozen = false; }

    /** Forge's internal registration path, including an optional requested numeric ID. */
    public abstract int add(int requestedId, V value, String owner);

    public abstract int getID(ResourceLocation name);

    public abstract V getValue(int id);

    public int getMaxId() {
        return getValues().size();
    }
}
