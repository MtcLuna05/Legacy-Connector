package legacyconnector.v1_12_2.net.minecraftforge.registries;

import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import org.kylepitcock.legacyconnector.v1_12_2.bridge.Registries1122;

/** Mods create their own registries with this builder (in the NewRegistry event). Create and add callbacks are called; the others are kept. */
public class RegistryBuilder<T extends IForgeRegistryEntry<T>> {
    private ResourceLocation registryName;
    private Class<T> registryType;
    private IForgeRegistry.DummyFactory<T> dummyFactory;
    private int minId;
    private int maxId = Integer.MAX_VALUE - 1;
    private final java.util.List<IForgeRegistry.AddCallback<T>> addCallbacks = new java.util.ArrayList<>();
    private final java.util.List<IForgeRegistry.CreateCallback<T>> createCallbacks = new java.util.ArrayList<>();
    private final java.util.List<IForgeRegistry.ClearCallback<T>> clearCallbacks = new java.util.ArrayList<>();

    public RegistryBuilder<T> setName(ResourceLocation name) {
        this.registryName = name;
        return this;
    }

    public RegistryBuilder<T> setType(Class<T> type) {
        this.registryType = type;
        return this;
    }

    public RegistryBuilder<T> setIDRange(int min, int max) {
        this.minId = min;
        this.maxId = max;
        return this;
    }

    public RegistryBuilder<T> setMaxID(int max) {
        return setIDRange(0, max);
    }

    public RegistryBuilder<T> setDefaultKey(ResourceLocation key) {
        return this;
    }

    public RegistryBuilder<T> allowModification() {
        return this;
    }

    public RegistryBuilder<T> disableSaving() {
        return this;
    }

    public RegistryBuilder<T> disableSync() {
        return this;
    }

    public RegistryBuilder<T> add(IForgeRegistry.AddCallback<T> callback) {
        if (callback != null) addCallbacks.add(callback);
        return this;
    }

    public RegistryBuilder<T> add(IForgeRegistry.ClearCallback<T> callback) {
        if (callback != null) clearCallbacks.add(callback);
        return this;
    }

    public RegistryBuilder<T> add(IForgeRegistry.CreateCallback<T> callback) {
        if (callback != null) createCallbacks.add(callback);
        return this;
    }

    public RegistryBuilder<T> add(IForgeRegistry.ValidateCallback<T> callback) {
        return this;
    }

    public RegistryBuilder<T> set(IForgeRegistry.DummyFactory<T> factory) {
        this.dummyFactory = factory;
        return this;
    }

    public RegistryBuilder<T> set(IForgeRegistry.MissingFactory<T> factory) {
        return this;
    }

    /** Registers whichever callback interfaces {@code inst} implements (accepted like the typed {@code add} methods). */
    @SuppressWarnings("unchecked")
    public RegistryBuilder<T> addCallback(Object inst) {
        if (inst instanceof IForgeRegistry.AddCallback<?> c) add((IForgeRegistry.AddCallback<T>) c);
        if (inst instanceof IForgeRegistry.CreateCallback<?> c) add((IForgeRegistry.CreateCallback<T>) c);
        if (inst instanceof IForgeRegistry.ClearCallback<?> c) add((IForgeRegistry.ClearCallback<T>) c);
        return this;
    }

    public IForgeRegistry<T> create() {
        var reg = Registries1122.custom(registryName, registryType, dummyFactory, minId, maxId);
        for (var c : addCallbacks) reg.mcc$addCallback(c);
        for (var c : createCallbacks) reg.mcc$addCreateCallback(c);
        for (var c : clearCallbacks) reg.mcc$addClearCallback(c);
        reg.mcc$created();
        return reg;
    }
}
