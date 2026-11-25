package legacyconnector.v1_12_2.betterquesting.api2.storage;

import java.util.List;

public interface IDatabase<T> {
    T getValue(int id);
    int getID(T value);
    int size();
    List<DBEntry<T>> getEntries();
    List<DBEntry<T>> bulkLookup(int... ids);
}
