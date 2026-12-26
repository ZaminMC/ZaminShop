package net.zaminmc.zaminshop.libs.deluxemenus.config;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.libs.deluxemenus.DeluxeMenusEngine;
import net.zaminmc.zaminshop.libs.deluxemenus.utils.DebugLevel;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Checks the engine-owned configuration loader: the embedded engine keeps its
 * own config file at {@code gui/deluxemenus/config.yml} inside the host data
 * folder (never ZaminShop's config.yml) with the minimal option set, and the
 * legacy boolean {@code debug: true/false} forms are still normalized.
 */
class EngineConfigTest {

    @TempDir
    File dataFolder;

    private DeluxeMenusEngine engine;

    @BeforeEach
    void setUp() {
        ZaminShopPlugin host = mock(ZaminShopPlugin.class);
        when(host.getDataFolder()).thenReturn(dataFolder);
        when(host.getLogger()).thenReturn(Logger.getLogger("EngineConfigTest"));
        engine = new DeluxeMenusEngine(host, new File(dataFolder, "shops/menus"));
    }

    private File engineConfigFile() {
        return new File(dataFolder, "gui" + File.separator + "deluxemenus" + File.separator + "config.yml");
    }

    @Test
    void engineConfigIsCreatedWithDefaultsInItsOwnFile() throws IOException, org.bukkit.configuration.InvalidConfigurationException {
        engine.loadConfiguration();

        assertTrue(engineConfigFile().isFile(), "gui/deluxemenus/config.yml should exist after load");

        YamlConfiguration saved = new YamlConfiguration();
        saved.load(engineConfigFile());
        assertEquals("LOW", saved.getString("debug"));
        assertEquals(-1, saved.getInt("max_ephemeral_cooldown_seconds"));
        assertTrue(saved.getBoolean("suppress_default_italics"));
    }

    @Test
    void generalConfigReadsTheEngineOwnedValues() {
        engine.loadConfiguration();

        FileConfiguration config = engine.getConfig();
        config.set("max_ephemeral_cooldown_seconds", 300);
        config.set("suppress_default_italics", false);

        engine.getGeneralConfig().load();

        assertEquals(300, engine.getGeneralConfig().maxEphemeralCooldownSeconds());
        assertFalse(engine.getGeneralConfig().suppressDefaultItalics());
        assertEquals(DebugLevel.LOW, engine.getGeneralConfig().debugLevel());
    }

    @Test
    void legacyBooleanDebugTrueIsNormalizedToLowest() throws IOException {
        writeEngineConfig("debug: true\n");
        engine.loadConfiguration();
        engine.getGeneralConfig().load();

        assertEquals(DebugLevel.LOWEST, engine.getGeneralConfig().debugLevel());
        assertEquals("LOWEST", engine.getConfig().getString("debug"));
    }

    @Test
    void legacyBooleanDebugFalseIsNormalizedToHighest() throws IOException {
        writeEngineConfig("debug: false\n");
        engine.loadConfiguration();
        engine.getGeneralConfig().load();

        assertEquals(DebugLevel.HIGHEST, engine.getGeneralConfig().debugLevel());
        assertEquals("HIGHEST", engine.getConfig().getString("debug"));
    }

    @Test
    void namedDebugLevelsAreKept() throws IOException {
        writeEngineConfig("debug: MEDIUM\n");
        engine.loadConfiguration();
        engine.getGeneralConfig().load();

        assertEquals(DebugLevel.MEDIUM, engine.getGeneralConfig().debugLevel());
    }

    @Test
    void invalidDebugValuesFallBackToTheDefault() throws IOException {
        writeEngineConfig("debug: COMPLETELY_INVALID\n");
        engine.loadConfiguration();
        engine.getGeneralConfig().load();

        assertEquals(DebugLevel.LOW, engine.getGeneralConfig().debugLevel());
    }

    private void writeEngineConfig(String content) throws IOException {
        File file = engineConfigFile();
        Files.createDirectories(file.getParentFile().toPath());
        Files.write(file.toPath(), content.getBytes("UTF-8"));
    }
}
