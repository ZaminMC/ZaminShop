package net.zaminmc.zaminshop.platform.item;

import net.zaminmc.zaminshop.platform.capability.ServerCapabilities;
import net.zaminmc.zaminshop.platform.capability.ServerCapabilityDetector;
import org.bukkit.Bukkit;

public final class ItemRuntimeSupport {
   private static volatile ItemRuntimeSupport current;
   private final ServerCapabilities capabilities;
   private final VersionCapabilityMatrix capabilityMatrix;

   public ItemRuntimeSupport(ServerCapabilities capabilities) {
      this.capabilities = capabilities;
      this.capabilityMatrix = new VersionCapabilityMatrix(capabilities);
   }

   public static ItemRuntimeSupport current() {
      ItemRuntimeSupport cached = current;
      boolean liveServerAvailable = false;
      try {
         liveServerAvailable = Bukkit.getServer() != null;
      } catch (RuntimeException ignored) {
      }

      // The first caller can arrive before the server finishes booting. If we kept
      // that API-only snapshot forever, older runtimes would be treated like modern
      // ones until the next full reload.
      if (cached == null || liveServerAvailable && !cached.getCapabilities().hasLiveServer()) {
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
      return this.capabilityMatrix.supportsFlattening();
   }

   public boolean supportsPotionMeta() {
      return this.capabilityMatrix.supportsPotionMeta();
   }

   public boolean supportsLegacySpawnEggEntityTag() {
      return this.capabilityMatrix.supportsLegacySpawnEggEntityTag();
   }

   public boolean supportsModernPotionBaseType() {
      return this.capabilityMatrix.supportsModernPotionBaseType();
   }

   public boolean supportsOminousBottleMeta() {
      return this.capabilityMatrix.supportsOminousBottleMeta();
   }

   public boolean supportsPlayerProfileHeads() {
      return this.capabilityMatrix.supportsPlayerProfileHeads();
   }

   public boolean supportsLegacyHeadProfile() {
      return this.capabilityMatrix.supportsLegacyHeadProfile();
   }

   public boolean supportsBannerMeta() {
      return this.capabilityMatrix.supportsBannerMeta();
   }

   public boolean requiresLegacyBannerBaseColor() {
      return this.capabilityMatrix.requiresLegacyBannerBaseColor();
   }

   public boolean supportsShieldMeta() {
      return this.capabilityMatrix.supportsShieldMeta();
   }

   public boolean supportsGoatHorns() {
      return this.capabilityMatrix.supportsGoatHorns();
   }

   public boolean supportsArmorTrim() {
      return this.capabilityMatrix.supportsArmorTrim();
   }

   public boolean supportsItemComponents() {
      return this.capabilityMatrix.supportsItemComponents();
   }

   public boolean supportsAttributeModifierReset() {
      return this.capabilityMatrix.supportsAttributeModifierReset();
   }

   public boolean supportsCustomModelData() {
      return this.capabilityMatrix.supportsCustomModelData();
   }

   public boolean supportsUnbreakableApi() {
      return this.capabilityMatrix.supportsUnbreakableApi();
   }
}
