package org.kylepitcock.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.*;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraftforge.registries.IForgeRegistryEntry;
import legacyconnector.v1_12_2.net.minecraftforge.registries.RegistryBuilder;
import org.junit.jupiter.api.Test;

class RegistryNamesBacking1122Test {
    private static class Entry extends IForgeRegistryEntry.Impl<Entry> {}
    private static class OtherEntry extends IForgeRegistryEntry.Impl<OtherEntry> {}

    @Test void stageLookupNeverFallsBackToLiveVanillaOrAdoptsItems() {
        var stage = new legacyconnector.v1_12_2.net.minecraftforge.registries.RegistryManager("COPY");
        var registry = new Registries1122.Reg<>(legacyconnector.v1_12_2.net.minecraft.item.Item.class, e -> {});
        var copy = registry.mcc$replayForStage(stage);
        copy.freeze();
        var missing = new ResourceLocation("minecraft:stone");
        assertNull(copy.getValue(missing));
        var unknown = new legacyconnector.v1_12_2.net.minecraft.item.Item();
        unknown.setRegistryName(new ResourceLocation("test:unseen"));
        assertEquals(-1, copy.getID(unknown));
        assertTrue(copy.getValues().isEmpty());
    }

    @Test void stageCallbacksSeeTheirOwnAndPreviouslyReplayedRegistries() throws Exception {
        var stage = new legacyconnector.v1_12_2.net.minecraftforge.registries.RegistryManager("COPY");
        var firstKey = new ResourceLocation("test:first");
        var secondKey = new ResourceLocation("test:second");
        var first = new Registries1122.Reg<>(Entry.class, e -> {});
        var second = new Registries1122.Reg<>(OtherEntry.class, e -> {});
        var observations = new java.util.ArrayList<String>();
        first.mcc$addCreateCallback((r, s) -> {
            assertNull(s.getRegistry(firstKey));
            observations.add("first:create");
        });
        first.mcc$addClearCallback((r, s) -> {
            assertSame(r, s.getRegistry(firstKey));
            assertSame(r, s.getRegistry(Entry.class));
            assertNull(java.util.concurrent.CompletableFuture.supplyAsync(() -> s.getRegistry(firstKey)).join());
            observations.add("first:clear");
        });
        second.mcc$addClearCallback((r, s) -> {
            assertSame(r, s.getRegistry(secondKey));
            assertNotNull(s.getRegistry(firstKey));
            observations.add("second");
        });
        var source = new java.util.LinkedHashMap<ResourceLocation, legacyconnector.v1_12_2.net.minecraftforge.registries.IForgeRegistry<?>>();
        source.put(firstKey, first);
        source.put(secondKey, second);
        stage.mcc$capture(source);
        assertEquals(java.util.List.of("first:create", "first:clear", "second"), observations);
        assertNotNull(stage.getRegistry(firstKey));
        assertNotNull(stage.getRegistry(secondKey));
    }

    @Test void failedStageReplayKeepsPreviouslyPublishedStage() {
        var stage = new legacyconnector.v1_12_2.net.minecraftforge.registries.RegistryManager("COPY");
        var key = new ResourceLocation("test:entries");
        var old = new Registries1122.Reg<>(Entry.class, e -> {}).mcc$replayForStage(stage);
        stage.mcc$publishStage(java.util.Map.of(key, old));
        var failing = new Registries1122.Reg<>(Entry.class, e -> {});
        failing.mcc$addClearCallback((r, s) -> {
            assertSame(r, s.getRegistry(key));
            throw new IllegalStateException("expected test failure");
        });
        assertThrows(IllegalStateException.class, () -> stage.mcc$capture(java.util.Map.of(key, failing)));
        assertSame(old, stage.getRegistry(key));
    }

    @Test void freezeRejectsMutationUntilUnfrozen() {
        var registry = new Registries1122.Reg<>(Entry.class, e -> {});
        var first = new Entry().setRegistryName(new ResourceLocation("test:frozen_first"));
        var second = new Entry().setRegistryName(new ResourceLocation("test:frozen_second"));
        registry.register(first);
        registry.freeze();
        assertTrue(registry.isLocked());
        assertThrows(IllegalStateException.class, () -> registry.register(second));
        assertThrows(IllegalStateException.class, () -> registry.add(-1, second, null));
        assertThrows(IllegalStateException.class, () -> registry.remove(first.getRegistryName()));
        assertEquals(0, registry.add(-1, first, null));
        registry.unfreeze();
        registry.register(second);
        assertSame(second, registry.getValue(second.getRegistryName()));
    }

    @Test void stageManagerPublishesDistinctRegistryByNameAndExactType() {
        var stage = new legacyconnector.v1_12_2.net.minecraftforge.registries.RegistryManager("COPY");
        var active = new Registries1122.Reg<>(Entry.class, e -> {});
        var entry = new Entry().setRegistryName(new ResourceLocation("test:stage_entry"));
        active.register(entry);
        var copy = active.mcc$replayForStage(stage);
        var key = new ResourceLocation("test:entries");
        stage.mcc$publishStage(java.util.Map.of(key, copy));
        assertSame(copy, stage.getRegistry(key));
        assertSame(copy, stage.getRegistry(Entry.class));
        assertNull(stage.getRegistry(IForgeRegistryEntry.class));
        assertEquals(key, stage.getName(copy));
        assertThrows(IllegalArgumentException.class, () -> stage.mcc$publishStage(java.util.Map.of(key, active)));
        assertSame(copy, stage.getRegistry(key));
        assertNotSame(legacyconnector.v1_12_2.net.minecraftforge.registries.RegistryManager.ACTIVE,
                legacyconnector.v1_12_2.net.minecraftforge.registries.RegistryManager.FROZEN);
    }

    @Test void stageReplayCreatesClearsAndReplaysOverrideCallbacksInOrder() {
        var calls = new java.util.ArrayList<String>();
        var builder = new RegistryBuilder<Entry>().setType(Entry.class)
                .add((legacyconnector.v1_12_2.net.minecraftforge.registries.IForgeRegistry.CreateCallback<Entry>)
                        (r, s) -> calls.add(s.getName() + ":create"))
                .add((legacyconnector.v1_12_2.net.minecraftforge.registries.IForgeRegistry.ClearCallback<Entry>)
                        (r, s) -> calls.add(s.getName() + ":clear"))
                .add((legacyconnector.v1_12_2.net.minecraftforge.registries.IForgeRegistry.AddCallback<Entry>)
                        (r, s, id, value, old) -> calls.add(s.getName() + ":add:" + id + ":" + (old != null)));
        var registry = (Registries1122.Reg<Entry>) builder.create();
        var original = new Entry().setRegistryName(new ResourceLocation("test:replay"));
        var replacement = new Entry().setRegistryName(original.getRegistryName());
        registry.add(4, original, "first");
        registry.add(4, replacement, "second");
        calls.clear();
        var stage = new legacyconnector.v1_12_2.net.minecraftforge.registries.RegistryManager("COPY");
        var copy = registry.mcc$replayForStage(stage);
        assertEquals(java.util.List.of("COPY:create", "COPY:clear", "COPY:add:4:false", "COPY:add:4:true"), calls);
        assertSame(replacement, copy.getValue(4));
        assertSame(replacement, original.delegate.get());
    }

    @Test void stageCopyReportsItsOwnStageAndDoesNotRedirectActiveDelegate() {
        var registry = new Registries1122.Reg<>(Entry.class, e -> {});
        var original = new Entry().setRegistryName(new ResourceLocation("test:stage"));
        registry.register(original);
        var stage = new legacyconnector.v1_12_2.net.minecraftforge.registries.RegistryManager("TEST_STAGE");
        var copy = registry.mcc$copyIndexes(stage);
        var seenStages = new java.util.ArrayList<legacyconnector.v1_12_2.net.minecraftforge.registries.RegistryManager>();
        copy.mcc$addCallback((r, s, id, value, old) -> seenStages.add(s));
        var replacement = new Entry().setRegistryName(original.getRegistryName());
        copy.add(-1, replacement, "owner");
        assertSame(original, original.delegate.get());
        assertSame(original, registry.getValue(original.getRegistryName()));
        assertSame(replacement, copy.getValue(original.getRegistryName()));
        assertEquals(java.util.List.of(stage), seenStages);
    }

    @Test void internalAddUsesRequestedIdAndTracksOwnedOverrides() {
        var registry = new Registries1122.Reg<>(Entry.class, e -> {});
        var one = new Entry().setRegistryName(new ResourceLocation("test:add_one"));
        var two = new Entry().setRegistryName(new ResourceLocation("test:add_two"));
        assertEquals(7, registry.add(7, one, null));
        assertEquals(0, registry.add(7, two, "example"));
        assertEquals(7, registry.add(-1, one, null));
        var replacement = new Entry().setRegistryName(one.getRegistryName());
        assertThrows(IllegalStateException.class, () -> registry.add(-1, replacement, null));
        var oldValues = new java.util.ArrayList<Entry>();
        registry.mcc$addCallback((r, stage, id, value, old) -> oldValues.add(old));
        assertEquals(7, registry.add(-1, replacement, "example"));
        assertSame(replacement, registry.getValue(7));
        assertSame(replacement, one.delegate.get());
        assertEquals(java.util.List.of(one), oldValues);
    }

    @Test void copiedIndexesPreserveReservationsAndAreIndependent() {
        var registry = new Registries1122.Reg<>(Entry.class, e -> {});
        var one = new Entry().setRegistryName(new ResourceLocation("test:copy_one"));
        var two = new Entry().setRegistryName(new ResourceLocation("test:copy_two"));
        registry.register(one); registry.register(two);
        registry.remove(one.getRegistryName());
        var copy = registry.mcc$copyIndexes();
        assertNull(copy.getValue(0));
        assertSame(two, copy.getValue(1));
        var three = new Entry().setRegistryName(new ResourceLocation("test:copy_three"));
        copy.register(three);
        assertEquals(2, copy.getID(three));
        assertFalse(registry.containsKey(three.getRegistryName()));
        registry.remove(two.getRegistryName());
        assertSame(two, copy.getValue(two.getRegistryName()));
    }

    @Test void ownerIndexUsesNameNamespaceAndSurvivesOrdinaryRemove() throws Exception {
        var registry = new Registries1122.Reg<>(Entry.class, e -> {});
        var entry = new Entry().setRegistryName(new ResourceLocation("example:one"));
        registry.register(entry);
        var field = legacyconnector.v1_12_2.net.minecraftforge.registries.ForgeRegistry.class.getDeclaredField("owners");
        field.setAccessible(true);
        var owners = (com.google.common.collect.BiMap<?, ?>) field.get(registry);
        var owner = owners.inverse().get(entry);
        var ownerField = owner.getClass().getDeclaredField("owner");
        ownerField.setAccessible(true);
        assertEquals("example", ownerField.get(owner));
        registry.remove(entry.getRegistryName());
        assertSame(owner, owners.inverse().get(entry));
    }

    @Test void ownerIndexUsesActiveModInsteadOfNameNamespace() throws Exception {
        var loader = legacyconnector.v1_12_2.net.minecraftforge.fml.common.Loader.instance();
        var previous = loader.activeModContainer();
        var metadata = new legacyconnector.v1_12_2.net.minecraftforge.fml.common.ModMetadata();
        metadata.modId = "OwnerMod";
        try {
            loader.setActiveModContainer(new legacyconnector.v1_12_2.net.minecraftforge.fml.common.DummyModContainer(metadata));
            var registry = new Registries1122.Reg<>(Entry.class, e -> {});
            var entry = new Entry().setRegistryName(new ResourceLocation("other:one"));
            registry.register(entry);
            var field = legacyconnector.v1_12_2.net.minecraftforge.registries.ForgeRegistry.class.getDeclaredField("owners");
            field.setAccessible(true);
            var owner = ((com.google.common.collect.BiMap<?, ?>) field.get(registry)).inverse().get(entry);
            var ownerField = owner.getClass().getDeclaredField("owner");
            ownerField.setAccessible(true);
            assertEquals("ownermod", ownerField.get(owner));
        } finally {
            loader.setActiveModContainer(previous);
        }
    }

    @Test void builderRangeIsInclusiveAndExhaustionDoesNotRegister() {
        var registry = (Registries1122.Reg<Entry>) new RegistryBuilder<Entry>().setType(Entry.class).setIDRange(5, 6).create();
        var one = new Entry().setRegistryName(new ResourceLocation("test:range_one"));
        var two = new Entry().setRegistryName(new ResourceLocation("test:range_two"));
        var three = new Entry().setRegistryName(new ResourceLocation("test:range_three"));
        registry.register(one); registry.register(two);
        assertEquals(5, registry.getID(one));
        assertEquals(6, registry.getID(two));
        assertThrows(RuntimeException.class, () -> registry.register(three));
        assertFalse(registry.containsKey(three.getRegistryName()));
    }

    @Test void setMaxIdResetsRangeMinimum() {
        var registry = (Registries1122.Reg<Entry>) new RegistryBuilder<Entry>().setType(Entry.class).setIDRange(5, 9).setMaxID(1).create();
        var one = new Entry().setRegistryName(new ResourceLocation("test:max_one"));
        registry.register(one);
        assertEquals(0, registry.getID(one));
    }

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
        // Forge's names and ids are independent; direct entry mutation does not rewrite IDs.
        assertEquals(0, registry.getID(first));
        assertEquals(-1, registry.getID(replacement));
    }

    @Test void removingAnEntryDoesNotRenumberOrReuseTheReservedId() {
        var registry = new Registries1122.Reg<>(Entry.class, e -> {});
        var one = new Entry().setRegistryName(new ResourceLocation("test:one"));
        var two = new Entry().setRegistryName(new ResourceLocation("test:two"));
        var three = new Entry().setRegistryName(new ResourceLocation("test:three"));
        registry.register(one); registry.register(two); registry.register(three);
        assertEquals(0, registry.getID(one));
        assertEquals(1, registry.getID(two));
        assertEquals(2, registry.getID(three));
        assertSame(two, registry.remove(two.getRegistryName()));
        assertNull(registry.getValue(1));
        assertEquals(2, registry.getID(three));
        var four = new Entry().setRegistryName(new ResourceLocation("test:four"));
        registry.register(four);
        assertEquals(3, registry.getID(four));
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
