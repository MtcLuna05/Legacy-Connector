package legacyconnector.v1_12_2.betterquesting.api2.storage;

import java.util.Objects;

public final class DBEntry<T> implements Comparable<DBEntry<T>> {
    private final int id;
    private final T value;

    public DBEntry(int id, T value) {
        if (id < 0) throw new IllegalArgumentException("Entry ID cannot be negative");
        this.id = id;
        this.value = Objects.requireNonNull(value, "Entry value cannot be null");
    }

    public int getID() { return id; }
    public T getValue() { return value; }
    public int compareTo(DBEntry<T> other) { return Integer.compare(id, other.id); }

    @Override
    public boolean equals(Object obj) {
        return obj instanceof DBEntry<?> other && id == other.id && Objects.equals(value, other.value);
    }

    @Override
    public int hashCode() { return Objects.hash(id, value); }
}
