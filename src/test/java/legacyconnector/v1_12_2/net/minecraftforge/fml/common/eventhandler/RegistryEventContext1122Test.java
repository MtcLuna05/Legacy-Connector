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

    static final class ModelListener {
        final List<String> seen;
        ModelListener(List<String> seen) { this.seen = seen; }
        @SubscribeEvent public void on(legacyconnector.v1_12_2.net.minecraftforge.client.event.ModelRegistryEvent event) {
            seen.add(legacyconnector.v1_12_2.net.minecraftforge.fml.common.Loader.instance().activeModContainer().getModId());
        }
    }

    @Test void modelRegistryListenersUseRegistrationOwnerAndRestoreCaller() {
        var first = mod("first"); var second = mod("second"); var caller = mod("caller");
        var bus = new EventBus(); var seen = new ArrayList<String>();
        LegacyModContainer1122.setActive(first); bus.register(new ModelListener(seen));
        LegacyModContainer1122.setActive(second); bus.register(new ModelListener(seen));
        LegacyModContainer1122.setActive(caller);
        var event = new legacyconnector.v1_12_2.net.minecraftforge.client.event.ModelRegistryEvent();
        assertInstanceOf(IContextSetter.class, event);
        bus.post(event);
        assertEquals(List.of("first", "second"), seen);
        assertSame(caller, LegacyModContainer1122.active());
    }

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

    @Cancelable
    static final class ContextEvent extends Event implements IContextSetter {
        int calls; ModContainer owner;
        @Override public void setModContainer(ModContainer owner) { calls++; this.owner=owner; }
    }
    static final class GenericListener { @SubscribeEvent public void on(Event event) {} }
    static final class ContextListener { @SubscribeEvent public void on(ContextEvent event) {} }
    @Test void forgeOnlySetsContextForListenersWhoseDeclaredEventTypeSupportsIt() {
        var bus=new EventBus(); LegacyModContainer1122.setActive(mod("owner"));
        bus.register(new GenericListener()); bus.register(new ContextListener());
        var event=new ContextEvent(); bus.post(event);
        assertEquals(1,event.calls);
    }
    @Test void ownerlessRegistrationFallsBackToMinecraftContainer() {
        var bus=new EventBus(); var event=new ContextEvent();
        LegacyModContainer1122.setActive(null); bus.register(new ContextListener()); bus.post(event);
        assertNotNull(event.owner);
        assertEquals("minecraft", event.owner.getModId());
        assertNull(LegacyModContainer1122.active());
    }

    @Test void contextHookRunsBeforeCanceledFilter() {
        var bus=new EventBus(); LegacyModContainer1122.setActive(mod("owner")); bus.register(new ContextListener());
        var event=new ContextEvent(); event.setCanceled(true); bus.post(event);
        assertEquals(1,event.calls);
    }

    static final class GenericContext<T> extends GenericEvent<T> implements IContextSetter {
        int calls;
        GenericContext(Class<T> type) { super(type); }
        @Override public void setModContainer(ModContainer owner) { calls++; }
    }
    static final class GenericContextListener {
        int calls;
        @SubscribeEvent public void on(GenericContext<Item> event) { calls++; }
    }
    @Test void contextHookRunsBeforeGenericTypeFilter() {
        var bus=new EventBus(); var listener=new GenericContextListener();
        LegacyModContainer1122.setActive(mod("owner")); bus.register(listener);
        var event=new GenericContext<>(String.class); bus.post(event);
        assertEquals(1,event.calls); assertEquals(0,listener.calls);
    }

    private static int busId(EventBus bus) throws Exception {
        var field=EventBus.class.getDeclaredField("busID"); field.setAccessible(true); return field.getInt(bus);
    }
    static final class ObservingListener {
        final List<ModContainer> observed;
        ObservingListener(List<ModContainer> observed) { this.observed=observed; }
        @SubscribeEvent public void on(ContextEvent event) { observed.add(LegacyModContainer1122.active()); }
    }
    @Test void listenerListExposesTheAnnotatedOwnerAndContextWrapper() throws Exception {
        var bus=new EventBus(); var owner=mod("owner"); var caller=mod("caller"); var seen=new ArrayList<ModContainer>();
        LegacyModContainer1122.setActive(owner); bus.register(new ObservingListener(seen));
        var event=new ContextEvent(); var listeners=event.getListenerList().getListeners(busId(bus));
        LegacyModContainer1122.setActive(caller); assertEquals(1,listeners.length); listeners[0].invoke(event);
        assertEquals(List.of(owner),seen); assertSame(owner,event.owner); assertSame(caller,LegacyModContainer1122.active());
    }
    @Test void directlyRegisteredListenerRemainsRawDuringPostAndListInvocation() throws Exception {
        var bus=new EventBus(); var caller=mod("caller"); var seen=new ArrayList<ModContainer>(); var event=new ContextEvent(); int id=busId(bus);
        LegacyModContainer1122.setActive(mod("registration"));
        event.getListenerList().register(id, EventPriority.NORMAL, e -> seen.add(LegacyModContainer1122.active()));
        LegacyModContainer1122.setActive(caller); bus.post(event);
        for (IEventListener listener:event.getListenerList().getListeners(id)) listener.invoke(event);
        assertEquals(List.of(caller,caller),seen); assertEquals(0,event.calls); assertSame(caller,LegacyModContainer1122.active());
    }

    static final class AnnotatedAndDirect implements IEventListener {
        final List<String> calls = new ArrayList<>();
        @SubscribeEvent public void on(ContextEvent event) { calls.add("annotated"); }
        @Override public void invoke(Event event) { calls.add("direct"); }
    }
    @Test void annotatedListenerImplementingIEventListenerStillUsesAnnotatedWrapper() throws Exception {
        var bus=new EventBus(); var owner=mod("owner"); var listener=new AnnotatedAndDirect();
        LegacyModContainer1122.setActive(owner); bus.register(listener);
        var event=new ContextEvent(); var listeners=event.getListenerList().getListeners(busId(bus));
        assertEquals(1,listeners.length); listeners[0].invoke(event);
        assertEquals(List.of("annotated"),listener.calls); assertSame(owner,event.owner);
    }

    static final class PlainListener {
        final List<ModContainer> seen;
        PlainListener(List<ModContainer> seen) { this.seen=seen; }
        @SubscribeEvent public void on(Event event) { seen.add(LegacyModContainer1122.active()); }
    }
    @Test void plainAnnotatedListenersUsePostingOwnerInsteadOfRegistrantOrMinecraft() {
        var bus=new EventBus(); var caller=mod("caller"); var seen=new ArrayList<ModContainer>();
        LegacyModContainer1122.setActive(null); bus.register(new PlainListener(seen));
        LegacyModContainer1122.setActive(mod("registrant")); bus.register(new PlainListener(seen));
        LegacyModContainer1122.setActive(caller); bus.post(new Event());
        assertEquals(List.of(caller,caller),seen); assertSame(caller,LegacyModContainer1122.active());
    }
    @Test void directListenersRetainOwnerForFailedModCleanup() throws Exception {
        var bus=new EventBus(); var owner=mod("owner"); var seen=new ArrayList<String>(); var event=new ContextEvent();
        LegacyModContainer1122.setActive(owner);
        event.getListenerList().register(busId(bus),EventPriority.NORMAL,e -> seen.add("called"));
        org.kylepitcock.legacyconnector.core.event.ReflectiveEventBus.unregisterOwnerToken(owner);
        bus.post(event); assertTrue(seen.isEmpty());
    }

    @Test void worldRenderShiftPathPreservesPostingOwnerForOrdinaryHandlers() {
        var bus=new EventBus(); var caller=mod("caller"); var seen=new ArrayList<ModContainer>();
        LegacyModContainer1122.setActive(mod("registrant")); bus.register(new PlainListener(seen));
        LegacyModContainer1122.setActive(caller);
        try {
            org.kylepitcock.legacyconnector.v1_12_2.client.RenderShift1122.worldLast=true;
            bus.post(new Event());
            assertEquals(List.of(caller),seen); assertSame(caller,LegacyModContainer1122.active());
        } finally { org.kylepitcock.legacyconnector.v1_12_2.client.RenderShift1122.worldLast=false; }
    }

    @Test void nonOwnerRenderContextStillWrapsAnOrdinaryAnnotatedListener() {
        var calls=new ArrayList<String>();
        var adapter=new org.kylepitcock.legacyconnector.core.event.ReflectiveEventBus.Adapter() {
            public Class<? extends java.lang.annotation.Annotation> subscribeAnnotation() { return SubscribeEvent.class; }
            public Class<?> eventBaseClass() { return Event.class; }
            public int priority(java.lang.annotation.Annotation a) { return 0; }
            public boolean receiveCanceled(java.lang.annotation.Annotation a) { return false; }
            public boolean isCanceled(Object event) { return ((Event) event).isCanceled(); }
            public Object currentOwnerToken() { return "owner"; }
            public boolean entersOwner(Class<?> declared) { return false; }
            public boolean needsListenerContext(Class<?> declared) { return true; }
            public Object enterListener(Object owner, Class<?> declared) { calls.add("render-enter:"+owner); return "frame"; }
            public void exit(Object previous) { calls.add("render-exit:"+previous); }
        };
        var bus=new org.kylepitcock.legacyconnector.core.event.ReflectiveEventBus("render-context-test",adapter);
        class Handler { @SubscribeEvent public void on(Event e) { calls.add("handler"); } }
        bus.register(new Handler()); bus.post(new Event());
        assertEquals(List.of("render-enter:owner","handler","render-exit:frame"),calls);
    }

}
