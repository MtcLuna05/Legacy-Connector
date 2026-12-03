package org.kylepitcock.legacyconnector.compat.mods.mysticalagriculture;

import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CropAliasesTest {
    @Test
    void onlyNativeContainersEnableTheNativeAliases() {
        Object legacy = new Object();
        Object nativeContainer = new Object();
        assertFalse(CropAliases.isNativeProvider(null, List.of(legacy)));
        assertFalse(CropAliases.isNativeProvider(legacy, List.of(legacy)));
        assertTrue(CropAliases.isNativeProvider(nativeContainer, List.of(legacy)));
    }
}
