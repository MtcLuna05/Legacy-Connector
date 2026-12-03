package org.kylepitcock.legacyconnector.v1_12_2.bridge;

/** Initializes vanilla entries used by the legacy registries. */
public final class Registries1122R {
    private Registries1122R() {}

    /** The vanilla potion types as entries of the registry (idempotent). */
    public static void registerVanillaPotionTypes() {
        Vanilla1122.registerPotionTypes(Registries1122.POTION_TYPES.getRegistrySuperType());
    }

    public static void initializeVanillaConstants() {
        // the vanilla effects and enchantments become registry entries when their constant classes load
        for (String c : new String[] {"legacyconnector.v1_12_2.net.minecraft.init.MobEffects", "legacyconnector.v1_12_2.net.minecraft.init.Enchantments"}) {
            try {
                Class.forName(c, true, Registries1122R.class.getClassLoader());
            } catch (ClassNotFoundException | LinkageError e) {
                // the constants stay unregistered
            }
        }
    }
}
