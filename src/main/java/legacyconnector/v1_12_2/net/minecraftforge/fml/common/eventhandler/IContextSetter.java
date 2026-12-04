package legacyconnector.v1_12_2.net.minecraftforge.fml.common.eventhandler;

/** Event hook called with each listener's owner before that listener runs. */
public interface IContextSetter {
    default void setModContainer(legacyconnector.v1_12_2.net.minecraftforge.fml.common.ModContainer mod) {
        // Forge's default does nothing; event types that need the owner override this hook.
    }
}
