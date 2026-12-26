package net.zaminmc.zaminshop.config;

import java.util.Collections;
import java.util.List;
import org.bukkit.configuration.ConfigurationSection;

/**
 * Resolves ZaminShop configuration keys while treating hyphens and underscores
 * as equivalent separators. Hyphen-case remains the canonical form.
 */
public final class ConfigurationKeys {
   private ConfigurationKeys() {
   }

   /**
    * Finds the configured spelling for a canonical key.
    *
    * @param section configuration section to inspect
    * @param canonicalKey canonical hyphen-case key
    * @return the configured key, or the canonical key when neither spelling exists
    */
   public static String find(ConfigurationSection section, String canonicalKey) {
      if (section == null || canonicalKey == null) {
         return canonicalKey;
      }
      if (section.isSet(canonicalKey)) {
         return canonicalKey;
      }

      String alternateKey = canonicalKey.indexOf('-') >= 0
         ? canonicalKey.replace('-', '_')
         : canonicalKey.replace('_', '-');
      return section.isSet(alternateKey) ? alternateKey : canonicalKey;
   }

   /**
    * Checks whether either supported spelling is configured.
    *
    * @param section configuration section to inspect
    * @param canonicalKey canonical hyphen-case key
    * @return true when the key is present
    */
   public static boolean isSet(ConfigurationSection section, String canonicalKey) {
      return section != null && section.isSet(find(section, canonicalKey));
   }

   /**
    * Checks whether the configured value is a string.
    *
    * @param section configuration section to inspect
    * @param canonicalKey canonical hyphen-case key
    * @return true when the value is a string
    */
   public static boolean isString(ConfigurationSection section, String canonicalKey) {
      return section != null && section.isString(find(section, canonicalKey));
   }

   /**
    * Checks whether the configured value is a list.
    *
    * @param section configuration section to inspect
    * @param canonicalKey canonical hyphen-case key
    * @return true when the value is a list
    */
   public static boolean isList(ConfigurationSection section, String canonicalKey) {
      return section != null && section.isList(find(section, canonicalKey));
   }

   /**
    * Reads an untyped value.
    *
    * @param section configuration section to read
    * @param canonicalKey canonical hyphen-case key
    * @return configured value, or null
    */
   public static Object get(ConfigurationSection section, String canonicalKey) {
      return section == null ? null : section.get(find(section, canonicalKey));
   }

   /**
    * Reads a string value.
    *
    * @param section configuration section to read
    * @param canonicalKey canonical hyphen-case key
    * @return configured value, or null
    */
   public static String getString(ConfigurationSection section, String canonicalKey) {
      return section == null ? null : section.getString(find(section, canonicalKey));
   }

   /**
    * Reads a string value with a fallback.
    *
    * @param section configuration section to read
    * @param canonicalKey canonical hyphen-case key
    * @param fallback value used when the key is absent
    * @return configured or fallback value
    */
   public static String getString(ConfigurationSection section, String canonicalKey, String fallback) {
      return section == null ? fallback : section.getString(find(section, canonicalKey), fallback);
   }

   /**
    * Reads an integer value with a fallback.
    *
    * @param section configuration section to read
    * @param canonicalKey canonical hyphen-case key
    * @param fallback value used when the key is absent
    * @return configured or fallback value
    */
   public static int getInt(ConfigurationSection section, String canonicalKey, int fallback) {
      return section == null ? fallback : section.getInt(find(section, canonicalKey), fallback);
   }

   /**
    * Reads a boolean value with a fallback.
    *
    * @param section configuration section to read
    * @param canonicalKey canonical hyphen-case key
    * @param fallback value used when the key is absent
    * @return configured or fallback value
    */
   public static boolean getBoolean(ConfigurationSection section, String canonicalKey, boolean fallback) {
      return section == null ? fallback : section.getBoolean(find(section, canonicalKey), fallback);
   }

   /**
    * Reads a string list.
    *
    * @param section configuration section to read
    * @param canonicalKey canonical hyphen-case key
    * @return configured values, or an empty list
    */
   public static List<String> getStringList(ConfigurationSection section, String canonicalKey) {
      return section == null ? Collections.emptyList() : section.getStringList(find(section, canonicalKey));
   }

   /**
    * Reads a child configuration section.
    *
    * @param section parent configuration section
    * @param canonicalKey canonical hyphen-case key
    * @return child section, or null
    */
   public static ConfigurationSection getSection(ConfigurationSection section, String canonicalKey) {
      return section == null ? null : section.getConfigurationSection(find(section, canonicalKey));
   }
}
