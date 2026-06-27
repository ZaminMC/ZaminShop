package com.zamin.zaminshop.common.support;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import com.zamin.zaminshop.config.yaml.YamlLoadAssistant;
import com.zamin.zaminshop.util.FileUtils;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

public class BConfig {
   private final JavaPlugin main;
   private final String name;
   private final String inJarPath;
   private FileConfiguration fileConfiguration;
   private File file;

   public BConfig(JavaPlugin plugin, String name) {
      this(plugin, name, name);
   }

   public BConfig(JavaPlugin plugin, String name, String inJarPath) {
      this.main = plugin;
      this.name = name;
      this.inJarPath = inJarPath;
      this.load();
   }

   private void load() {
      if (!this.main.getDataFolder().exists()) {
         FileUtils.mkdir(this.main.getDataFolder());
      }

      File targetFile = new File(this.main.getDataFolder(), this.name);
      File parentDirectory = targetFile.getParentFile();
      if (parentDirectory != null && !parentDirectory.exists()) {
         FileUtils.mkdir(parentDirectory);
      }

      if (!targetFile.exists()) {
         if (this.main.getResource(this.inJarPath) == null) {
            throw new IllegalStateException("Missing bundled resource: " + this.inJarPath);
         }

         FileUtils.copy(this.main.getResource(this.inJarPath), targetFile);
      }

      this.file = targetFile;
      YamlLoadAssistant.Result result = YamlLoadAssistant.load(targetFile);
      if (!result.hasConfiguration()) {
         throw new IllegalStateException("Failed to load configuration file '" + this.name + "'. " + result.getError());
      }

      for (String warning : result.getWarnings()) {
         this.main.getLogger().warning("Configuration notice for '" + this.name + "': " + warning);
      }

      this.fileConfiguration = result.getConfiguration();
      this.applyBundledDefaults();
      this.fileConfiguration.options().copyDefaults(true);
   }

   private void applyBundledDefaults() {
      InputStream resource = this.main.getResource(this.inJarPath);
      if (resource == null) {
         return;
      }

      try (InputStream stream = resource; ByteArrayOutputStream output = new ByteArrayOutputStream()) {
         byte[] buffer = new byte[4096];
         int read;
         while ((read = stream.read(buffer)) != -1) {
            output.write(buffer, 0, read);
         }

         YamlLoadAssistant.Result defaultsResult = YamlLoadAssistant.loadFromString(
            new String(output.toByteArray(), StandardCharsets.UTF_8)
         );
         if (defaultsResult.hasConfiguration()) {
            this.fileConfiguration.setDefaults(defaultsResult.getConfiguration());
         }
      } catch (IOException exception) {
         this.main.getLogger().warning("Could not load bundled defaults for '" + this.name + "': " + exception.getMessage());
      }
   }

   public void save() {
      try {
         this.fileConfiguration.options().copyDefaults(true);
         this.fileConfiguration.save(this.file);
      } catch (IOException exception) {
         this.main.getLogger().severe("Failed to save configuration file '" + this.name + "': " + exception.getMessage());
      }
   }

   public FileConfiguration getConfig() {
      return this.fileConfiguration;
   }

   public String getName() {
      return this.name;
   }
}
