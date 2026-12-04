package legacyconnector.v1_12_2.net.minecraftforge.fml.common.eventhandler;

import static org.junit.jupiter.api.Assertions.*;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import legacyconnector.v1_12_2.net.minecraft.item.Item;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraftforge.event.RegistryEvent;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.ModContainer;
import legacyconnector.v1_12_2.net.minecraftforge.registries.IForgeRegistry;
import org.kylepitcock.legacyconnector.v1_12_2.LegacyModContainer1122;

class RegistryEventContext1122Test {
    private static ModContainer mod(String id) {
        return (ModContainer) Proxy.newProxyInstance(ModContainer.class.getClassLoader(), new Class<?>[]{ModContainer.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getModId", "getName", "getVersion", "getDisplayVersion", "toString" -> id;
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "equals" -> proxy == args[0];
                    default -> null;
                });
    }
    @SuppressWarnings("unchecked") private static IForgeRegistry<Item> registry() {
        return (IForgeRegistry<Item>) Proxy.newProxyInstance(IForgeRegistry.class.getClassLoader(), new Class<?>[]{IForgeRegistry.class},
                (proxy, method, args) -> method.getName().equals("getRegistrySuperType") ? Item.class : null);
    }
    @AfterEach void clearOwner() { LegacyModContainer1122.setActive(null); }

    @Test void registerEventInheritsForgeNoOpSetterWithoutChangingActiveMod() {
        var first=mod("first"); var other=mod("other");
        LegacyModContainer1122.setActive(first);
        var event=new RegistryEvent.Register<>(registry());
        assertInstanceOf(IContextSetter.class,event);
        event.setModContainer(other); // bytecode invokes the method on Register itself, as real mods do
        assertSame(first, LegacyModContainer1122.active());
    }

    static final class Receiver {
        final List<String> seen;
        Receiver(List<String> seen) { this.seen=seen; }
        @SubscribeEvent public void on(RegistryEvent.MissingMappings<Item> event) {
            seen.add(LegacyModContainer1122.active().getModId()+":"+event.getMappings().get(0).key.getNamespace());
        }
    }
    @Test void missingMappingsReceiveTheOwnerOfEachListenerAndRestoreCaller() {
        var first=mod("first"); var second=mod("second"); var caller=mod("caller");
        var bus=new EventBus(); var seen=new ArrayList<String>();
        LegacyModContainer1122.setActive(first); bus.register(new Receiver(seen));
        LegacyModContainer1122.setActive(second); bus.register(new Receiver(seen));
        LegacyModContainer1122.setActive(caller);
        var reg=registry(); var mappings=List.of(
                new RegistryEvent.MissingMappings.Mapping<>(reg,new ResourceLocation("first:one"),1),
                new RegistryEvent.MissingMappings.Mapping<>(reg,new ResourceLocation("second:two"),2));
        bus.post(new RegistryEvent.MissingMappings<>(new ResourceLocation("minecraft:items"),reg,mappings));
        assertEquals(List.of("first:first","second:second"),seen);
        assertSame(caller,LegacyModContainer1122.active());
    }

    static final class ContextEvent extends Event implements IContextSetter {
        int calls;
        @Override public void setModContainer(ModContainer owner) { calls++; }
    }
    static final class GenericListener { @SubscribeEvent public void on(Event event) {} }
    static final class ContextListener { @SubscribeEvent public void on(ContextEvent event) {} }
    @Test void forgeOnlySetsContextForListenersWhoseDeclaredEventTypeSupportsIt() {
        var bus=new EventBus(); LegacyModContainer1122.setActive(mod("owner"));
        bus.register(new GenericListener()); bus.register(new ContextListener());
        var event=new ContextEvent(); bus.post(event);
        assertEquals(1,event.calls);
    }
}
