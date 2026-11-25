package legacyconnector.v1_12_2.micdoodle8.mods.galacticraft.api.galaxies;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.kylepitcock.legacyconnector.compat.galacticraft.CelestialRegistry1122;

/** GC4 identifies a body by its translation key even when registry entries are rebuilt. */
public abstract class CelestialBody {
    private final String name;
    private final String kind;
    private ResourceLocation world;
    private int tier;
    private Component title;

    protected CelestialBody(String name, String kind) {
        this.name = name;
        this.kind = kind;
        this.title = Component.translatable(getUnlocalizedName());
    }

    public String getName() { return name; }
    public String getUnlocalizedName() { return kind + "." + name; }
    public String getTranslationKey() { return getUnlocalizedName(); }
    public String getLocalizedName() { return title.getString(); }
    public boolean getReachable() { return world != null; }
    public int getTierRequirement() { return tier; }
    public int getDimensionID() { return CelestialRegistry1122.dimensionId(world); }

    public void mcc$bind(ResourceLocation dimension, int accessWeight, Component display) {
        this.world = dimension;
        this.tier = accessWeight;
        this.title = display;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof CelestialBody body && getUnlocalizedName().equals(body.getUnlocalizedName());
    }

    @Override
    public int hashCode() { return getUnlocalizedName().hashCode(); }
}
