package com.zamin.zaminshop.platform.item;

import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.config.canonical.CompatibilityWarning;
import com.zamin.zaminshop.platform.capability.ServerCapabilities;
import com.zamin.zaminshop.util.NmsUtils;
import com.zamin.zaminshop.util.NmsVersion;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.configuration.ConfigurationSection;

public final class VersionedItemFeatureSupport {
   private static final Set<String> WARNED_FEATURES = ConcurrentHashMap.newKeySet();
   private final ServerCapabilities capabilities;

   public VersionedItemFeatureSupport(ServerCapabilities capabilities) {
      this.capabilities = capabilities;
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
      this.warnIfSet(warnings, safePath, section, "custom_model_data", !this.capabilities.supportsCustomModelData(), "custom model data will be ignored on this server version");
      this.warnIfSet(warnings, safePath, section, "model", !this.capabilities.supportsCustomModelData(), "model value will be ignored on this server version");
      this.warnIfSet(warnings, safePath, section, "musicInstrument", !this.supportsGoatHorns(), "music instruments are unsupported on this server version");
      this.warnIfSet(warnings, safePath, section, "trim_material", !this.supportsArmorTrim(), "armor trims are unsupported on this server version");
      this.warnIfSet(warnings, safePath, section, "trim_pattern", !this.supportsArmorTrim(), "armor trims are unsupported on this server version");
      this.warnIfSet(warnings, safePath, section, "armorTrim", !this.supportsArmorTrim(), "armor trims are unsupported on this server version");
      this.warnIfSet(warnings, safePath, section, "model_data_component", !this.supportsItemComponents(), "item components are unsupported on this server version");
      this.warnIfSet(warnings, safePath, section, "item_model", !this.supportsItemComponents(), "item model components are unsupported on this server version");
      this.warnIfSet(warnings, safePath, section, "tooltip_style", !this.supportsItemComponents(), "tooltip styles are unsupported on this server version");
      this.warnIfSet(warnings, safePath, section, "hide_tooltip", !this.supportsItemComponents(), "hide_tooltip is unsupported on this server version");
      this.warnIfSet(warnings, safePath, section, "enchantment_glint_override", !this.supportsItemComponents(), "enchantment glint overrides are unsupported on this server version");
      if (!this.supportsPotionMeta() && (section.isConfigurationSection("potion") || section.isList("potion_effects"))) {
         warnings.add(new CompatibilityWarning(safePath + ".potion", "potion metadata is unsupported on this server version"));
      }

      if (!this.supportsShields() && this.referencesMaterial(section, "SHIELD")) {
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
      if (unsupported && section.isSet(key)) {
         warnings.add(new CompatibilityWarning(path + "." + key, message));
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
         return expectedMaterial.equals(MaterialNameResolver.resolve(materialName, section.getString("damage", section.getString("data", "0"))).getNormalizedName());
      } catch (RuntimeException ignored) {
         return false;
      }
   }

   private boolean supportsPotionMeta() {
      return NmsUtils.isNmsVersionAtLeast(NmsVersion.v1_9);
   }

   private boolean supportsShields() {
      return this.capabilities.supportsOffhand();
   }

   private boolean supportsGoatHorns() {
      return NmsUtils.isNmsVersionAtLeast(NmsVersion.v1_19);
   }

   private boolean supportsArmorTrim() {
      return NmsUtils.isNmsVersionAtLeast(NmsVersion.v1_20);
   }

   private boolean supportsItemComponents() {
      return NmsUtils.isNmsVersionAtLeast(NmsVersion.v1_21);
   }
}
