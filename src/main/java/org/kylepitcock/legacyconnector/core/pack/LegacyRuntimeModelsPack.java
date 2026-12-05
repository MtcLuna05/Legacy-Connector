package org.kylepitcock.legacyconnector.core.pack;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.SharedConstants;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.AbstractPackResources;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackSelectionConfig;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.metadata.MetadataSectionSerializer;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.IoSupplier;
import net.neoforged.neoforge.event.AddPackFindersEvent;

/** Models supplied dynamically by legacy packs, below ordinary mod and user resource packs. */
public final class LegacyRuntimeModelsPack extends AbstractPackResources {
    private static final ThreadLocal<Map<ResourceLocation, byte[]>> PUBLISHED = ThreadLocal.withInitial(Map::of);
    private volatile Map<ResourceLocation, byte[]> snapshot;

    private LegacyRuntimeModelsPack(PackLocationInfo location) { super(location); }

    /** Called while generated packs are opened, on the same thread that builds the pack stack. */
    public static void publish(Map<ResourceLocation, byte[]> models) { PUBLISHED.set(Map.copyOf(models)); }

    private Map<ResourceLocation, byte[]> snapshot() {
        Map<ResourceLocation, byte[]> result = snapshot;
        if (result == null) synchronized (this) {
            if (snapshot == null) snapshot = PUBLISHED.get();
            result = snapshot;
        }
        return result;
    }

    static void onAddPackFinders(AddPackFindersEvent event) {
        PackLocationInfo info = new PackLocationInfo("legacyconnector_runtime_models", Component.literal("Legacy Connector runtime models"), PackSource.BUILT_IN, Optional.empty());
        Pack.ResourcesSupplier supplier = new Pack.ResourcesSupplier() {
            @Override public PackResources openPrimary(PackLocationInfo location) { return new LegacyRuntimeModelsPack(location); }
            @Override public PackResources openFull(PackLocationInfo location, Pack.Metadata metadata) { return new LegacyRuntimeModelsPack(location); }
        };
        Pack pack = Pack.readMetaAndCreate(info, supplier, PackType.CLIENT_RESOURCES, new PackSelectionConfig(true, Pack.Position.BOTTOM, false));
        if (pack != null) event.addRepositorySource(consumer -> consumer.accept(pack));
    }

    @Override public IoSupplier<InputStream> getRootResource(String... elements) {
        if (elements.length != 1 || !elements[0].equals("pack.mcmeta")) return null;
        int format = SharedConstants.getCurrentVersion().getPackVersion(PackType.CLIENT_RESOURCES);
        byte[] bytes = ("{\"pack\":{\"pack_format\":" + format + ",\"description\":\"Legacy runtime models\"}}").getBytes(StandardCharsets.UTF_8);
        return () -> new ByteArrayInputStream(bytes);
    }

    @Override public IoSupplier<InputStream> getResource(PackType type, ResourceLocation location) {
        if (type != PackType.CLIENT_RESOURCES) return null;
        byte[] data = snapshot().get(location);
        return data == null ? null : () -> new ByteArrayInputStream(data);
    }

    @Override public void listResources(PackType type, String namespace, String path, ResourceOutput output) {
        if (type != PackType.CLIENT_RESOURCES) return;
        String prefix = path + "/";
        snapshot().forEach((id, bytes) -> {
            if (id.getNamespace().equals(namespace) && id.getPath().startsWith(prefix))
                output.accept(id, () -> new ByteArrayInputStream(bytes));
        });
    }

    @Override public Set<String> getNamespaces(PackType type) {
        if (type != PackType.CLIENT_RESOURCES) return Set.of();
        Set<String> result = new HashSet<>();
        snapshot().keySet().forEach(id -> result.add(id.getNamespace()));
        return result;
    }

    /** Freeze publication on the pack-opening thread before resource reads move to workers. */
    @Override public <T> T getMetadataSection(MetadataSectionSerializer<T> serializer) throws java.io.IOException {
        if (serializer.getMetadataSectionName().equals(net.minecraft.server.packs.resources.ResourceFilterSection.TYPE.getMetadataSectionName())) snapshot();
        return super.getMetadataSection(serializer);
    }

    @Override public void close() {}
}
