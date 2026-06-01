package com.zamin.zaminshop.platform.item;

import com.zamin.zaminshop.platform.capability.ServerCapabilities;
import com.zamin.zaminshop.platform.capability.ServerCapabilityDetector;
import com.zamin.zaminshop.util.NmsUtils;
import com.zamin.zaminshop.util.NmsVersion;

public final class ItemRuntimeSupport {
   private static volatile ItemRuntimeSupport current;
   private final ServerCapabilities capabilities;

   public ItemRuntimeSupport(ServerCapabilities capabilities) {
      this.capabilities = capabilities;
   }

   public static ItemRuntimeSupport current() {
      ItemRuntimeSupport cached = current;
      if (cached == null) {
         cached = new ItemRuntimeSupport((new ServerCapabilityDetector()).detect());
         current = cached;
      }

      return cached;
   }

   public static void refresh() {
      current = new ItemRuntimeSupport((new ServerCapabilityDetector()).detect());
   }

   public ServerCapabilities getCapabilities() {
      return this.capabilities;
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
      return NmsUtils.isNmsVersionAtLeast(NmsVersion.v1_21) || NmsUtils.isNmsVersionAtLeast(NmsVersion.v1_20) && NmsUtils.isNmsReleaseVersionAtLeast(2);
   }

   public boolean supportsOminousBottleMeta() {
      return NmsUtils.isNmsVersionAtLeast(NmsVersion.v1_21);
   }

   public boolean supportsPlayerProfileHeads() {
      return NmsUtils.isNmsVersionAtLeast(NmsVersion.v1_20);
   }

   public boolean supportsLegacyHeadProfile() {
      return NmsUtils.isNmsVersionAtLeast(NmsVersion.v1_8);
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
      return NmsUtils.isNmsVersionAtLeast(NmsVersion.v1_19);
   }

   public boolean supportsArmorTrim() {
      return NmsUtils.isNmsVersionAtLeast(NmsVersion.v1_20);
   }

   public boolean supportsItemComponents() {
      return NmsUtils.isNmsVersionAtLeast(NmsVersion.v1_21);
   }

   public boolean supportsAttributeModifierReset() {
      return NmsUtils.isNmsVersionAtLeast(NmsVersion.v1_21) || NmsUtils.isNmsVersionAtLeast(NmsVersion.v1_20) && NmsUtils.isNmsReleaseVersionAtLeast(4);
   }

   public boolean supportsCustomModelData() {
      return this.capabilities.supportsCustomModelData();
   }

   public boolean supportsUnbreakableApi() {
      return this.capabilities.supportsOffhand();
   }
}
