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
    protected final java.util.BitSet availabilityMap;

    /** Lets subclass snapshots detect writes made directly through the registry index. */
    protected final long mcc$namesRevision() { return mcc$names.revision(); }

    protected ForgeRegistry() { this(null); }

    protected ForgeRegistry(IForgeRegistry.DummyFactory<V> factory) {
        this.dummyFactory = factory;
        this.mcc$names = new TrackedRegistryBiMap1122<>(this);
        this.names = mcc$names;
        this.ids = new TrackedRegistryBiMap1122<>(this);
        this.availabilityMap = new java.util.BitSet();
    }

    /** The builder's add callbacks (called after each registration). */
    private final java.util.List<IForgeRegistry.AddCallback<V>> mcc$addCallbacks = new java.util.concurrent.CopyOnWriteArrayList<>();

    public void mcc$addCallback(IForgeRegistry.AddCallback<V> callback) {
        if (callback != null) mcc$addCallbacks.add(callback);
    }

    /** Tells the add callbacks about a registered entry. */
    protected void mcc$added(V value) {
        if (mcc$addCallbacks.isEmpty()) return;
        for (IForgeRegistry.AddCallback<V> c : mcc$addCallbacks) c.onAdd(this, RegistryManager.ACTIVE, getID(value), value, null);
    }

    public abstract int getID(V value);

    public abstract int getID(ResourceLocation name);

    public abstract V getValue(int id);

    public int getMaxId() {
        return getValues().size();
    }
}
