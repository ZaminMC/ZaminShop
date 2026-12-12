package net.zaminmc.zaminshop.hookfixture;

import java.io.File;
import java.io.InputStream;
import java.util.logging.Logger;
import org.bukkit.Server;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.generator.BiomeProvider;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginDescriptionFile;
import org.bukkit.plugin.PluginLoader;

/**
 * Test fixture: a minimal {@link Plugin} that is loaded by the child-first test class
 * loader, so {@code getClass().getClassLoader()} really points at the fake provider loader.
 * All Bukkit callbacks are inert.
 */
public class FakeProviderPlugin implements Plugin {
   private final String name;
   private boolean enabled;

   public FakeProviderPlugin() {
      this("FakeProvider");
   }

   public FakeProviderPlugin(String name) {
      this.name = name;
   }

   public void setEnabled(boolean enabled) {
      this.enabled = enabled;
   }

   @Override
   public boolean isEnabled() {
      return this.enabled;
   }

   @Override
   public String getName() {
      return this.name;
   }

   @Override
   public File getDataFolder() {
      return new File("fake-provider");
   }

   @Override
   public PluginDescriptionFile getDescription() {
      return null;
   }

   @Override
   public FileConfiguration getConfig() {
      return null;
   }

   @Override
   public InputStream getResource(String filename) {
      return null;
   }

   @Override
   public void saveConfig() {
   }

   @Override
   public void saveDefaultConfig() {
   }

   @Override
   public void saveResource(String resourcePath, boolean replace) {
   }

   @Override
   public void reloadConfig() {
   }

   @Override
   public PluginLoader getPluginLoader() {
      return null;
   }

   @Override
   public Server getServer() {
      return null;
   }

   @Override
   public void onDisable() {
   }

   @Override
   public void onLoad() {
   }

   @Override
   public void onEnable() {
   }

   @Override
   public boolean isNaggable() {
      return false;
   }

   @Override
   public void setNaggable(boolean canNag) {
   }

   @Override
   public ChunkGenerator getDefaultWorldGenerator(String worldName, String id) {
      return null;
   }

   @Override
   public BiomeProvider getDefaultBiomeProvider(String worldName, String id) {
      return null;
   }

   @Override
   public Logger getLogger() {
      return Logger.getLogger("fake-provider");
   }

   @Override
   public boolean onCommand(org.bukkit.command.CommandSender sender, org.bukkit.command.Command command, String label, String[] args) {
      return false;
   }

   @Override
   public java.util.List<String> onTabComplete(org.bukkit.command.CommandSender sender, org.bukkit.command.Command command, String alias, String[] args) {
      return null;
   }
}
