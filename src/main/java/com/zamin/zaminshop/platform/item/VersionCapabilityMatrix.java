package com.zamin.zaminshop.platform.item;

import com.zamin.zaminshop.platform.capability.ServerCapabilities;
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
      return this.capabilities.supportsOffhand();
   }

   public boolean supportsLegacySpawnEggEntityTag() {
      return this.supportsPotionMeta() && !this.supportsFlattening();
   }

   public boolean supportsModernPotionBaseType() {
      return this.isVersionAtLeast(1, 21, 0) || this.isVersionAtLeast(1, 20, 2);
   }

   public boolean supportsOminousBottleMeta() {
      return this.isVersionAtLeast(1, 21, 0);
   }

   public boolean supportsPlayerProfileHeads() {
      return this.isVersionAtLeast(1, 20, 0);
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
      return this.capabilities.supportsOffhand();
   }

   public boolean supportsGoatHorns() {
      return this.isVersionAtLeast(1, 19, 0);
   }

   public boolean supportsArmorTrim() {
      return this.isVersionAtLeast(1, 20, 0);
   }

   public boolean supportsItemComponents() {
      return this.isVersionAtLeast(1, 21, 0);
   }

   public boolean supportsAttributeModifierReset() {
      return this.isVersionAtLeast(1, 21, 0) || this.isVersionAtLeast(1, 20, 4);
   }

   public boolean supportsCustomModelData() {
      return this.capabilities.supportsCustomModelData();
   }

   public boolean supportsUnbreakableApi() {
      return this.capabilities.supportsOffhand();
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
}
