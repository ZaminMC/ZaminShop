package com.zamin.zaminshop.util;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import com.zamin.zaminshop.exception.UnsupportedMinecraftVersionException;
import com.zamin.zaminshop.platform.legacy.LegacyItemStackHandler;
import org.bukkit.Bukkit;
import org.bukkit.Server;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

public final class NmsUtils {
   private static final Pattern MINECRAFT_SHORT_VERSION_PATTERN = Pattern.compile("(v\\d_\\d+)");
   private static final Pattern NMS_RELEASE_NUMBER_PATTERN = Pattern.compile("R(\\d+)");

   private NmsUtils() {
   }

   public static boolean isNmsVersionAtLeast(NmsVersion targetVersion) {
      NmsVersion runningVersion = readNmsVersion();
      return runningVersion.extractVersionNumber() >= targetVersion.extractVersionNumber();
   }

   public static boolean isNmsVersionLowerThan(NmsVersion targetVersion) {
      return !isNmsVersionAtLeast(targetVersion);
   }

   public static boolean isNmsReleaseVersionAtLeast(int targetRelease) {
      return readNmsReleaseVersion() >= targetRelease;
   }

   private static NmsVersion readNmsVersion() {
      NmsVersion paperVersion = null;

      try {
         paperVersion = mapPaperMinecraftVersion(getPaperMinecraftVersion());
      } catch (ReflectiveOperationException exception) {
         paperVersion = parseShortNmsVersion(extractNmsVersion(MINECRAFT_SHORT_VERSION_PATTERN));
      }

      if (paperVersion == null) {
         paperVersion = parseShortNmsVersion(extractNmsVersion(MINECRAFT_SHORT_VERSION_PATTERN));
      }

      return paperVersion;
   }

   private static int readNmsReleaseVersion() {
      int paperRelease = 0;

      try {
         paperRelease = mapPaperNmsRelease(getPaperMinecraftVersion());
      } catch (ReflectiveOperationException exception) {
         paperRelease = parseLegacyReleaseNumber();
      }

      if (paperRelease < 1) {
         paperRelease = parseLegacyReleaseNumber();
      }

      return paperRelease;
   }

   private static String getPaperMinecraftVersion() throws ReflectiveOperationException {
      Server server = Bukkit.getServer();
      if (server == null) {
         throw new ClassNotFoundException("Bukkit server is not initialized");
      }

      Method minecraftVersionMethod = server.getClass().getMethod("getMinecraftVersion");
      return (String)minecraftVersionMethod.invoke(server);
   }

   private static NmsVersion mapPaperMinecraftVersion(String minecraftVersion) {
      if ("1.20.6".equals(minecraftVersion)) {
         return parseShortNmsVersion("v1_20");
      }

      if (minecraftVersion.startsWith("1.21")) {
         return parseShortNmsVersion("v1_21");
      }

      return null;
   }

   private static int mapPaperNmsRelease(String minecraftVersion) {
      switch (minecraftVersion) {
         case "1.20.6":
            return 4;
         case "1.21":
         case "1.21.1":
            return 1;
         case "1.21.2":
         case "1.21.3":
            return 2;
         case "1.21.4":
            return 3;
         case "1.21.5":
            return 4;
         case "1.21.6":
         case "1.21.7":
         case "1.21.8":
            return 5;
         case "1.21.9":
         case "1.21.10":
            return 6;
         case "1.21.11":
            return 7;
         default:
            return 0;
      }
   }

   private static String extractNmsVersion(Pattern versionPattern) {
      String serverPackageName = Bukkit.getServer().getClass().getPackage().getName();
      Matcher versionMatcher = versionPattern.matcher(serverPackageName);
      if (versionMatcher.find()) {
         return versionMatcher.group();
      }

      throw new UnsupportedMinecraftVersionException();
   }

   private static String extractNmsReleaseVersion() {
      String serverPackageName = Bukkit.getServer().getClass().getPackage().getName();
      Matcher releaseMatcher = NMS_RELEASE_NUMBER_PATTERN.matcher(serverPackageName);
      if (releaseMatcher.find()) {
         return releaseMatcher.group(1);
      }

      throw new UnsupportedMinecraftVersionException();
   }

   private static int parseLegacyReleaseNumber() {
      try {
         return Integer.parseInt(extractNmsReleaseVersion());
      } catch (NumberFormatException exception) {
         throw new UnsupportedMinecraftVersionException();
      }
   }

   private static NmsVersion parseShortNmsVersion(String versionName) {
      try {
         return NmsVersion.valueOf(versionName);
      } catch (IllegalArgumentException exception) {
         throw new UnsupportedMinecraftVersionException();
      }
   }

   private static String getGameProfileClassPath() {
      return authLibClass("GameProfile");
   }

   private static String getPropertyClassPath() {
      return authLibClass("properties.Property");
   }

   private static String authLibClass(String simpleName) {
      if (!isNmsVersionAtLeast(NmsVersion.v1_8)) {
         throw new UnsupportedMinecraftVersionException();
      }

      return "com.mojang.authlib." + simpleName;
   }

   static ItemStack setHeadSkin(ItemStack itemStack, String encodedSkin) {
      if (LegacyItemStackHandler.isPlayerHead(itemStack) && encodedSkin != null && !encodedSkin.isEmpty()) {
         ItemMeta itemMeta = itemStack.getItemMeta();

         try {
            Object profile = createGameProfile(encodedSkin);
            Field profileField = itemMeta.getClass().getDeclaredField("profile");
            profileField.setAccessible(true);
            profileField.set(itemMeta, profile);
         } catch (ReflectiveOperationException exception) {
            return itemStack;
         }

         itemStack.setItemMeta(itemMeta);
      }

      return itemStack;
   }

   private static Object createGameProfile(String encodedSkin) throws ReflectiveOperationException {
      Class<?> gameProfileClass = Class.forName(getGameProfileClassPath());
      Object profile = gameProfileClass.getConstructor(UUID.class, String.class).newInstance(UUID.randomUUID(), "base64");
      Object properties = profile.getClass().getMethod("getProperties").invoke(profile);
      Class<?> propertyClass = Class.forName(getPropertyClassPath());
      Object textureProperty = propertyClass.getConstructor(String.class, String.class).newInstance("textures", encodedSkin);
      properties.getClass().getMethod("put", Object.class, Object.class).invoke(properties, "textures", textureProperty);
      return profile;
   }

   static String getHeadSkin(ItemStack itemStack) {
      if (!LegacyItemStackHandler.isPlayerHead(itemStack)) {
         return "";
      }

      ItemMeta itemMeta = itemStack.getItemMeta();
      try {
         Field profileField = itemMeta.getClass().getDeclaredField("profile");
         profileField.setAccessible(true);
         Object profile = profileField.get(itemMeta);
         if (profile == null) {
            return "";
         }

         Object properties = profile.getClass().getMethod("getProperties").invoke(profile);
         Field backingPropertiesField = properties.getClass().getDeclaredField("properties");
         backingPropertiesField.setAccessible(true);
         Object backingProperties = backingPropertiesField.get(properties);
         Method getMethod = Arrays.stream(backingProperties.getClass().getDeclaredMethods()).filter(method -> method.getName().equals("get")).findFirst().orElse(null);
         if (getMethod == null) {
            return "";
         }

         Object textureCollection = getMethod.invoke(backingProperties, "textures");
         Method iteratorMethod = textureCollection.getClass().getMethod("iterator");
         iteratorMethod.setAccessible(true);
         Object iterator = iteratorMethod.invoke(textureCollection);
         Method nextMethod = iterator.getClass().getMethod("next");
         nextMethod.setAccessible(true);
         Object textureProperty = nextMethod.invoke(iterator);
         String skinValue = (String)textureProperty.getClass().getMethod("getValue").invoke(textureProperty);
         return skinValue == null ? "" : skinValue;
      } catch (IllegalAccessException | InvocationTargetException | NoSuchFieldException | NoSuchMethodException exception) {
         return "";
      }
   }
}


