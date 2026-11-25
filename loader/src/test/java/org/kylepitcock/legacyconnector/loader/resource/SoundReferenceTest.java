package org.kylepitcock.legacyconnector.loader.resource;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.kylepitcock.legacyconnector.loader.LegacyVersion;

class SoundReferenceTest {
    @Test
    void soundFilesAndNestedEventsUseTheirSourceVersionsDefaultNamespace() {
        check(LegacyVersion.V1_7_10, "example");
        check(LegacyVersion.V1_12_2, "minecraft");
    }

    private static void check(LegacyVersion source, String domain) {
        var converter = new LegacyResourceConverter(source);
        String path = "assets/example/sounds.json";
        String definition = """
                {"ambient":{"sounds":["mob/cat/hitt1","example:custom",
                                  {"name":"entity.cat.ambient","type":"event","volume":0.75}]}}
                """;
        converter.accept(path, definition.getBytes(StandardCharsets.UTF_8));
        var event = JsonParser.parseString(new String(converter.finish().get(path), StandardCharsets.UTF_8))
                .getAsJsonObject().getAsJsonObject("ambient").getAsJsonArray("sounds");
        assertEquals(domain + ":mob/cat/hitt1", event.get(0).getAsString());
        assertEquals("example:custom", event.get(1).getAsString());
        var nested = event.get(2).getAsJsonObject();
        assertEquals(domain + ":entity.cat.ambient", nested.get("name").getAsString());
        assertEquals("event", nested.get("type").getAsString());
        assertEquals(0.75, nested.get("volume").getAsDouble());
    }
}
