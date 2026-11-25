package org.kylepitcock.legacyconnector.compat.galacticraft;

import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.concurrent.atomic.AtomicBoolean;
import legacyconnector.v1_12_2.micdoodle8.mods.galacticraft.api.galaxies.CelestialBody;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import org.kylepitcock.legacyconnector.core.LegacyMods;
import org.kylepitcock.legacyconnector.v1_12_2.bridge.EntityBridge1122;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Consult the addon's original per-player capability before GC5 accepts a destination. */
@EventBusSubscriber(modid = "legacyconnector")
public final class ResearchTravel1122 {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/Galacticraft");
    private static final AtomicBoolean reported = new AtomicBoolean();
    private static boolean installed;

    private ResearchTravel1122() {}

    @SubscribeEvent
    public static synchronized void install(ServerAboutToStartEvent event) {
        var addon = LegacyMods.byLegacyId("planetprogression");
        if (installed || addon == null || LegacyMods.byLegacyId("galacticraftcore") != null
                || !ModList.get().isLoaded("galacticraft")) return;

        try {
            Class<?> events = Class.forName("dev.galacticraft.api.event.CelestialEvents");
            Class<?> listenerType = Class.forName(events.getName() + "$BeforeTravel");
            Class<?> resultType = Class.forName("dev.architectury.event.EventResult");
            Object pass = resultType.getMethod("pass").invoke(null);
            Object denied = resultType.getMethod("interruptFalse").invoke(null);
            Object beforeTravel = events.getField("BEFORE_TRAVEL").get(null);
            Object listener = Proxy.newProxyInstance(listenerType.getClassLoader(), new Class<?>[]{listenerType}, (proxy, method, args) -> switch (method.getName()) {
                case "beforeTravel" -> mayTravel((ServerPlayer) args[0], args[2]) ? pass : denied;
                case "equals" -> proxy == args[0];
                case "hashCode" -> System.identityHashCode(proxy);
                case "toString" -> "Planet Progression research";
                default -> throw new UnsupportedOperationException(method.toString());
            });
            Class.forName("dev.architectury.event.Event").getMethod("register", Object.class).invoke(beforeTravel, listener);
            installed = true;
        } catch (ReflectiveOperationException | LinkageError e) {
            LOG.error("Unable to register Planet Progression research with Galacticraft travel", e);
        }
    }

    static boolean mayTravel(ServerPlayer player, Object destination) {
        try {
            var registry = player.registryAccess().registryOrThrow(CelestialRegistry1122.KEY);
            var key = registry.getKey(destination);
            var body = CelestialRegistry1122.snapshot(player.registryAccess(), registry).bodies().get(key);
            if (body == null) throw new IllegalStateException("Unmapped Galacticraft destination " + key);
            var addon = LegacyMods.byLegacyId("planetprogression");
            if (addon == null || addon.mainClass == null) throw new IllegalStateException("Missing Planet Progression runtime");
            var hooks = Class.forName(addon.mainClass.getPackageName() + ".api.research.ResearchHooksMP", false, addon.mainClass.getClassLoader());
            Method unlocked = hooks.getMethod("hasUnlockedCelestialBody", EntityPlayerMP.class, CelestialBody.class);
            if (Boolean.TRUE.equals(unlocked.invoke(null, EntityBridge1122.wrap(player), body))) return true;
            player.sendSystemMessage(Component.translatableWithFallback("legacyconnector.travel.research_required",
                    "Research %s before travelling there.", body.getLocalizedName()));
        } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
            if (reported.compareAndSet(false, true)) LOG.error("Unable to verify destination research, blocking travel", e);
            player.sendSystemMessage(Component.translatableWithFallback("legacyconnector.travel.research_unavailable",
                    "Destination research could not be checked."));
        }
        return false;
    }
}
