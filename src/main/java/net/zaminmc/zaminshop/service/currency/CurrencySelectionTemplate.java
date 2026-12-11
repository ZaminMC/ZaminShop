package net.zaminmc.zaminshop.service.currency;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.bukkit.configuration.ConfigurationSection;

/**
 * Parsed once per runtime activation so currency selection menus do not read the
 * live config while players are clicking through an older menu generation.
 */
public final class CurrencySelectionTemplate {
   private final int rows;
   private final String title;
   private final List<Integer> slots;
   private final FillerStyle filler;
   private final String openSound;
   private final Map<String, ProviderStyle> providers;

   private CurrencySelectionTemplate(int rows, String title, List<Integer> slots, FillerStyle filler, String openSound, Map<String, ProviderStyle> providers) {
      this.rows = rows;
      this.title = title;
      this.slots = Collections.unmodifiableList(new ArrayList<Integer>(slots));
      this.filler = filler;
      this.openSound = openSound == null ? "" : openSound;
      this.providers = Collections.unmodifiableMap(new LinkedHashMap<String, ProviderStyle>(providers));
   }

   public static CurrencySelectionTemplate load(ConfigurationSection root) {
      ConfigurationSection menu = root == null ? null : root.getConfigurationSection("currency-selection.menu");
      int rows = menu == null ? 3 : Math.max(1, Math.min(6, menu.getInt("rows", 3)));
      String title = menu == null ? "&8Choose Currency" : menu.getString("title", "&8Choose Currency");
      List<Integer> slots = menu == null ? Arrays.asList(11, 13, 15) : new ArrayList<Integer>(menu.getIntegerList("slots"));
      if (slots.isEmpty()) {
         slots = Arrays.asList(11, 13, 15);
      }

      FillerStyle filler = FillerStyle.load(menu == null ? null : menu.getConfigurationSection("filler"));
      String openSound = menu == null ? "" : menu.getString("open-sound", "");
      Map<String, ProviderStyle> providerStyles = new LinkedHashMap<String, ProviderStyle>();
      ConfigurationSection providers = root == null ? null : root.getConfigurationSection("providers");
      if (providers != null) {
         for(String providerId : providers.getKeys(false)) {
            ConfigurationSection provider = providers.getConfigurationSection(providerId);
            if (provider != null) {
               providerStyles.put(providerId.toLowerCase(Locale.ROOT), ProviderStyle.load(providerId, provider));
            }
         }
      }

      return new CurrencySelectionTemplate(rows, title, slots, filler, openSound, providerStyles);
   }

   public int getRows() {
      return this.rows;
   }

   public String getTitle() {
      return this.title;
   }

   public List<Integer> getSlots() {
      return this.slots;
   }

   public FillerStyle getFiller() {
      return this.filler;
   }

   public String getOpenSound() {
      return this.openSound;
   }

   public ProviderStyle getProviderStyle(String providerId) {
      if (providerId == null) {
         return ProviderStyle.DEFAULT;
      }

      ProviderStyle style = this.providers.get(providerId.toLowerCase(Locale.ROOT));
      return style == null ? ProviderStyle.DEFAULT : style;
   }

   public static final class FillerStyle {
      private final String material;
      private final String displayName;
      private final List<String> lore;

      private FillerStyle(String material, String displayName, List<String> lore) {
         this.material = material;
         this.displayName = displayName;
         this.lore = Collections.unmodifiableList(new ArrayList<String>(lore));
      }

      private static FillerStyle load(ConfigurationSection section) {
         if (section == null) {
            return null;
         }

         return new FillerStyle(
            section.getString("material", "GRAY_STAINED_GLASS_PANE"),
            section.getString("display-name", "&r"),
            section.getStringList("lore")
         );
      }

      public String getMaterial() {
         return this.material;
      }

      public String getDisplayName() {
         return this.displayName;
      }

      public List<String> getLore() {
         return this.lore;
      }
   }

   public static final class ProviderStyle {
      public static final ProviderStyle DEFAULT = new ProviderStyle("", Collections.<String>emptyList(), "GOLD_INGOT", "&e%currency_name%", Collections.<String>emptyList());
      private final String displayName;
      private final List<String> description;
      private final String iconMaterial;
      private final String iconDisplayName;
      private final List<String> iconLore;

      private ProviderStyle(String displayName, List<String> description, String iconMaterial, String iconDisplayName, List<String> iconLore) {
         this.displayName = displayName == null ? "" : displayName;
         this.description = Collections.unmodifiableList(new ArrayList<String>(description));
         this.iconMaterial = iconMaterial == null ? "GOLD_INGOT" : iconMaterial;
         this.iconDisplayName = iconDisplayName == null ? "&e%currency_name%" : iconDisplayName;
         this.iconLore = Collections.unmodifiableList(new ArrayList<String>(iconLore));
      }

      private static ProviderStyle load(String providerId, ConfigurationSection section) {
         ConfigurationSection icon = section.getConfigurationSection("icon");
         return new ProviderStyle(
            section.getString("display-name", providerId),
            section.getStringList("description"),
            icon == null ? "GOLD_INGOT" : icon.getString("material", "GOLD_INGOT"),
            icon == null ? "&e%currency_name%" : icon.getString("display-name", "&e%currency_name%"),
            icon == null ? Collections.<String>emptyList() : icon.getStringList("lore")
         );
      }

      public String getDisplayName() {
         return this.displayName;
      }

      public List<String> getDescription() {
         return this.description;
      }

      public String getIconMaterial() {
         return this.iconMaterial;
      }

      public String getIconDisplayName() {
         return this.iconDisplayName;
      }

      public List<String> getIconLore() {
         return this.iconLore;
      }
   }
}
