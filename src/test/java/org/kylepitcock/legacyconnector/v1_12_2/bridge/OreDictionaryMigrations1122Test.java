package org.kylepitcock.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.StringReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;

class OreDictionaryMigrations1122Test {
    @Test
    void readsEvidenceBackedConcreteAliasRows() throws Exception {
        try (var resource = getClass().getClassLoader().getResourceAsStream("legacyconnector/ore-dictionary-migrations.tsv")) {
            var rows = OreDictionaryMigrations1122.parse(new InputStreamReader(resource, StandardCharsets.UTF_8));
            assertEquals(1, rows.size());
            var row = rows.getFirst();
            assertEquals("blockEnchantedGravitite", row.oreName());
            assertEquals("aether_legacy:enchanted_gravitite", row.legacyId());
            assertEquals(0, row.metadata());
            assertEquals("aether:enchanted_gravitite", row.modernId());
        }
    }

    @Test
    void rejectsWildcardAndConflictingStackMappings() {
        String header = "ore_name\tlegacy_id\tmetadata\tmodern_id\n";
        assertThrows(IllegalArgumentException.class, () -> OreDictionaryMigrations1122.parse(new StringReader(
                header + "oreBlock\told:block\t32767\tnew:block\n")));
        assertThrows(IllegalArgumentException.class, () -> OreDictionaryMigrations1122.parse(new StringReader(
                header + "oreBlock\told:block\t0\tnew:block\noreOther\told:block\t0\tnew:other\n")));
    }

    @Test
    void permitsSeveralConcreteInputsForOneOreName() throws Exception {
        var rows = OreDictionaryMigrations1122.parse(new StringReader(
                "ore_name\tlegacy_id\tmetadata\tmodern_id\n"
                        + "ingotCopper\told:materials\t0\tnew:copper_ingot\n"
                        + "ingotCopper\told:materials\t1\tnew:copper_ingot_variant\n"));
        assertEquals(List.of(0, 1), rows.stream().map(OreDictionaryMigrations1122.Mapping::metadata).toList());
    }
}
