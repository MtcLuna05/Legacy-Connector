package org.kylepitcock.legacyconnector.compat.ftbquests;

import dev.ftb.mods.ftbquests.client.FTBQuestsClient;
import dev.ftb.mods.ftbquests.quest.BaseQuestFile;
import dev.ftb.mods.ftbquests.quest.Quest;
import dev.ftb.mods.ftbquests.quest.ServerQuestFile;
import dev.ftb.mods.ftbquests.quest.TeamData;
import dev.ftb.mods.ftbteams.api.FTBTeamsAPI;
import dev.ftb.mods.ftbteams.api.Team;
import dev.ftb.mods.ftbteams.api.client.KnownClientPlayer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.UUID;
import legacyconnector.v1_12_2.betterquesting.api.api.QuestingAPI;
import legacyconnector.v1_12_2.betterquesting.api.enums.EnumQuestState;
import legacyconnector.v1_12_2.betterquesting.api.questing.IQuest;
import legacyconnector.v1_12_2.betterquesting.api.questing.IQuestDatabase;
import legacyconnector.v1_12_2.betterquesting.api2.storage.DBEntry;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraft.server.MinecraftServer;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/** Better Questing database view over the current side's migrated FTB quest book. */
public final class MigratedQuestDatabase implements IQuestDatabase {
    // The importer reserves this range for non-negative Better Questing quest database keys.
    private static final long QUEST_BASE = 2L << 48;

    private static boolean migrated(long id) {
        return id >= QUEST_BASE && id <= QUEST_BASE + Integer.MAX_VALUE;
    }

    private static BaseQuestFile file() {
        if (FMLCommonHandler.instance().getEffectiveSide().isServer()) return ServerQuestFile.INSTANCE;
        return FTBQuestsClient.getClientQuestFile();
    }

    @Override
    public IQuest getValue(int id) {
        if (id < 0) return null;
        BaseQuestFile file = file();
        return file != null && file.getQuest(QUEST_BASE + id) != null ? new Handle(id) : null;
    }

    @Override
    public int getID(IQuest value) {
        return value instanceof Handle handle && handle.quest() != null ? handle.id : -1;
    }

    @Override
    public List<DBEntry<IQuest>> getEntries() {
        BaseQuestFile file = file();
        if (file == null) return List.of();
        List<DBEntry<IQuest>> entries = new ArrayList<>();
        file.forAllQuests(quest -> {
            if (migrated(quest.id)) {
                int id = (int) quest.id;
                entries.add(new DBEntry<>(id, new Handle(id)));
            }
        });
        entries.sort(null);
        return List.copyOf(entries);
    }

    @Override
    public int size() {
        return getEntries().size();
    }

    @Override
    public List<DBEntry<IQuest>> bulkLookup(int... ids) {
        List<DBEntry<IQuest>> entries = new ArrayList<>();
        Arrays.stream(ids).sorted().distinct().forEach(id -> {
            IQuest quest = getValue(id);
            if (quest != null) entries.add(new DBEntry<>(id, quest));
        });
        return entries;
    }

    // Resolve the current quest on each call. Retaining an old native Quest across a reload
    // or a disconnect would read the previous book, or write to another world's progress.
    private record Handle(int id) implements IQuest {
        Quest quest() {
            BaseQuestFile file = file();
            return file == null ? null : file.getQuest(QUEST_BASE + id);
        }

        private TeamData progress(Quest quest, UUID playerId) {
            if (quest == null || playerId == null) return null;
            BaseQuestFile file = quest.getQuestFile();
            var teams = FTBTeamsAPI.api();
            UUID teamId;
            if (file.isServerSide()) {
                if (!teams.isManagerLoaded()) return null;
                teamId = teams.getManager().getTeamForPlayerID(playerId).map(Team::getId).orElse(null);
            } else {
                if (!teams.isClientManagerLoaded()) return null;
                teamId = teams.getClientManager().getKnownPlayer(playerId).map(KnownClientPlayer::teamId).orElse(null);
            }
            return teamId == null ? null : file.getNullableTeamData(teamId);
        }

        @Override
        public boolean isComplete(UUID playerId) {
            Quest quest = quest();
            TeamData team = progress(quest, playerId);
            return team != null && team.isCompleted(quest);
        }

        @Override
        public boolean isUnlocked(UUID playerId) {
            Quest quest = quest();
            TeamData team = progress(quest, playerId);
            return team != null && team.canStartTasks(quest);
        }

        @Override
        public boolean hasClaimed(UUID playerId) {
            Quest quest = quest();
            if (quest == null) return false;
            if (quest.getRewards().isEmpty()) return true;
            TeamData team = progress(quest, playerId);
            return team != null && quest.getRewards().stream().allMatch(reward -> team.isRewardClaimed(playerId, reward));
        }

        @Override
        public boolean canClaim(EntityPlayer player) {
            UUID playerId = QuestingAPI.getQuestingUUID(player);
            Quest quest = quest();
            TeamData team = progress(quest, playerId);
            return team != null && team.isCompleted(quest) && team.canStartTasks(quest)
                    && !hasClaimed(playerId) && quest.getRewards().stream().allMatch(reward ->
                            team.isRewardClaimed(playerId, reward) || team.isRewardReadyToClaim(playerId, reward));
        }

        @Override
        public EnumQuestState getState(UUID playerId) {
            if (isComplete(playerId)) return hasClaimed(playerId) ? EnumQuestState.COMPLETED : EnumQuestState.UNCLAIMED;
            return isUnlocked(playerId) ? EnumQuestState.UNLOCKED : EnumQuestState.LOCKED;
        }

        @Override
        public int[] getRequirements() {
            Quest quest = quest();
            if (quest == null) return new int[0];
            return quest.streamDependencies().filter(dep -> migrated(dep.id)).mapToInt(dep -> (int) dep.id).toArray();
        }

        @Override
        public void setComplete(UUID playerId, long timestamp) {
            updateCompletion(playerId, timestamp, false);
        }

        @Override
        public void setClaimed(UUID playerId, long timestamp) {
            updateCompletion(playerId, timestamp, true);
        }

        private void updateCompletion(UUID playerId, long timestamp, boolean claimed) {
            MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
            if (server == null || !server.isSameThread()) {
                throw new IllegalStateException("Quest progress must be changed on the server thread");
            }
            Quest quest = quest();
            TeamData team = progress(quest, playerId);
            if (team == null || team.isLocked()) return;
            // Legacy timestamps count world ticks. The native save stores epoch milliseconds.
            long age = Math.clamp(server.overworld().getGameTime() - Math.max(0, timestamp), 0, System.currentTimeMillis() / 50);
            Date date = new Date(System.currentTimeMillis() - age * 50);
            team.setStarted(quest.id, date);
            team.setCompleted(quest.id, date);
            for (var reward : quest.getRewards()) {
                if (claimed) team.markRewardAsClaimed(playerId, reward, date.getTime());
                else if (team.isRewardClaimed(playerId, reward)) team.resetReward(playerId, reward);
            }
            team.markDirty();
        }
    }
}
