package legacyconnector.v1_12_2.net.minecraftforge.registries;

import static org.junit.jupiter.api.Assertions.*;
import com.google.common.collect.HashBiMap;
import java.util.ArrayList;
import java.util.Map;
import java.util.Random;
import org.junit.jupiter.api.Test;

class TrackedRegistryBiMap1122Test {
    @Test void tracksEveryMutationRouteAndSharesInverseRevision() {
        var map = new TrackedRegistryBiMap1122<String, String>();
        long n = map.revision();
        map.put("a", "one"); assertTrue(map.revision() > n); n = map.revision();
        map.inverse().forcePut("two", "b"); assertTrue(map.revision() > n); n = map.revision();
        map.entrySet().iterator().next().setValue("three"); assertTrue(map.revision() > n); n = map.revision();
        map.values().remove("two"); assertTrue(map.revision() > n); n = map.revision();
        map.keySet().remove("a"); assertTrue(map.revision() > n);
        assertSame(map, map.inverse().inverse());
    }

    @Test void bulkAndInverseViewsInvalidateSnapshots() {
        var map = new TrackedRegistryBiMap1122<String, String>();
        map.putAll(Map.of("a", "one", "b", "two", "c", "three"));
        long n = map.revision();
        var inverseEntry = map.inverse().entrySet().iterator().next();
        inverseEntry.setValue("renamed");
        assertTrue(map.revision() > n); n = map.revision();
        map.entrySet().removeIf(e -> e.getKey().equals("renamed"));
        assertTrue(map.revision() > n); n = map.revision();
        var iter = map.inverse().entrySet().iterator();
        iter.next(); iter.remove();
        assertTrue(map.revision() > n); n = map.revision();
        map.values().clear();
        assertTrue(map.revision() > n);
        assertTrue(map.isEmpty());
    }

    @Test void writesThroughInverseShareTheOwnersMonitor() {
        Object owner = new Object();
        class Key {
            @Override public int hashCode() { assertTrue(Thread.holdsLock(owner)); return 7; }
        }
        var map = new TrackedRegistryBiMap1122<Key, String>(owner);
        var key = new Key();
        map.put(key, "first");
        map.inverse().forcePut("second", key);
        assertEquals("second", map.get(key));
    }

    @Test void matchesHashBiMapUnderMixedViewAndCollisionMutations() {
        var oracle = HashBiMap.<Integer, Integer>create();
        var actual = new TrackedRegistryBiMap1122<Integer, Integer>();
        var rng = new Random(0x5EED);
        for (int i = 0; i < 1000; i++) {
            int k = rng.nextInt(16), v = rng.nextInt(16);
            switch (rng.nextInt(6)) {
                case 0 -> { oracle.forcePut(k, v); actual.forcePut(k, v); }
                case 1 -> { oracle.inverse().forcePut(v, k); actual.inverse().forcePut(v, k); }
                case 2 -> { oracle.remove(k); actual.remove(k); }
                case 3 -> { oracle.values().remove(v); actual.values().remove(v); }
                case 4 -> {
                    if (!oracle.containsValue(v) || java.util.Objects.equals(oracle.get(k), v)) {
                        oracle.put(k, v); actual.put(k, v);
                    } else assertThrows(IllegalArgumentException.class, () -> actual.put(k, v));
                }
                default -> {
                    if (!oracle.isEmpty()) {
                        var expected = oracle.entrySet().iterator().next();
                        var observed = actual.entrySet().iterator().next();
                        assertEquals(expected, observed);
                        if (!oracle.containsValue(v) || java.util.Objects.equals(expected.getValue(), v)) {
                            expected.setValue(v); observed.setValue(v);
                        } else assertThrows(IllegalArgumentException.class, () -> observed.setValue(v));
                    }
                }
            }
            assertEquals(oracle, actual);
            assertEquals(oracle.inverse(), actual.inverse());
            assertEquals(new ArrayList<>(oracle.entrySet()), new ArrayList<>(actual.entrySet()));
        }
    }

    @Test void unmodifiableViewKeepsForgeEntryMutationAndFailFastIterator() {
        var actual = new TrackedRegistryBiMap1122<String, String>();
        actual.put("a", "one");
        var view = java.util.Collections.unmodifiableSet(actual.entrySet());
        long n = actual.revision();
        view.iterator().next().setValue("two");
        assertEquals("a", actual.inverse().get("two"));
        assertTrue(actual.revision() > n);
        var iterator = view.iterator();
        actual.put("b", "three");
        assertThrows(java.util.ConcurrentModificationException.class, iterator::next);
        assertThrows(UnsupportedOperationException.class, view::clear);
    }
}
