package org.kylepitcock.legacyconnector.v1_12_2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Modifier;
import java.nio.file.Path;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.Loader;
import net.neoforged.fml.loading.FMLPaths;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LoaderMinecraftDirTest {
    @TempDir Path gameDir;

    @Test
    void fallsBackToWorkingDirectoryBeforeFmlConfiguresGamePath() {
        assertEquals(Path.of(System.getProperty("user.dir", ".")).toFile(), Loader.mcc$resolveMinecraftDir(null));
    }

    @Test
    void exposesConfiguredGameRootThroughForgeStaticFieldForReflectiveLibraries() throws Exception {
        FMLPaths.loadAbsolutePaths(gameDir);
        Loader.mcc$refreshMinecraftDir();

        var field = Loader.class.getDeclaredField("minecraftDir");
        assertTrue(Modifier.isStatic(field.getModifiers()));
        assertEquals(gameDir.toFile(), field.get(null));
    }
}
