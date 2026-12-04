package legacyconnector.v1_12_2.net.minecraftforge.registries;

/** Forge's vanilla registry wrappers stop accepting registrations after locking. */
public interface ILockableRegistry {
    void lock();
}
