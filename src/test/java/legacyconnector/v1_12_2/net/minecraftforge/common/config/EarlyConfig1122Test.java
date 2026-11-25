package legacyconnector.v1_12_2.net.minecraftforge.common.config;

import static org.junit.jupiter.api.Assertions.*;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class EarlyConfig1122Test {
    @Config(modid = "early_config_test", category = "", name = "early")
    static class Root {
        @Config.Name("Tuning")
        public static final Options TUNING = new Options();
    }

    static class Options {
        public boolean enabled = true;
        public int[] levels = {1};
    }

    @Test
    @SuppressWarnings("unchecked")
    void earlyRegistrationAndLifecycleShareClassesAndFile(@TempDir Path dir) throws Throwable {
        Path path = dir.resolve("early.cfg");
        Files.writeString(path, "tuning {\n B:enabled=false\n I:levels <\n 2\n 3\n >\n}\n");
        Configuration cfg = new Configuration(path.toFile());
        var lookup = MethodHandles.privateLookupIn(ConfigManager.class, MethodHandles.lookup());
        var sync = lookup.findStatic(ConfigManager.class, "sync", MethodType.methodType(void.class,
                Configuration.class, Class.class, String.class, String.class, boolean.class, Object.class));
        Map<String, Set<Class<?>>> classes = (Map) lookup.findStaticGetter(ConfigManager.class, "MOD_CONFIG_CLASSES", Map.class).invoke();
        Map<String, Configuration> files = (Map) lookup.findStaticGetter(ConfigManager.class, "CONFIGS", Map.class).invoke();
        Map<String, List<Class<?>>> oldClasses = (Map) lookup.findStaticGetter(ConfigManager.class, "CLASSES", Map.class).invoke();
        Map<String, Configuration> oldFiles = (Map) lookup.findStaticGetter(ConfigManager.class, "FILES", Map.class).invoke();
        var oldDir = (java.io.File) lookup.findStaticGetter(ConfigManager.class, "configDir", java.io.File.class).invoke();
        String modid = "early_config_test";
        try {
            ConfigManager.mcc$configDir(dir.toFile());
            classes.computeIfAbsent(modid, key -> new HashSet<>()).add(Root.class);
            files.put(path.toString(), cfg);
            sync.invokeExact(cfg, (Class<?>) Root.class, modid, "", true, (Object) null);
            assertEquals(List.of(Root.class), oldClasses.get(modid));
            assertSame(cfg, oldFiles.get(modid + "/early"));
            assertFalse(Root.TUNING.enabled);
            assertArrayEquals(new int[]{2, 3}, Root.TUNING.levels);

            ConfigManager.mcc$register(Root.class);
            assertArrayEquals(new Class<?>[]{Root.class}, ConfigManager.getModConfigClasses(modid));
            assertEquals(List.of(Root.class), oldClasses.get(modid));
            assertSame(cfg, ConfigManager.getConfiguration(modid, "early"));
            Configuration fallback = ConfigManager.getConfiguration(modid, null);
            assertSame(fallback, oldFiles.get(modid + "/" + modid));
            assertSame(fallback, files.get(dir.resolve(modid + ".cfg").toString()));

            cfg.save();
            Root.TUNING.enabled = true;
            cfg.getCategory("tuning").get("levels").set(new int[]{5});
            sync.invokeExact(cfg, (Class<?>) Options.class, modid, "tuning", false, (Object) Root.TUNING);
            assertTrue(cfg.getCategory("tuning").get("enabled").getBoolean());
            assertArrayEquals(new int[]{5}, Root.TUNING.levels);
        } finally {
            oldClasses.remove(modid);
            oldFiles.remove(modid + "/early");
            oldFiles.remove(modid + "/" + modid);
            files.remove(dir.resolve(modid + ".cfg").toString());
            classes.remove(modid);
            files.remove(path.toString());
            ConfigManager.mcc$configDir(oldDir);
        }
    }
}
