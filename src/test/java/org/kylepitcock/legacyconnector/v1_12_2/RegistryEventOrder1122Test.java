package org.kylepitcock.legacyconnector.v1_12_2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class RegistryEventOrder1122Test {
    @Test
    void recipeHandlerSeesEarlierEntityBiomeAndCustomRegistrations() {
        var observed = new ArrayList<String>();
        var entities = new ArrayList<String>();
        var biomes = new ArrayList<String>();
        var custom = new ArrayList<String>();
        var events = List.of(
                new RegistryEventOrder1122.Named("zmod:later", () -> observed.add("later")),
                new RegistryEventOrder1122.Named("minecraft:recipes", () -> {
                    observed.add("recipes");
                    assertEquals(List.of("natura:imp"), List.copyOf(entities));
                    assertEquals(List.of("test:biome"), List.copyOf(biomes));
                    assertEquals(List.of("test:action"), List.copyOf(custom));
                }),
                new RegistryEventOrder1122.Named("minecraft:entities", () -> { observed.add("entities"); entities.add("natura:imp"); }),
                new RegistryEventOrder1122.Named("minecraft:biomes", () -> { observed.add("biomes"); biomes.add("test:biome"); }),
                new RegistryEventOrder1122.Named("amod:actions", () -> { observed.add("actions"); custom.add("test:action"); }),
                new RegistryEventOrder1122.Named("minecraft:potions", () -> observed.add("potions")),
                new RegistryEventOrder1122.Named("minecraft:potiontypes", () -> observed.add("potiontypes")),
                new RegistryEventOrder1122.Named("minecraft:enchantments", () -> observed.add("enchantments")),
                new RegistryEventOrder1122.Named("minecraft:dataserializers", () -> observed.add("dataserializers")),
                new RegistryEventOrder1122.Named("minecraft:soundevents", () -> observed.add("soundevents")),
                new RegistryEventOrder1122.Named("minecraft:villagerprofessions", () -> observed.add("villagerprofessions")),
                new RegistryEventOrder1122.Named("minecraft:foobar", () -> observed.add("interleaved")));
        RegistryEventOrder1122.dispatch(events, () -> observed.add("holders"));
        assertEquals(List.of("actions", "biomes", "dataserializers", "enchantments", "entities", "interleaved", "potions",
                "potiontypes", "recipes", "soundevents", "villagerprofessions", "later", "holders"), observed);
        assertTrue(events.getFirst().name().equals("zmod:later"), "dispatch must not mutate the caller's list");
    }
}
