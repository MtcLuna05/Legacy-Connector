package org.kylepitcock.legacyconnector.compat.galacticraft;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import java.io.IOException;
import java.lang.ref.WeakReference;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;
import legacyconnector.v1_12_2.micdoodle8.mods.galacticraft.api.galaxies.*;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import org.kylepitcock.legacyconnector.v1_12_2.bridge.EventBridge1122;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Views of GC5 datapack bodies. GC4 addons also enumerate bodies during item registration, before a world exists. */
public final class CelestialRegistry1122 {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/Galacticraft");
    public static final ResourceKey<Registry<Object>> KEY = ResourceKey.createRegistryKey(ResourceLocation.parse("galacticraft:celestial_body"));
    private static WeakReference<Registry<?>> source = new WeakReference<>(null);
    private static Snapshot active;
    private static Snapshot bootstrap;

    public record Snapshot(Map<ResourceLocation, CelestialBody> bodies, Map<String, SolarSystem> systems,
                           Map<String, Planet> planets, Map<String, Moon> moons, Map<String, Satellite> satellites) {}

    private CelestialRegistry1122() {}

    public static synchronized Snapshot current() {
        var server = ServerLifecycleHooks.getCurrentServer();
        RegistryAccess registries = server != null ? server.registryAccess() : null;
        if (registries == null && net.neoforged.fml.loading.FMLEnvironment.dist.isClient()) registries = Client.registries();
        if (registries != null) {
            var registry = registries.registry(KEY).orElse(null);
            if (registry != null) return snapshot(registries, registry);
        }
        if (bootstrap == null) bootstrap = build(builtinBodies());
        return bootstrap;
    }

    public static synchronized Snapshot snapshot(RegistryAccess access, Registry<Object> registry) {
        if (source.get() != registry || active == null) {
            Map<ResourceLocation, JsonObject> data = new TreeMap<>();
            try {
                // Use GC's codec so network-synchronized registries and datapack overrides share one projection.
                Class<?> type = Class.forName("dev.galacticraft.api.universe.celestialbody.CelestialBody");
                @SuppressWarnings("unchecked") Codec<Object> codec = (Codec<Object>) type.getField("DIRECT_CODEC").get(null);
                var ops = access.createSerializationContext(JsonOps.INSTANCE);
                for (var entry : registry.entrySet()) {
                    var key = entry.getKey().location();
                    codec.encodeStart(ops, entry.getValue()).resultOrPartial(message -> LOG.warn("Reading celestial body {}: {}", key, message))
                            .ifPresent(value -> data.put(key, value.getAsJsonObject()));
                }
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("Cannot read the native Galacticraft celestial registry", e);
            }
            active = build(data);
            source = new WeakReference<>(registry);
        }
        return active;
    }

    private static Map<ResourceLocation, JsonObject> builtinBodies() {
        Map<ResourceLocation, JsonObject> bodies = new TreeMap<>();
        for (var file : ModList.get().getModFiles()) {
            Path data = file.getFile().findResource("data");
            if (!Files.isDirectory(data)) continue;
            try (var namespaces = Files.list(data)) {
                for (Path ns : namespaces.toList()) {
                    Path root = ns.resolve("galacticraft/celestial_body");
                    if (!Files.isDirectory(root)) continue;
                    try (var paths = Files.walk(root)) {
                        for (Path path : paths.filter(p -> p.toString().endsWith(".json")).toList()) {
                            String name = root.relativize(path).toString().replace('\\', '/');
                            var id = ResourceLocation.fromNamespaceAndPath(ns.getFileName().toString(), name.substring(0, name.length() - 5));
                            try (var reader = Files.newBufferedReader(path)) {
                                bodies.put(id, JsonParser.parseReader(reader).getAsJsonObject());
                            } catch (IOException | RuntimeException e) {
                                LOG.warn("Reading bundled celestial body {}", id, e);
                            }
                        }
                    }
                }
            } catch (IOException e) {
                LOG.warn("Reading bundled celestial resources from {}", data, e);
            }
        }
        return bodies;
    }

    static Snapshot build(Map<ResourceLocation, JsonObject> definitions) {
        Map<ResourceLocation, CelestialBody> bodies = new LinkedHashMap<>();
        Map<ResourceLocation, ResourceLocation> parents = new LinkedHashMap<>();
        Map<String, SolarSystem> systems = new LinkedHashMap<>();
        Map<String, Planet> planets = new LinkedHashMap<>();
        Map<String, Moon> moons = new LinkedHashMap<>();
        Map<String, Satellite> satellites = new LinkedHashMap<>();
        for (var entry : definitions.entrySet()) {
            ResourceLocation id = entry.getKey();
            JsonObject json = entry.getValue(), config = json.getAsJsonObject("config");
            if (config == null) continue;
            String type = json.get("type").getAsString();
            var parent = location(config.get("parent"));
            parents.put(id, parent);
            String name = switch (id.toString()) {
                case "galacticraft:earth" -> "overworld";
                case "galacticraft:asteroid" -> "asteroids";
                default -> id.getPath();
            };
            CelestialBody body;
            if (type.endsWith(":star")) {
                var star = new Star(name);
                systems.put(name, new SolarSystem(star));
                body = star;
            } else if (type.endsWith(":satellite")) {
                var satellite = new Satellite(name);
                satellites.put(name, satellite);
                body = satellite;
            } else if (parent != null && definitions.containsKey(parent)
                    && !definitions.get(parent).get("type").getAsString().endsWith(":star")) {
                var moon = new Moon(name);
                moons.put(name, moon);
                body = moon;
            } else {
                var planet = new Planet(name);
                planets.put(name, planet);
                body = planet;
            }
            Component label = config.has("name") ? ComponentSerialization.CODEC.parse(JsonOps.INSTANCE, config.get("name"))
                    .result().orElse(Component.literal(name)) : Component.literal(name);
            body.mcc$bind(location(config.get("world")), config.has("access_weight") ? config.get("access_weight").getAsInt() : 0, label);
            bodies.put(id, body);
        }
        bodies.forEach((key, body) -> {
            var parentKey = parents.get(key);
            var parent = parentKey == null ? null : bodies.get(parentKey);
            if (body instanceof Moon moon && parent instanceof Planet planet) moon.setParentPlanet(planet);
            if (body instanceof Satellite station && parent instanceof Planet planet) station.setParentPlanet(planet);
            if (body instanceof Planet planet && parent instanceof Star star) planet.setParentSolarSystem(systems.get(star.getName()));
        });
        return new Snapshot(Collections.unmodifiableMap(bodies), Collections.unmodifiableMap(systems),
                Collections.unmodifiableMap(planets), Collections.unmodifiableMap(moons), Collections.unmodifiableMap(satellites));
    }

    private static ResourceLocation location(JsonElement value) {
        return value == null || !value.isJsonPrimitive() ? null : ResourceLocation.tryParse(value.getAsString());
    }

    public static int dimensionId(ResourceLocation world) {
        return world == null ? 0 : EventBridge1122.dimensionId(ResourceKey.create(Registries.DIMENSION, world));
    }

    private static final class Client {
        static RegistryAccess registries() {
            var mc = net.minecraft.client.Minecraft.getInstance();
            return mc != null && mc.getConnection() != null ? mc.getConnection().registryAccess() : null;
        }
    }
}
