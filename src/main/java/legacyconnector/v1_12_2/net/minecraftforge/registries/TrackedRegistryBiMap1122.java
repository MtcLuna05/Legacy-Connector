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
 * Like Forge's HashBiMap this is not independently thread-safe.
 */
final class TrackedRegistryBiMap1122<K, V> extends AbstractMap<K, V> implements BiMap<K, V> {
    private static final class Revision { long value; }
    private final BiMap<K, V> delegate;
    private final Revision revision;
    private TrackedRegistryBiMap1122<V, K> inverse;

    TrackedRegistryBiMap1122() { this(HashBiMap.create(), new Revision()); }
    private TrackedRegistryBiMap1122(BiMap<K, V> delegate, Revision revision) { this.delegate = delegate; this.revision = revision; }
    long revision() { return revision.value; }
    private void changed() { revision.value++; }

    @Override public int size() { return delegate.size(); }
    @Override public boolean containsKey(Object key) { return delegate.containsKey(key); }
    @Override public boolean containsValue(Object value) { return delegate.containsValue(value); }
    @Override public V get(Object key) { return delegate.get(key); }
    @Override public V put(K key, V value) { try { return delegate.put(key, value); } finally { changed(); } }
    @Override public V forcePut(K key, V value) { try { return delegate.forcePut(key, value); } finally { changed(); } }
    @Override public V remove(Object key) { try { return delegate.remove(key); } finally { changed(); } }
    @Override public void clear() { try { delegate.clear(); } finally { changed(); } }
    @Override public void putAll(Map<? extends K, ? extends V> map) { try { delegate.putAll(map); } finally { changed(); } }

    @Override public BiMap<V, K> inverse() {
        if (inverse == null) {
            inverse = new TrackedRegistryBiMap1122<>(delegate.inverse(), revision);
            inverse.inverse = this;
        }
        return inverse;
    }
    @Override public Set<V> values() { return inverse().keySet(); }

    @Override public Set<Entry<K, V>> entrySet() {
        return new AbstractSet<>() {
            @Override public int size() { return delegate.size(); }
            @Override public void clear() { TrackedRegistryBiMap1122.this.clear(); }
            @Override public Iterator<Entry<K, V>> iterator() {
                var iterator = delegate.entrySet().iterator();
                return new Iterator<>() {
                    @Override public boolean hasNext() { return iterator.hasNext(); }
                    @Override public Entry<K, V> next() {
                        var actual = iterator.next();
                        return new Entry<>() {
                            @Override public K getKey() { return actual.getKey(); }
                            @Override public V getValue() { return actual.getValue(); }
                            @Override public V setValue(V value) { try { return actual.setValue(value); } finally { changed(); } }
                            @Override public boolean equals(Object other) { return actual.equals(other); }
                            @Override public int hashCode() { return actual.hashCode(); }
                            @Override public String toString() { return actual.toString(); }
                        };
                    }
                    @Override public void remove() { try { iterator.remove(); } finally { changed(); } }
                };
            }
        };
    }
}
