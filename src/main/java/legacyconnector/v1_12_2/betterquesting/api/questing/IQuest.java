package legacyconnector.v1_12_2.betterquesting.api.questing;

import java.util.UUID;
import legacyconnector.v1_12_2.betterquesting.api.enums.EnumQuestState;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;

public interface IQuest {
    boolean isComplete(UUID player);
    boolean isUnlocked(UUID player);
    boolean hasClaimed(UUID player);
    boolean canClaim(EntityPlayer player);
    void setComplete(UUID player, long timestamp);
    void setClaimed(UUID player, long timestamp);
    EnumQuestState getState(UUID player);
    int[] getRequirements();
}
