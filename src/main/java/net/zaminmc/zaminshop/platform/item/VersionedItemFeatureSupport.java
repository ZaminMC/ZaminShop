package net.zaminmc.zaminshop.platform.item;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.config.ConfigurationKeys;
import net.zaminmc.zaminshop.config.canonical.CompatibilityWarning;
import net.zaminmc.zaminshop.platform.capability.ServerCapabilities;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;

public final class VersionedItemFeatureSupport {
   private static final Set<String> WARNED_FEATURES = ConcurrentHashMap.newKeySet();
   private final ServerCapabilities capabilities;
   private final ItemRuntimeSupport runtimeSupport;
   private final VersionCapabilityMatrix capabilityMatrix;

   public VersionedItemFeatureSupport(ServerCapabilities capabilities) {
      this.capabilities = capabilities;
      this.runtimeSupport = new ItemRuntimeSupport(capabilities);
      this.capabilityMatrix = new VersionCapabilityMatrix(capabilities);
   }

   public List<CompatibilityWarning> inspect(ConfigurationSection section, String path) {
      if (section == null) {
         return Collections.emptyList();
      }

      String safePath = path == null || path.trim().isEmpty() ? section.getCurrentPath() : path;
      if (safePath == null || safePath.trim().isEmpty()) {
         safePath = "item";
      }

      List<CompatibilityWarning> warnings = new ArrayList<>();
      this.warnIfSet(warnings, safePath, section, "custom-model-data", !this.capabilities.supportsCustomModelData(), "custom model data will be ignored on this server version");
      this.warnIfSet(warnings, safePath, section, "model", !this.capabilities.supportsCustomModelData(), "model value will be ignored on this server version");
      boolean supportsGoatHorns = this.supportsGoatHorns();
      boolean supportsArmorTrim = this.supportsArmorTrim();
      boolean supportsItemComponents = this.supportsItemComponents();
      boolean supportsPotionMeta = this.supportsPotionMeta();
      boolean supportsShieldMeta = this.supportsShieldMeta();
      this.warnIfSet(warnings, safePath, section, "music-instrument", !supportsGoatHorns, "music instruments are unsupported on this server version");
      this.warnIfSet(warnings, safePath, section, "trim-material", !supportsArmorTrim, "armor trims are unsupported on this server version");
      this.warnIfSet(warnings, safePath, section, "trim-pattern", !supportsArmorTrim, "armor trims are unsupported on this server version");
      this.warnIfSet(warnings, safePath, section, "armor-trim", !supportsArmorTrim, "armor trims are unsupported on this server version");
      this.warnIfSet(warnings, safePath, section, "model-data-component", !supportsItemComponents, "item components are unsupported on this server version");
      this.warnIfSet(warnings, safePath, section, "item-model", !supportsItemComponents, "item model components are unsupported on this server version");
      this.warnIfSet(warnings, safePath, section, "tooltip-style", !supportsItemComponents, "tooltip styles are unsupported on this server version");
      this.warnIfSet(warnings, safePath, section, "hide-tooltip", !supportsItemComponents, "hide-tooltip is unsupported on this server version");
      this.warnIfSet(warnings, safePath, section, "enchantment-glint-override", !supportsItemComponents, "enchantment glint overrides are unsupported on this server version");
      if (!supportsPotionMeta && (section.isConfigurationSection("potion") || ConfigurationKeys.isList(section, "potion-effects"))) {
         warnings.add(new CompatibilityWarning(safePath + ".potion", "potion metadata is unsupported on this server version"));
      }

      if (!supportsShieldMeta && this.referencesMaterial(section, "SHIELD")) {
         warnings.add(new CompatibilityWarning(safePath + ".material", "shield items are unsupported on this server version"));
      }

      return warnings;
   }

   public void warnRuntimeUnsupportedFeatures(ZaminShopPlugin plugin, ConfigurationSection section, String path) {
      if (plugin == null) {
         return;
      }

      for(CompatibilityWarning warning : this.inspect(section, path)) {
         String warningKey = warning.getPath() + ":" + warning.getMessage();
         if (WARNED_FEATURES.add(warningKey)) {
            plugin.warning("Config compatibility warning: " + warning.format());
         }
      }
   }

   private void warnIfSet(List<CompatibilityWarning> warnings, String path, ConfigurationSection section, String key, boolean unsupported, String message) {
      if (unsupported && ConfigurationKeys.isSet(section, key)) {
         warnings.add(new CompatibilityWarning(path + "." + ConfigurationKeys.find(section, key), message));
      }
   }

   private boolean referencesMaterial(ConfigurationSection section, String expectedMaterial) {
      String materialName = section.getString("material", "");
      if (materialName == null || materialName.trim().isEmpty()) {
         return false;
      }

      String normalizedMaterial = materialName.trim().toUpperCase(Locale.ROOT).replace(' ', '_').replace('-', '_');
      if (expectedMaterial.equals(normalizedMaterial)) {
         return true;
      }

      try {
         return expectedMaterial.equals(MaterialNameResolver.resolve(materialName, section.getString("damage", "0")).getNormalizedName());
      } catch (RuntimeException ignored) {
         return false;
      }
   }

   private boolean supportsPotionMeta() {
      return Bukkit.getServer() == null ? this.capabilityMatrix.supportsPotionMeta() : this.runtimeSupport.supportsPotionMeta();
   }

   private boolean supportsShieldMeta() {
      return Bukkit.getServer() == null ? this.capabilityMatrix.supportsShieldMeta() : this.runtimeSupport.supportsShieldMeta();
   }

   private boolean supportsGoatHorns() {
      return Bukkit.getServer() == null ? this.capabilityMatrix.supportsGoatHorns() : this.runtimeSupport.supportsGoatHorns();
   }

   private boolean supportsArmorTrim() {
      return Bukkit.getServer() == null ? this.capabilityMatrix.supportsArmorTrim() : this.runtimeSupport.supportsArmorTrim();
   }

   private boolean supportsItemComponents() {
      return Bukkit.getServer() == null ? this.capabilityMatrix.supportsItemComponents() : this.runtimeSupport.supportsItemComponents();
   }
}
