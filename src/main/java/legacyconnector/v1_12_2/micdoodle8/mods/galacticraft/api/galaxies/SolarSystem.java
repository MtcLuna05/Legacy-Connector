package legacyconnector.v1_12_2.micdoodle8.mods.galacticraft.api.galaxies;

public class SolarSystem {
    private final String name;
    private final Star star;

    public SolarSystem(Star star) { this.name = star.getName(); this.star = star; }
    public String getName() { return name; }
    public Star getMainStar() { return star; }
}
