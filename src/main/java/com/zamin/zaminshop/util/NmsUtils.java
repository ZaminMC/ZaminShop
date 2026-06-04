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
   private static final Pattern MINECRAFT_FULL_VERSION_PATTERN = Pattern.compile("(\\d+)\\.(\\d+)(?:\\.(\\d+))?");
   private static final Pattern MINECRAFT_SHORT_VERSION_PATTERN = Pattern.compile("(v\\d_\\d+)");
   private static final Pattern NMS_RELEASE_NUMBER_PATTERN = Pattern.compile("R(\\d+)");
   private static final NmsVersion LATEST_SUPPORTED_VERSION = NmsVersion.v1_21;
   private static final int LATEST_SUPPORTED_RELEASE = 4;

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
      try {
         NmsVersion directVersion = mapMinecraftVersion(getPaperMinecraftVersion());
         if (directVersion != null) {
            return directVersion;
         }
      } catch (ReflectiveOperationException ignored) {
      }

      try {
         NmsVersion bukkitVersion = mapMinecraftVersion(Bukkit.getBukkitVersion());
         if (bukkitVersion != null) {
            return bukkitVersion;
         }
      } catch (RuntimeException ignored) {
      }

      try {
         return parseShortNmsVersion(extractNmsVersion(MINECRAFT_SHORT_VERSION_PATTERN));
      } catch (UnsupportedMinecraftVersionException ignored) {
         return latestSupportedVersion();
      }
   }

   private static int readNmsReleaseVersion() {
      try {
         Integer directRelease = mapMinecraftRelease(getPaperMinecraftVersion());
         if (directRelease != null) {
            return directRelease;
         }
      } catch (ReflectiveOperationException ignored) {
      }

      try {
         Integer bukkitRelease = mapMinecraftRelease(Bukkit.getBukkitVersion());
         if (bukkitRelease != null) {
            return bukkitRelease;
         }
      } catch (RuntimeException ignored) {
      }

      try {
         return parseLegacyReleaseNumber();
      } catch (UnsupportedMinecraftVersionException ignored) {
         return latestSupportedRelease();
      }
   }

   private static String getPaperMinecraftVersion() throws ReflectiveOperationException {
      Server server = Bukkit.getServer();
      if (server == null) {
         throw new ClassNotFoundException("Bukkit server is not initialized");
      }

      Method minecraftVersionMethod = server.getClass().getMethod("getMinecraftVersion");
      return (String)minecraftVersionMethod.invoke(server);
   }

   private static NmsVersion mapMinecraftVersion(String minecraftVersion) {
      int[] versionParts = parseMinecraftVersionParts(minecraftVersion);
      if (versionParts == null) {
         return null;
      }

      if (versionParts[0] != 1) {
         return latestSupportedVersion();
      }

      return mapMinorVersion(versionParts[1]);
   }

   private static Integer mapMinecraftRelease(String minecraftVersion) {
      int[] versionParts = parseMinecraftVersionParts(minecraftVersion);
      if (versionParts == null) {
         return null;
      }

      if (versionParts[0] != 1) {
         return latestSupportedRelease();
      }

      int minor = versionParts[1];
      int patch = versionParts[2];
      if (minor >= 21) {
         return Math.max(1, patch);
      }

      if (minor == 20 && patch >= 4) {
         return patch;
      }

      return null;
   }

   private static int[] parseMinecraftVersionParts(String minecraftVersion) {
      if (minecraftVersion == null || minecraftVersion.trim().isEmpty()) {
         return null;
      }

      Matcher matcher = MINECRAFT_FULL_VERSION_PATTERN.matcher(minecraftVersion);
      if (!matcher.find()) {
         return null;
      }

      return new int[]{
         Integer.parseInt(matcher.group(1)),
         Integer.parseInt(matcher.group(2)),
         matcher.group(3) == null ? 0 : Integer.parseInt(matcher.group(3))
      };
   }

   private static NmsVersion mapMinorVersion(int minorVersion) {
      int highestKnownMinor = NmsVersion.v1_21.extractVersionNumber();
      int boundedMinor = Math.max(NmsVersion.v1_7.extractVersionNumber(), Math.min(minorVersion, highestKnownMinor));
      return parseShortNmsVersion("v1_" + boundedMinor);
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
         return latestSupportedRelease();
      }
   }

   private static NmsVersion parseShortNmsVersion(String versionName) {
      try {
         return NmsVersion.valueOf(versionName);
      } catch (IllegalArgumentException exception) {
         return latestSupportedVersion();
      }
   }

   static NmsVersion mapMinecraftVersionForTest(String minecraftVersion) {
      return mapMinecraftVersion(minecraftVersion);
   }

   static Integer mapMinecraftReleaseForTest(String minecraftVersion) {
      return mapMinecraftRelease(minecraftVersion);
   }

   private static NmsVersion latestSupportedVersion() {
      return LATEST_SUPPORTED_VERSION;
   }

   private static int latestSupportedRelease() {
      return LATEST_SUPPORTED_RELEASE;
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


