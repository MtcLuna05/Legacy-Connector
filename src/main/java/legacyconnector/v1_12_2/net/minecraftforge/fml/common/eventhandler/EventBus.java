package legacyconnector.v1_12_2.net.minecraftforge.fml.common.eventhandler;

import java.lang.annotation.Annotation;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.ModContainer;
import org.kylepitcock.legacyconnector.core.event.ReflectiveEventBus;

public class EventBus {
    private static final ReflectiveEventBus.Adapter ADAPTER = new ReflectiveEventBus.Adapter() {
        @Override
        public Class<? extends Annotation> subscribeAnnotation() {
            return SubscribeEvent.class;
        }

        @Override
        public Class<?> eventBaseClass() {
            return Event.class;
        }

        @Override
        public int priority(Annotation subscribe) {
            return 4 - ((SubscribeEvent) subscribe).priority().ordinal();
        }

        @Override
        public boolean receiveCanceled(Annotation subscribe) {
            return ((SubscribeEvent) subscribe).receiveCanceled();
        }

        @Override
        public boolean isCanceled(Object event) {
            return ((Event) event).isCanceled();
        }

        @Override
        public Object currentOwnerToken() {
            return org.kylepitcock.legacyconnector.v1_12_2.LegacyModContainer1122.active();
        }

        @Override
        public Object currentOwnerToken(Class<?> declaredEventType) {
            ModContainer active = org.kylepitcock.legacyconnector.v1_12_2.LegacyModContainer1122.active();
            return active != null || !IContextSetter.class.isAssignableFrom(declaredEventType) ? active
                    : legacyconnector.v1_12_2.net.minecraftforge.fml.common.Loader.instance().getMinecraftModContainer();
        }

        @Override
        public Object currentDirectOwnerToken() {
            return org.kylepitcock.legacyconnector.v1_12_2.LegacyModContainer1122.active();
        }

        @Override
        public boolean entersOwner(Class<?> declaredEventType) {
            return IContextSetter.class.isAssignableFrom(declaredEventType);
        }

        @Override
        public boolean contextBeforeFilters(Class<?> declaredEventType) {
            return IContextSetter.class.isAssignableFrom(declaredEventType);
        }

        @Override
        public boolean needsListenerContext(Class<?> declaredEventType) {
            return entersOwner(declaredEventType) || org.kylepitcock.legacyconnector.v1_12_2.client.RenderShift1122.worldLast;
        }

        @Override
        public Object enter(Object ownerToken) {
            return enterListener(ownerToken, IContextSetter.class);
        }

        @Override
        public Object enterListener(Object ownerToken, Class<?> declaredEventType) {
            boolean ownerChanged = entersOwner(declaredEventType);
            ModContainer previous = org.kylepitcock.legacyconnector.v1_12_2.LegacyModContainer1122.active();
            if (ownerChanged) org.kylepitcock.legacyconnector.v1_12_2.LegacyModContainer1122.setActive((ModContainer) ownerToken);
            try {
                boolean shifted = org.kylepitcock.legacyconnector.v1_12_2.client.RenderShift1122.worldLast
                        && org.kylepitcock.legacyconnector.v1_12_2.client.ClientEvents1122.enterOwner(ownerToken);
                return new ListenerContext(previous, ownerChanged, shifted);
            } catch (RuntimeException | Error failure) {
                if (ownerChanged) org.kylepitcock.legacyconnector.v1_12_2.LegacyModContainer1122.setActive(previous);
                throw failure;
            }
        }

        @Override
        public void beforeInvoke(Object event, Class<?> declaredEventType, Object ownerToken) {
            if (IContextSetter.class.isAssignableFrom(declaredEventType) && event instanceof IContextSetter setter) {
                setter.setModContainer((ModContainer) ownerToken);
            }
        }

        @Override
        public void exit(Object saved) {
            ListenerContext context = (ListenerContext) saved;
            if (context.shifted()) org.kylepitcock.legacyconnector.v1_12_2.client.ClientEvents1122.exitOwner(true);
            if (context.ownerChanged()) org.kylepitcock.legacyconnector.v1_12_2.LegacyModContainer1122.setActive(context.previous());
        }
    };

    /** Retained for binary compatibility with earlier shim builds. */
    private record Shifted(Object previous) {}
    private record ListenerContext(ModContainer previous, boolean ownerChanged, boolean shifted) {}

    private static final java.util.concurrent.ConcurrentHashMap<Integer, EventBus> BUSES = new java.util.concurrent.ConcurrentHashMap<>();
    private static final java.util.concurrent.atomic.AtomicInteger NEXT_ID = new java.util.concurrent.atomic.AtomicInteger();
    // Forge exposes these fields to coremods which install prebuilt IEventListeners.
    private final int busID = NEXT_ID.getAndIncrement();
    private final java.util.concurrent.ConcurrentHashMap<Object, java.util.ArrayList<IEventListener>> listeners = new java.util.concurrent.ConcurrentHashMap<>();
    final ReflectiveEventBus delegate;

    static EventBus mcc$byId(int bus) {
        return BUSES.get(bus);
    }

    void mcc$clear() {
        listeners.clear();
        delegate.clear(null);
    }

    public EventBus() {
        this("legacy-1.12.2");
    }

    public EventBus(String name) {
        delegate = new ReflectiveEventBus(name, ADAPTER);
        BUSES.put(busID, this);
    }

    public void register(Object target) {
        delegate.register(target);
    }

    public void unregister(Object target) {
        var direct = listeners.remove(target);
        if (direct != null) direct.forEach(delegate::unregister);
        delegate.unregister(target);
    }

    /** @return true if the event was canceled */
    public boolean post(Event event) {
        return delegate.post(event);
    }

    /** Bridge helper: runs the action once a listener of the event type exists. */
    public void mcc$whenListened(Class<? extends Event> type, Runnable action) {
        delegate.whenListened(type, action);
    }

    /** Bridge helper: avoids building legacy event objects nobody listens to. */
    public boolean mcc$hasListeners(Class<? extends Event> type) {
        return delegate.hasListeners(type);
    }
}
