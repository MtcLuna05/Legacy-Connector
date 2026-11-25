package legacyconnector.v1_12_2.micdoodle8.mods.galacticraft.api.galaxies;

public class Planet extends CelestialBody {
    private SolarSystem system;

    public Planet(String name) { super(name, "planet"); }
    public SolarSystem getParentSolarSystem() { return system; }
    public Planet setParentSolarSystem(SolarSystem parent) { system = parent; return this; }
}
