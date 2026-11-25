package org.kylepitcock.legacyconnector.loader.compat;

import java.util.ArrayList;
import java.util.List;
import org.kylepitcock.legacyconnector.loader.LibraryBridges.Bridge;

/** Optional native providers for old 1.12.2 library entry points. */
public final class NativeApiBridges1122 {
    private NativeApiBridges1122() {}

    public static List<Bridge> with(List<Bridge> others) {
        var entries = new ArrayList<>(others);
        entries.add(new Bridge("immersiveengineering", "blusunrize/immersiveengineering/api/tool/BelljarHandler", "immersiveengineering", "belljar1122"));
        entries.add(new Bridge("mysticalagradditions", "com/blakebr0/mysticalagradditions/lib/CropType", "mysticalagradditions", "crops1122"));
        entries.add(new Bridge("avaritia", "morph/avaritia/", "avaritia", "avaritia1122"));
        entries.add(new Bridge("galacticraftcore", "micdoodle8/mods/galacticraft/api/galaxies/", "galacticraft", "galacticraft1122"));
        entries.add(new Bridge("galacticraftcore", "micdoodle8/mods/galacticraft/core/GalacticraftCore", "galacticraft", "galacticraft1122"));
        return List.copyOf(entries);
    }
}
