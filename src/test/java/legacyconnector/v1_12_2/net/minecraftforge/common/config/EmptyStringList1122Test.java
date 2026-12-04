package legacyconnector.v1_12_2.net.minecraftforge.common.config;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class EmptyStringList1122Test {
    @Test void closingDelimiterCanHaveTrailingText(@TempDir Path temp) throws Exception {
        Path path = temp.resolve("closing.cfg");
        Files.writeString(path, "sample {\n S:list <\n value > suffix\n > S:extra=hello\n S:after=ok\n S:commented <\n item\n > # comment\n S:suffixed <\n item\n >suffix\n}\n");
        var config = new Configuration(path.toFile());
        assertArrayEquals(new String[]{"value > suffix"}, config.get("sample", "list", new String[0]).getStringList());
        assertEquals("hello", config.get("sample", "extra", "missing").getString());
        assertEquals("ok", config.get("sample", "after", "missing").getString());
        assertArrayEquals(new String[]{"item"}, config.get("sample", "commented", new String[0]).getStringList());
        assertArrayEquals(new String[]{"item"}, config.get("sample", "suffixed", new String[0]).getStringList());
    }

    @Test void closingDelimiterCanCloseNestedCategory(@TempDir Path temp) throws Exception {
        Path path = temp.resolve("nested.cfg");
        Files.writeString(path, "outer {\n inner {\n S:list <\n item\n > } S:outerValue=ok\n}\n");
        var config = new Configuration(path.toFile());
        assertArrayEquals(new String[]{"item"}, config.get("outer.inner", "list", new String[0]).getStringList());
        assertEquals("ok", config.get("outer", "outerValue", "missing").getString());
    }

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
