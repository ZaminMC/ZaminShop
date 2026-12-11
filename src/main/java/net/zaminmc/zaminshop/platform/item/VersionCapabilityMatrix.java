package net.zaminmc.zaminshop.platform.item;

import net.zaminmc.zaminshop.platform.capability.ServerCapabilities;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.PotionMeta;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class VersionCapabilityMatrix {
   private static final Pattern VERSION_PATTERN = Pattern.compile("(\\d+)\\.(\\d+)(?:\\.(\\d+))?");
   private final ServerCapabilities capabilities;

   public VersionCapabilityMatrix(ServerCapabilities capabilities) {
      this.capabilities = capabilities;
   }

   public boolean supportsFlattening() {
      return this.capabilities.supportsFlattening();
   }

   public boolean supportsPotionMeta() {
      // Older versions expose potion meta long before they expose an offhand slot,
      // so the check needs to follow the actual API surface instead of a version guess.
      return this.isVersionAtLeast(1, 9, 0) && hasClass("org.bukkit.inventory.meta.PotionMeta") && hasMethod(PotionMeta.class, "getCustomEffects");
   }

   public boolean supportsLegacySpawnEggEntityTag() {
      return this.supportsPotionMeta() && !this.supportsFlattening();
   }

   public boolean supportsModernPotionBaseType() {
      return this.isVersionAtLeast(1, 20, 2) && hasMethod(PotionMeta.class, "setBasePotionType", resolveClass("org.bukkit.potion.PotionType"));
   }

   public boolean supportsOminousBottleMeta() {
      return this.isVersionAtLeast(1, 21, 0) && hasClass("org.bukkit.inventory.meta.OminousBottleMeta") && hasMaterial("OMINOUS_BOTTLE");
   }

   public boolean supportsPlayerProfileHeads() {
      return this.isVersionAtLeast(1, 20, 0) && hasClass("org.bukkit.profile.PlayerProfile") && hasMethod(Bukkit.class, "createPlayerProfile", java.util.UUID.class, String.class);
   }

   public boolean supportsLegacyHeadProfile() {
      return true;
   }

   public boolean supportsBannerMeta() {
      return this.supportsLegacyHeadProfile();
   }

   public boolean requiresLegacyBannerBaseColor() {
      return !this.supportsFlattening();
   }

   public boolean supportsShieldMeta() {
      return this.isVersionAtLeast(1, 9, 0) && hasMaterial("SHIELD") && hasClass("org.bukkit.inventory.meta.BlockStateMeta");
   }

   public boolean supportsGoatHorns() {
      return this.isVersionAtLeast(1, 19, 0) && hasMaterial("GOAT_HORN") && hasClass("org.bukkit.MusicInstrument");
   }

   public boolean supportsArmorTrim() {
      return this.isVersionAtLeast(1, 20, 0) && hasClass("org.bukkit.inventory.meta.trim.ArmorTrim");
   }

   public boolean supportsItemComponents() {
      return this.isVersionAtLeast(1, 21, 0);
   }

   public boolean supportsAttributeModifierReset() {
      return this.isVersionAtLeast(1, 20, 4) && hasMethod(ItemMeta.class, "setAttributeModifiers", resolveClass("com.google.common.collect.Multimap"));
   }

   public boolean supportsCustomModelData() {
      return this.capabilities.supportsCustomModelData();
   }

   public boolean supportsUnbreakableApi() {
      return this.isVersionAtLeast(1, 11, 0) && hasMethod(ItemMeta.class, "setUnbreakable", Boolean.TYPE);
   }

   private boolean isVersionAtLeast(int major, int minor, int patch) {
      int[] runningVersion = this.readServerVersion();
      if (runningVersion[0] != major) {
         return runningVersion[0] > major;
      }

      if (runningVersion[1] != minor) {
         return runningVersion[1] > minor;
      }

      return runningVersion[2] >= patch;
   }

   private int[] readServerVersion() {
      String version = this.capabilities.getServerVersion();
      if (version == null) {
         return new int[]{0, 0, 0};
      }

      Matcher matcher = VERSION_PATTERN.matcher(version);
      if (!matcher.find()) {
         return new int[]{0, 0, 0};
      }

      return new int[]{
         Integer.parseInt(matcher.group(1)),
         Integer.parseInt(matcher.group(2)),
         matcher.group(3) == null ? 0 : Integer.parseInt(matcher.group(3))
      };
   }

   private static boolean hasMaterial(String materialName) {
      return materialName != null && Material.getMaterial(materialName) != null;
   }

   private static boolean hasClass(String className) {
      return resolveClass(className) != null;
   }

   private static Class<?> resolveClass(String className) {
      if (className == null || className.trim().isEmpty()) {
         return null;
      }

      try {
         ClassLoader classLoader = Thread.currentThread().getContextClassLoader();
         if (classLoader == null) {
            classLoader = VersionCapabilityMatrix.class.getClassLoader();
         }
         return Class.forName(className, false, classLoader);
      } catch (ClassNotFoundException | LinkageError ignored) {
         return null;
      }
   }

   private static boolean hasMethod(Class<?> type, String methodName, Class<?>... parameterTypes) {
      if (type == null || methodName == null || methodName.trim().isEmpty()) {
         return false;
      }

      try {
         type.getMethod(methodName, parameterTypes);
         return true;
      } catch (NoSuchMethodException ignored) {
         return false;
      }
   }
}
