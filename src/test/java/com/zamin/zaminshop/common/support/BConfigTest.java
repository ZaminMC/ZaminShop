package com.zamin.zaminshop.common.support;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.Logger;
import org.bukkit.plugin.java.JavaPlugin;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class BConfigTest {
   @TempDir
   Path dataFolder;

   @Test
   void keepsExistingOwnerConfigCleanWhileUsingBundledDefaultsInMemory() throws Exception {
      Path configFile = this.dataFolder.resolve("config.yml");
      String ownerConfig = "root:\n  present: owner\n";
      Files.write(configFile, ownerConfig.getBytes(StandardCharsets.UTF_8));

      JavaPlugin plugin = mock(JavaPlugin.class);
      when(plugin.getDataFolder()).thenReturn(this.dataFolder.toFile());
      when(plugin.getLogger()).thenReturn(Logger.getLogger("BConfigTest"));
      when(plugin.getResource("config.yml")).thenReturn(new ByteArrayInputStream(
         ("root:\n" +
            "  present: bundled\n" +
            "  missing: default\n").getBytes(StandardCharsets.UTF_8)
      ));

      BConfig config = new BConfig(plugin, "config.yml");

      assertEquals("owner", config.getConfig().getString("root.present"));
      assertEquals("default", config.getConfig().getString("root.missing"));
      assertEquals(ownerConfig, new String(Files.readAllBytes(configFile), StandardCharsets.UTF_8));
   }
}
