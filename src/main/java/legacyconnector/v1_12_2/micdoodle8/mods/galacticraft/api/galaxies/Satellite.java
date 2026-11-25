package legacyconnector.v1_12_2.micdoodle8.mods.galacticraft.api.galaxies;

public class Satellite extends CelestialBody {
    private Planet planet;

    public Satellite(String name) { super(name, "satellite"); }
    public Planet getParentPlanet() { return planet; }
    public Satellite setParentPlanet(Planet parent) { planet = parent; return this; }
}
