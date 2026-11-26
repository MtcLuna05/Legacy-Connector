package legacyconnector.v1_12_2.net.minecraft.block;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class HarvestLevelsTest {
    @Test void eachMetadataSlotStoresToolAndLevelIndependently() {
        var harvest = new HarvestLevels();
        assertNull(harvest.tool(0));
        assertEquals(-1, harvest.level(0));
        harvest.set(0, "pickaxe", 2);
        harvest.set(1, "shovel", 1);
        assertEquals("pickaxe", harvest.tool(0));
        assertEquals(2, harvest.level(0));
        assertEquals("shovel", harvest.tool(1));
        assertEquals(1, harvest.level(1));
        harvest.set(1, null, -1);
        assertNull(harvest.tool(1));
        assertEquals(-1, harvest.level(1));
        assertEquals(2, harvest.level(0));
    }
}
