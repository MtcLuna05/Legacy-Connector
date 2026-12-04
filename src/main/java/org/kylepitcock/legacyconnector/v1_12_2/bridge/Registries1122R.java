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

    /** Populate the 1.12 sound registry in its original order before taking the VANILLA stage. */
    public static void initializeVanillaSoundEvents() {
        for (String field : VanillaSoundIds1122.IDS.keySet()) {
            try {
                var sound = (legacyconnector.v1_12_2.net.minecraft.util.SoundEvent)
                        legacyconnector.v1_12_2.net.minecraft.init.SoundEvents.class.getField(field).get(null);
                Registries1122.SOUND_EVENTS.registerVanilla(sound);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("missing 1.12 sound constant " + field, e);
            }
        }
    }
}
