package legacyconnector.v1_12_2.micdoodle8.mods.galacticraft.api.galaxies;

import java.util.List;
import java.util.Map;
import org.kylepitcock.legacyconnector.compat.galacticraft.CelestialRegistry1122;

public class GalaxyRegistry {
    public static Map<String, Planet> getRegisteredPlanets() { return CelestialRegistry1122.current().planets(); }
    public static Map<String, Moon> getRegisteredMoons() { return CelestialRegistry1122.current().moons(); }
    public static Map<String, Satellite> getRegisteredSatellites() { return CelestialRegistry1122.current().satellites(); }
    public static Map<String, SolarSystem> getRegisteredSolarSystems() { return CelestialRegistry1122.current().systems(); }

    public static List<Planet> getPlanetsForSolarSystem(SolarSystem system) {
        if (system == null) return List.of();
        return getRegisteredPlanets().values().stream()
                .filter(planet -> planet.getParentSolarSystem() != null && planet.getParentSolarSystem().getMainStar().equals(system.getMainStar())).toList();
    }

    public static List<Moon> getMoonsForPlanet(Planet planet) {
        if (planet == null) return List.of();
        return getRegisteredMoons().values().stream().filter(moon -> planet.equals(moon.getParentPlanet())).toList();
    }

    public static CelestialBody getCelestialBodyFromDimensionID(int id) {
        return CelestialRegistry1122.current().bodies().values().stream()
                .filter(body -> body.getReachable() && body.getDimensionID() == id).findFirst().orElse(null);
    }
}
