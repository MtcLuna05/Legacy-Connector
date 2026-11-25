package legacyconnector.v1_12_2.betterquesting.api.api;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.kylepitcock.legacyconnector.compat.ftbquests.MigratedQuestDatabase;

public class QuestingAPI {
    private static final Map<ApiKey<?>, Object> apis = new ConcurrentHashMap<>();
    static {
        apis.put(ApiReference.QUEST_DB, new MigratedQuestDatabase());
    }

    public static <T> void registerAPI(ApiKey<T> key, T api) {
        if (apis.putIfAbsent(key, api) != null) throw new IllegalArgumentException("Key cannot be registered twice");
    }

    @SuppressWarnings("unchecked")
    public static <T> T getAPI(ApiKey<T> key) {
        return key == null ? null : (T) apis.get(key);
    }

    public static UUID getQuestingUUID(EntityPlayer player) {
        return player == null ? null : player.getUniqueID();
    }

    public static Logger getLogger() {
        return LogManager.getLogger("betterquesting");
    }
}
