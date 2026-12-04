package org.kylepitcock.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.*;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraftforge.registries.IForgeRegistryEntry;
import org.junit.jupiter.api.Test;

class RegistryNamesBacking1122Test {
    private static class Entry extends IForgeRegistryEntry.Impl<Entry> {}

    @Test void liveEntryReplacementInvalidatesRegistrySnapshotsAndInverse() {
        var registry = new Registries1122.Reg<>(Entry.class, e -> {});
        var name = new ResourceLocation("test:one");
        var first = new Entry().setRegistryName(name);
        var replacement = new Entry().setRegistryName(name);
        registry.register(first);
        var oldValues = registry.getValues();
        var entries = registry.getEntries();
        entries.iterator().next().setValue(replacement);
        assertSame(first, oldValues.getFirst()); // previously returned value lists are immutable snapshots
        assertSame(replacement, registry.getValue(name));
        assertSame(replacement, registry.getValues().getFirst());
        assertNull(registry.getKey(first));
        assertEquals(name, registry.getKey(replacement));
        assertTrue(registry.containsValue(replacement));
        assertFalse(registry.containsValue(first));
    }

    @Test void liveEntryViewSeesLaterMutationsAndRejectsDuplicateValue() {
        var registry = new Registries1122.Reg<>(Entry.class, e -> {});
        var one = new Entry().setRegistryName(new ResourceLocation("test:one"));
        var two = new Entry().setRegistryName(new ResourceLocation("test:two"));
        var entries = registry.getEntries();
        var keys = registry.getKeys();
        var values = registry.getValuesCollection();
        registry.register(one); registry.register(two);
        assertEquals(2, entries.size());
        assertTrue(keys.contains(one.getRegistryName()));
        assertTrue(values.contains(one));
        assertThrows(UnsupportedOperationException.class, () -> keys.remove(one.getRegistryName()));
        assertThrows(UnsupportedOperationException.class, () -> values.remove(one));
        assertThrows(IllegalArgumentException.class, () -> entries.iterator().next().setValue(two));
        assertSame(one, registry.getValue(one.getRegistryName()));
        assertSame(two, registry.getValue(two.getRegistryName()));
    }
}
