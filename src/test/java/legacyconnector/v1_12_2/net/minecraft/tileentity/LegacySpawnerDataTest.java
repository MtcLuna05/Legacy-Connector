package legacyconnector.v1_12_2.net.minecraft.tileentity;

import static org.junit.jupiter.api.Assertions.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import org.junit.jupiter.api.Test;

class LegacySpawnerDataTest {
    @Test void convertsLegacyEntityAndWeightedEntriesWithoutMutatingSource() {
        var source = new CompoundTag();
        var spider = new CompoundTag(); spider.putString("id", "Spider"); spider.putString("CustomName", "test");
        source.put("SpawnData", spider);
        var entries = new ListTag(); var weighted = new CompoundTag(); var pigman = new CompoundTag();
        pigman.putString("id", "minecraft:zombie_pigman"); weighted.put("Entity", pigman); weighted.putInt("Weight", 7); entries.add(weighted);
        source.put("SpawnPotentials", entries);
        var converted = MobSpawnerBaseLogic.mcc$modernSpawnerData(source);
        var entity = converted.getCompound("SpawnData").getCompound("entity");
        assertEquals("minecraft:spider", entity.getString("id"));
        assertEquals("test", entity.getString("CustomName"));
        var result = converted.getList("SpawnPotentials", 10).getCompound(0);
        assertEquals(7, result.getInt("weight"));
        assertEquals("minecraft:zombified_piglin", result.getCompound("data").getCompound("entity").getString("id"));
        assertEquals("Spider", source.getCompound("SpawnData").getString("id"));
        assertEquals("minecraft:zombie_pigman", source.getList("SpawnPotentials", 10).getCompound(0).getCompound("Entity").getString("id"));
    }

    @Test void leavesModernShapeAndExtraPropertiesIntact() {
        var source = new CompoundTag(); var data = new CompoundTag(); var entity = new CompoundTag();
        entity.putString("id", "custom:creature"); data.put("entity", entity); data.putString("extension", "value"); source.put("SpawnData", data);
        assertEquals(source, MobSpawnerBaseLogic.mcc$modernSpawnerData(source));
    }
}
