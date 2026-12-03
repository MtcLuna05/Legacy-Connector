package legacyconnector.v1_12_2.net.minecraft.item;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_12_2.net.minecraft.util.text.TextFormatting;
import legacyconnector.v1_12_2.net.minecraftforge.common.util.EnumHelper;
import org.junit.jupiter.api.Test;

class EnumRarityTest {
    @Test
    void genericEnumLookupAndForgeExtensionSeeTheSameConstants() throws Throwable {
        assertSame(EnumRarity.COMMON, Enum.valueOf(EnumRarity.class, "COMMON"));
        // Force both JVM enum caches to exist before Forge extends the enum.
        assertEquals(4, EnumRarity.class.getEnumConstants().length);
        var added = EnumHelper.addRarity("LC_TEST_RARITY", TextFormatting.AQUA, "Test rarity");
        assertNotNull(added);
        assertTrue(EnumRarity.class.isEnum());
        assertSame(added, Enum.valueOf(EnumRarity.class, "LC_TEST_RARITY"));
        assertSame(added, EnumRarity.valueOf("LC_TEST_RARITY"));
        assertSame(added, EnumHelper.addRarity("LC_TEST_RARITY", TextFormatting.WHITE, "ignored"));
        assertEquals(4, added.ordinal());
        assertEquals(5, EnumRarity.class.getEnumConstants().length);
        assertEquals("Test rarity", added.getName());
        assertSame(TextFormatting.AQUA, added.getColor());
        var generic = EnumHelper.addEnum(EnumRarity.class, "LC_TEST_GENERIC",
                new Class<?>[] {TextFormatting.class, String.class}, new Object[] {TextFormatting.GOLD, "Generic"});
        assertNotNull(generic);
        assertSame(generic, Enum.valueOf(EnumRarity.class, "LC_TEST_GENERIC"));
        // Pre-existing invokevirtual instructions name EnumRarity as owner. JVM resolution must
        // still find these methods now they are inherited from java.lang.Enum.
        var lookup = java.lang.invoke.MethodHandles.lookup();
        assertEquals("COMMON", lookup.findVirtual(EnumRarity.class, "name",
                java.lang.invoke.MethodType.methodType(String.class)).invoke(EnumRarity.COMMON));
        assertEquals(0, (int) lookup.findVirtual(EnumRarity.class, "ordinal",
                java.lang.invoke.MethodType.methodType(int.class)).invoke(EnumRarity.COMMON));
        assertTrue((int) lookup.findVirtual(EnumRarity.class, "compareTo",
                java.lang.invoke.MethodType.methodType(int.class, Object.class)).invoke(EnumRarity.COMMON, generic) < 0);
    }
}
