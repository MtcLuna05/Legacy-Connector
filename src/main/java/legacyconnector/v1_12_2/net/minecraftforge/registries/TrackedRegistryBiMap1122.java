package legacyconnector.v1_12_2.net.minecraftforge.registries;

import com.google.common.collect.BiMap;
import com.google.common.collect.HashBiMap;
import java.util.AbstractMap;
import java.util.AbstractSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;

/**
 * Unwired registry-index experiment. Mutations through either direction and collection
 * views share a revision so callers can invalidate immutable cached value snapshots.
 * Operations use the owning registry's monitor; an iterator remains fail-fast rather
 * than holding the lock across iteration.
 */
final class TrackedRegistryBiMap1122<K, V> extends AbstractMap<K, V> implements BiMap<K, V> {
    private static final class Revision { long value; }
    private final BiMap<K, V> delegate;
    private final Revision revision;
    private final Object lock;
    private TrackedRegistryBiMap1122<V, K> inverse;

    TrackedRegistryBiMap1122() { this(new Object()); }
    TrackedRegistryBiMap1122(Object lock) { this(HashBiMap.create(), new Revision(), lock); }
    private TrackedRegistryBiMap1122(BiMap<K, V> delegate, Revision revision, Object lock) { this.delegate = delegate; this.revision = revision; this.lock = lock; }
    long revision() { synchronized (lock) { return revision.value; } }
    private void changed() { revision.value++; }

    @Override public int size() { synchronized (lock) { return delegate.size(); } }
    @Override public boolean containsKey(Object key) { synchronized (lock) { return delegate.containsKey(key); } }
    @Override public boolean containsValue(Object value) { synchronized (lock) { return delegate.containsValue(value); } }
    @Override public V get(Object key) { synchronized (lock) { return delegate.get(key); } }
    @Override public V put(K key, V value) { synchronized (lock) { try { return delegate.put(key, value); } finally { changed(); } } }
    @Override public V forcePut(K key, V value) { synchronized (lock) { try { return delegate.forcePut(key, value); } finally { changed(); } } }
    @Override public V remove(Object key) { synchronized (lock) { try { return delegate.remove(key); } finally { changed(); } } }
    @Override public void clear() { synchronized (lock) { try { delegate.clear(); } finally { changed(); } } }
    @Override public void putAll(Map<? extends K, ? extends V> map) { synchronized (lock) { try { delegate.putAll(map); } finally { changed(); } } }

    @Override public BiMap<V, K> inverse() {
        synchronized (lock) {
            if (inverse == null) {
                inverse = new TrackedRegistryBiMap1122<>(delegate.inverse(), revision, lock);
                inverse.inverse = this;
            }
            return inverse;
        }
    }
    @Override public Set<V> values() { return inverse().keySet(); }

    @Override public Set<Entry<K, V>> entrySet() {
        return new AbstractSet<>() {
            @Override public int size() { return TrackedRegistryBiMap1122.this.size(); }
            @Override public void clear() { TrackedRegistryBiMap1122.this.clear(); }
            @Override public Iterator<Entry<K, V>> iterator() {
                final Iterator<Entry<K, V>> iterator;
                synchronized (lock) { iterator = delegate.entrySet().iterator(); }
                return new Iterator<>() {
                    @Override public boolean hasNext() { synchronized (lock) { return iterator.hasNext(); } }
                    @Override public Entry<K, V> next() {
                        final Entry<K, V> actual;
                        synchronized (lock) { actual = iterator.next(); }
                        return new Entry<>() {
                            @Override public K getKey() { synchronized (lock) { return actual.getKey(); } }
                            @Override public V getValue() { synchronized (lock) { return actual.getValue(); } }
                            @Override public V setValue(V value) { synchronized (lock) { try { return actual.setValue(value); } finally { changed(); } } }
                            @Override public boolean equals(Object other) { synchronized (lock) { return actual.equals(other); } }
                            @Override public int hashCode() { synchronized (lock) { return actual.hashCode(); } }
                            @Override public String toString() { synchronized (lock) { return actual.toString(); } }
                        };
                    }
                    @Override public void remove() { synchronized (lock) { try { iterator.remove(); } finally { changed(); } } }
                };
            }
        };
    }
}
