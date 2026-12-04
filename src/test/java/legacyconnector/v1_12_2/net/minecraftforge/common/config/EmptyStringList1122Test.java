package legacyconnector.v1_12_2.net.minecraftforge.common.config;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class EmptyStringList1122Test {
    @Test void forgeListsPreserveBlankElementsAndRoundTrip(@TempDir Path temp) throws Exception {
        Path path=temp.resolve("sample.cfg");
        Files.writeString(path, "mobspawnamounts {\n S:\"minecraft:bat.spawnamount.2\" <\n L\n   \n 0\n 10.0\n >\n S:empty <\n >\n S:multiple <\n\n value\n\t\n #literal\n\n >\n}\n");
        var config=new Configuration(path.toFile());
        assertArrayEquals(new String[]{"L","","0","10.0"},config.get("mobspawnamounts","minecraft:bat.spawnamount.2",new String[0]).getStringList());
        assertArrayEquals(new String[0],config.get("mobspawnamounts","empty",new String[0]).getStringList());
        assertArrayEquals(new String[]{"","value","","#literal",""},config.get("mobspawnamounts","multiple",new String[0]).getStringList());
        config.save();
        var reread=new Configuration(path.toFile());
        assertArrayEquals(new String[]{"L","","0","10.0"},reread.get("mobspawnamounts","minecraft:bat.spawnamount.2",new String[0]).getStringList());
        assertArrayEquals(new String[0],reread.get("mobspawnamounts","empty",new String[0]).getStringList());
        assertArrayEquals(new String[]{"","value","","#literal",""},reread.get("mobspawnamounts","multiple",new String[0]).getStringList());
    }
}
