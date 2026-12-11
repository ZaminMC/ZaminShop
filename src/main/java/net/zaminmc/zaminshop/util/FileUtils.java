package net.zaminmc.zaminshop.util;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;

public final class FileUtils {
   private static final int COPY_BUFFER_SIZE = 8192;

   private FileUtils() {
   }

   public static void copy(InputStream inputStream, File destination) {
      if (inputStream == null || destination == null) {
         return;
      }

      File parentDirectory = destination.getParentFile();
      if (parentDirectory != null && !parentDirectory.exists() && !parentDirectory.mkdirs()) {
         ZaminShopPlugin.getInstance().warning("Could not create directory: " + parentDirectory.getAbsolutePath());
         return;
      }

      try (InputStream source = inputStream; FileOutputStream output = new FileOutputStream(destination)) {
         byte[] buffer = new byte[COPY_BUFFER_SIZE];
         int bytesRead;
         while ((bytesRead = source.read(buffer)) != -1) {
            output.write(buffer, 0, bytesRead);
         }
      } catch (IOException exception) {
         ZaminShopPlugin.getInstance().getLogger().warning("Could not copy file to " + destination.getAbsolutePath() + ": " + exception.getMessage());
      }
   }

   public static void mkdir(File directory) {
      if (directory == null || directory.exists()) {
         return;
      }

      if (!directory.mkdirs()) {
         ZaminShopPlugin.getInstance().warning("Could not create directory: " + directory.getAbsolutePath());
      }
   }

   public static File loadFile(String resourcePath) {
      ZaminShopPlugin plugin = ZaminShopPlugin.getInstance();
      if (!plugin.getDataFolder().exists()) {
         mkdir(plugin.getDataFolder());
      }

      File file = new File(plugin.getDataFolder(), resourcePath);
      if (!file.exists()) {
         copy(plugin.getResource(resourcePath), file);
      }

      return file;
   }
}


