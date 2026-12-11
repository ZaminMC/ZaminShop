package net.zaminmc.zaminshop.feature.shop;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.config.ConfigurationKeys;
import net.zaminmc.zaminshop.config.Settings;
import net.zaminmc.zaminshop.feature.shop.loading.ShopConfigSource;
import net.zaminmc.zaminshop.feature.shop.loading.ShopLoadReport;
import net.zaminmc.zaminshop.gui.menu.ZMenuLoader;
import net.zaminmc.zaminshop.service.economy.EconomyType;
import net.zaminmc.zaminshop.util.ChatUtils;
import net.zaminmc.zaminshop.util.PlaceholderUtils;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import org.bukkit.configuration.ConfigurationSection;

public final class ShopDefinitionLoader {
   public Shop load(ShopConfigSource source, ShopLoadReport report) {
      String shopId = source.getShopId();
      ConfigurationSection shopSection = source.getSection();
      int inventorySize = this.readInventorySize(shopSection, source, report);
      EconomyType economyType = this.readEconomyType(shopSection, source, report);
      List<String> worldsWhitelist = new ArrayList<String>();
      List<String> worldsBlacklist = new ArrayList<String>();
      this.readWorldFilters(shopSection, worldsWhitelist, worldsBlacklist);

      String menuTitle = ConfigurationKeys.getString(shopSection, "menu-title", shopSection.getString("name"));
      Shop shop = new Shop(shopId, ChatUtils.fixColors(PlaceholderUtils.apply(null, menuTitle)), inventorySize, economyType, worldsWhitelist, worldsBlacklist);
      shop.setCurrencyProviderIds(this.readCurrencyProviderIds(shopSection));
      shop.setMenuDefinition((new ZMenuLoader()).load(shopId, shopSection));
      shop.setOpenSubCommands(this.readStringList(shopSection, "open-sub-command"));
      this.applyShopOptions(shop, shopSection);
      shop.setRequiredPermissions(this.mergeUnique(source.getViewPermissions(), this.readCategoryPermission(shopSection, "view-permission", "permission")));
      shop.setBuyPermissions(this.mergeUnique(source.getBuyPermissions(), this.readCategoryPermission(shopSection, "buy-permission")));
      return shop;
   }

   /** Category files may carry their own permission keys; they combine with any file-level permissions from the loader. */
   private List<String> readCategoryPermission(ConfigurationSection shopSection, String... keys) {
      for (String key : keys) {
         String value = shopSection.getString(key);
         if (value != null && !value.trim().isEmpty()) {
            List<String> permissions = new ArrayList<String>();
            permissions.add(value.trim());
            return permissions;
         }
      }

      return Collections.emptyList();
   }

   private List<String> mergeUnique(List<String> first, List<String> second) {
      List<String> merged = new ArrayList<String>();
      for (String value : first) {
         if (!merged.contains(value)) {
            merged.add(value);
         }
      }
      for (String value : second) {
         if (!merged.contains(value)) {
            merged.add(value);
         }
      }
      return merged;
   }

   private int readInventorySize(ConfigurationSection shopSection, ShopConfigSource source, ShopLoadReport report) {
      int configuredSize = shopSection.isSet("rows") ? shopSection.getInt("rows") * 9 : shopSection.getInt("size");
      if (configuredSize == 0) {
         return 54;
      }
      if (configuredSize % 9 != 0) {
         report.warn(source.describe("size"), "invalid size. Valid values are 9, 18, 27, 36, 45 and 54. Using 54.");
         return 54;
      }
      return configuredSize;
   }

   private EconomyType readEconomyType(ConfigurationSection shopSection, ShopConfigSource source, ShopLoadReport report) {
      if (!shopSection.isSet("economy")) {
         return null;
      }

      try {
         return EconomyType.valueOf(shopSection.getString("economy"));
      } catch (IllegalArgumentException exception) {
         report.warn(source.describe("economy"), "invalid economy provider. Valid values are " + ChatUtils.getValuesList(EconomyType.class) + ".");
         return null;
      }
   }

   /** Optional category-level currency scoping: restricts this category to the listed enabled providers. */
   private List<String> readCurrencyProviderIds(ConfigurationSection shopSection) {
      List<String> configured = shopSection.getStringList("currencies");
      List<String> result = new ArrayList<String>();
      for (String providerId : configured) {
         if (providerId == null || providerId.trim().isEmpty()) {
            continue;
         }

         String normalized = providerId.trim().toLowerCase(Locale.ROOT).replace('_', '-');
         if (Settings.currencyProviderTypes.containsKey(normalized) && !result.contains(normalized)) {
            result.add(normalized);
         }
      }

      return result;
   }

   private void readWorldFilters(ConfigurationSection shopSection, List<String> worldsWhitelist, List<String> worldsBlacklist) {
      if (ConfigurationKeys.isList(shopSection, "worlds-whitelist")) {
         ConfigurationKeys.getStringList(shopSection, "worlds-whitelist").forEach(world -> worldsWhitelist.add(world.toLowerCase(Locale.ROOT)));
      } else if (ConfigurationKeys.isList(shopSection, "worlds-blacklist")) {
         ConfigurationKeys.getStringList(shopSection, "worlds-blacklist").forEach(world -> worldsBlacklist.add(world.toLowerCase(Locale.ROOT)));
      }
   }

   private void applyShopOptions(Shop shop, ConfigurationSection shopSection) {
      shop.setDenyDirectAccess(ConfigurationKeys.getBoolean(shopSection, "deny-direct-access", false));
      shop.setEnablePerItemPermissions(ConfigurationKeys.getBoolean(shopSection, "enable-per-item-permissions", false));
      shop.setEnableBuyGUI(ConfigurationKeys.getBoolean(shopSection, "enable-buy-gui", Settings.enableBuyGUI));
      shop.setEnableSellGUI(ConfigurationKeys.getBoolean(shopSection, "enable-sell-gui", Settings.enableSellGUI));
      shop.setEnableBuyMoreGUI(ConfigurationKeys.getBoolean(shopSection, "enable-buy-more-gui", Settings.enableBuyMoreGUI));
      shop.setEnableSellMoreGUI(ConfigurationKeys.getBoolean(shopSection, "enable-sell-more-gui", Settings.enableSellMoreGUI));
      shop.setEnableSellGUISellAll(ConfigurationKeys.getBoolean(shopSection, "enable-sell-gui-sell-all", Settings.enableSellGUISellAll));
      shop.setMessageBuy(ConfigurationKeys.getString(shopSection, "message-buy"));
      shop.setMessageSell(ConfigurationKeys.getString(shopSection, "message-sell"));
      shop.setMessageSellAll(ConfigurationKeys.getString(shopSection, "message-sell-all"));
      shop.setMessageCannotAfford(ConfigurationKeys.getString(shopSection, "message-cannot-afford"));
   }

   private List<String> readStringList(ConfigurationSection section, String... keys) {
      for(String key : keys) {
         if (ConfigurationKeys.isList(section, key)) {
            return new ArrayList<>(ConfigurationKeys.getStringList(section, key));
         }

         if (ConfigurationKeys.isString(section, key)) {
            return Collections.singletonList(ConfigurationKeys.getString(section, key));
         }
      }

      return Collections.emptyList();
   }

}
