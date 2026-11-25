package legacyconnector.v1_12_2.micdoodle8.mods.galacticraft.api.galaxies;

public class Moon extends CelestialBody {
    private Planet planet;

    public Moon(String name) { super(name, "moon"); }
    public Planet getParentPlanet() { return planet; }
    public Moon setParentPlanet(Planet parent) { planet = parent; return this; }
}
