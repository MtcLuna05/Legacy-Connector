package org.kylepitcock.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.init.SoundEvents;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraft.util.SoundEvent;
import legacyconnector.v1_12_2.net.minecraftforge.registries.RegistryManager;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class VanillaSoundStage1122Test {
    private static Object previousDist;
    private static Object previousLoadingModList;

    @BeforeAll static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        previousDist = dist.get(null);
        var instance = net.neoforged.fml.loading.LoadingModList.class.getDeclaredField("INSTANCE");
        instance.setAccessible(true);
        previousLoadingModList = instance.get(null);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @AfterAll static void restoreLoaderState() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, previousDist);
        var instance = net.neoforged.fml.loading.LoadingModList.class.getDeclaredField("INSTANCE");
        instance.setAccessible(true);
        instance.set(null, previousLoadingModList);
    }

    @Test void originalSoundIdsPopulateAndStageDoesNotTrackLaterEntries() {
        Registries1122R.initializeVanillaSoundEvents();
        var oldName = new ResourceLocation("minecraft:entity.armorstand.break");
        var renamedModern = net.minecraft.resources.ResourceLocation.withDefaultNamespace("entity.armor_stand.break");
        var registry = Registries1122.SOUND_EVENTS;
        assertSame(SoundEvents.ENTITY_ARMORSTAND_BREAK, registry.getValue(oldName));
        assertEquals(oldName, SoundEvents.ENTITY_ARMORSTAND_BREAK.getRegistryName());
        assertSame(net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.get(renamedModern), SoundEvents.ENTITY_ARMORSTAND_BREAK.mcc$modern);
        assertEquals(0, registry.getID(SoundEvents.AMBIENT_CAVE));
        assertEquals(9, registry.getID(SoundEvents.BLOCK_BREWING_STAND_BREW));
        int expectedId = 0;
        for (String legacyName : VanillaSoundIds1122.IDS.values()) {
            var registered = registry.getValue(new ResourceLocation("minecraft", legacyName));
            assertNotNull(registered, legacyName);
            assertEquals(expectedId, registry.getID(registered), legacyName);
            assertSame(registered, registry.getValue(expectedId), legacyName);
            expectedId++;
        }
        assertEquals(549, expectedId);
        var stage = new RegistryManager("TEST_VANILLA");
        var key = new ResourceLocation("minecraft:soundevents");
        stage.mcc$capture(java.util.Map.of(key, registry));
        var snapshot = stage.getRegistry(SoundEvent.class);
        assertSame(SoundEvents.ENTITY_ARMORSTAND_BREAK, snapshot.getValue(oldName));
        assertNull(snapshot.getValue(new ResourceLocation("minecraft:block.cherry_wood.break")));
        var added = new SoundEvent(new ResourceLocation("test:later"));
        added.setRegistryName("test:later");
        registry.registerVanilla(added);
        try {
            assertSame(added, registry.getValue(new ResourceLocation("test:later")));
            assertNull(snapshot.getValue(new ResourceLocation("test:later")));
        } finally {
            registry.remove(new ResourceLocation("test:later"));
        }
    }

    @Test void originalVillagerProfessionsAreAvailableToVanillaStage() {
        legacyconnector.v1_12_2.net.minecraftforge.fml.common.registry.VillagerRegistry.mcc$registerVanilla();
        var stage = new RegistryManager("TEST_VANILLA_PROFESSIONS");
        var key = new ResourceLocation("minecraft:villagerprofessions");
        stage.mcc$capture(java.util.Map.of(key, Registries1122.VILLAGER_PROFESSIONS));
        var snapshot = stage.getRegistry(legacyconnector.v1_12_2.net.minecraftforge.fml.common.registry.VillagerRegistry.VillagerProfession.class);
        for (String id : List.of("farmer", "librarian", "priest", "smith", "butcher", "nitwit")) {
            var name = new ResourceLocation("minecraft", id);
            assertNotNull(snapshot.getValue(name), id);
            assertSame(Registries1122.VILLAGER_PROFESSIONS.getValue(name), snapshot.getValue(name));
        }
    }
}
