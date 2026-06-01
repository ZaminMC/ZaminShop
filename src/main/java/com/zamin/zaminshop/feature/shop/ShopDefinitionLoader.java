package com.zamin.zaminshop.feature.shop;

import com.zamin.zaminshop.config.Settings;
import com.zamin.zaminshop.exception.item.ItemLoadException;
import com.zamin.zaminshop.feature.shop.loading.ShopConfigSource;
import com.zamin.zaminshop.feature.shop.loading.ShopLoadReport;
import com.zamin.zaminshop.gui.click.GuiClickActions;
import com.zamin.zaminshop.gui.element.button.GuiButton;
import com.zamin.zaminshop.gui.menu.ZMenuLoader;
import com.zamin.zaminshop.service.economy.EconomyType;
import com.zamin.zaminshop.util.ChatUtils;
import com.zamin.zaminshop.util.ItemUtils;
import com.zamin.zaminshop.util.PlaceholderUtils;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;

final class ShopDefinitionLoader {
   Shop load(ShopConfigSource source, ShopLoadReport report) {
      String shopId = source.getShopId();
      ConfigurationSection shopSection = source.getSection();
      int inventorySize = this.readInventorySize(shopSection, source, report);
      Map<Integer, String> namePerPage = this.readNamesPerPage(shopSection);
      EconomyType economyType = this.readEconomyType(shopSection, source, report);
      ItemStack fillItem = this.readFillItem(shopSection, source, report);
      GuiClickActions guiClickActions = this.readClickActions(shopSection);
      List<String> worldsWhitelist = new ArrayList<String>();
      List<String> worldsBlacklist = new ArrayList<String>();
      this.readWorldFilters(shopSection, worldsWhitelist, worldsBlacklist);

      String menuTitle = shopSection.getString("menu_title", shopSection.getString("name"));
      Shop shop = new Shop(shopId, ChatUtils.fixColors(PlaceholderUtils.apply(null, menuTitle)), namePerPage, inventorySize, economyType, fillItem, guiClickActions, worldsWhitelist, worldsBlacklist);
      shop.setPackId(source.getShopPackId());
      shop.setLocalId(source.getLocalShopId());
      shop.setMenuDefinition((new ZMenuLoader()).load(shopId, shopSection));
      shop.setOpenSubCommands(this.readStringList(shopSection, "open_sub_command", "open_sub_commands"));
      this.applyShopOptions(shop, shopSection);
      this.applyShopButtons(shop, shopSection, source, report);
      return shop;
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

   private Map<Integer, String> readNamesPerPage(ConfigurationSection shopSection) {
      Map<Integer, String> namePerPage = new HashMap<Integer, String>();
      if (!shopSection.isConfigurationSection("namePerPage")) {
         return namePerPage;
      }

      ConfigurationSection namesSection = shopSection.getConfigurationSection("namePerPage");
      for(String page : namesSection.getKeys(false)) {
         namePerPage.put(Integer.valueOf(page), ChatUtils.fixColors(PlaceholderUtils.apply(null, namesSection.getString(page))));
      }
      return namePerPage;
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

   private ItemStack readFillItem(ConfigurationSection shopSection, ShopConfigSource source, ShopLoadReport report) {
      if (shopSection.isConfigurationSection("items.filler")) {
         try {
            return ShopConfigItemStackReader.load(shopSection.getConfigurationSection("items.filler"));
         } catch (ItemLoadException exception) {
            report.warn(source.describe("items.filler"), "invalid filler item, using air instead: " + exception.getMessage());
            return new ItemStack(Material.AIR, 1);
         }
      }

      if (shopSection.isConfigurationSection("fillItem")) {
         try {
            return ItemUtils.loadItemStackFromConfig(shopSection, "fillItem");
         } catch (ItemLoadException exception) {
            report.warn(source.describe("fillItem"), "invalid fill item, using air instead: " + exception.getMessage());
         }
      }

      return new ItemStack(Material.AIR, 1);
   }

   private GuiClickActions readClickActions(ConfigurationSection shopSection) {
      GuiClickActions guiClickActions = new GuiClickActions();
      if (shopSection.isConfigurationSection("clickActions")) {
         guiClickActions.load(shopSection.getConfigurationSection("clickActions"), false);
      }
      return guiClickActions;
   }

   private void readWorldFilters(ConfigurationSection shopSection, List<String> worldsWhitelist, List<String> worldsBlacklist) {
      if (shopSection.isList("worldsWhitelist")) {
         shopSection.getStringList("worldsWhitelist").forEach(world -> worldsWhitelist.add(world.toLowerCase(Locale.ROOT)));
      } else if (shopSection.isList("worldsBlacklist")) {
         shopSection.getStringList("worldsBlacklist").forEach(world -> worldsBlacklist.add(world.toLowerCase(Locale.ROOT)));
      }
   }

   private void applyShopOptions(Shop shop, ConfigurationSection shopSection) {
      shop.setDenyDirectAccess(shopSection.getBoolean("denyDirectAccess", false));
      shop.setEnablePerItemPermissions(shopSection.getBoolean("enablePerItemPermissions", false));
      shop.setRequiredPermissions(this.readPermissionList(shopSection));
      shop.setEnableBuyGUI(shopSection.getBoolean("enableBuyGUI", Settings.enableBuyGUI));
      shop.setEnableSellGUI(shopSection.getBoolean("enableSellGUI", Settings.enableSellGUI));
      shop.setEnableBuyMoreGUI(shopSection.getBoolean("enableBuyMoreGUI", Settings.enableBuyMoreGUI));
      shop.setEnableSellMoreGUI(shopSection.getBoolean("enableSellMoreGUI", Settings.enableSellMoreGUI));
      shop.setEnableSellGUISellAll(shopSection.getBoolean("enableSellGUISellAll", Settings.enableSellGUISellAll));
      shop.setMessageBuy(shopSection.getString("messageBuy"));
      shop.setMessageSell(shopSection.getString("messageSell"));
      shop.setMessageSellAll(shopSection.getString("messageSellAll"));
      shop.setMessageCannotAfford(shopSection.getString("messageCannotAfford"));
   }

   private void applyShopButtons(Shop shop, ConfigurationSection shopSection, ShopConfigSource source, ShopLoadReport report) {
      if (shopSection.isConfigurationSection("buttons.goBack")) {
         ItemStack goBackItem = this.loadOptionalButtonItem(shopSection, "buttons.goBack.item", source, report, "go-back");
         if (goBackItem == null) {
            goBackItem = Settings.buttonGoBack.getItemStack().clone();
         }

         if (shopSection.get("buttons.goBack.slots") != null) {
            shop.setButtonGoBack(new GuiButton("goBack", goBackItem, shopSection.getIntegerList("buttons.goBack.slots")));
         } else if (shopSection.get("buttons.goBack.slot") != null) {
            int goBackSlot = shopSection.getInt("buttons.goBack.slot", Settings.buttonGoBack.getSlot());
            shop.setButtonGoBack(new GuiButton("goBack", goBackItem, goBackSlot));
         }
      }

      if (shopSection.isConfigurationSection("buttons.previousPage")) {
         ItemStack previousPageItem = this.loadOptionalButtonItem(shopSection, "buttons.previousPage.item", source, report, "previous-page");
         if (previousPageItem == null) {
            previousPageItem = Settings.buttonPreviousPage.getItemStack().clone();
         }

         int previousPageSlot = shopSection.getInt("buttons.previousPage.slot", Settings.buttonPreviousPage.getSlot());
         shop.setButtonPreviousPage(new GuiButton("previousPage", previousPageItem, previousPageSlot));
      }

      if (shopSection.isConfigurationSection("buttons.nextPage")) {
         ItemStack nextPageItem = this.loadOptionalButtonItem(shopSection, "buttons.nextPage.item", source, report, "next-page");
         if (nextPageItem == null) {
            nextPageItem = Settings.buttonNextPage.getItemStack().clone();
         }

         int nextPageSlot = shopSection.getInt("buttons.nextPage.slot", Settings.buttonNextPage.getSlot());
         shop.setButtonNextPage(new GuiButton("nextPage", nextPageItem, nextPageSlot));
      }
   }

   private ItemStack loadOptionalButtonItem(ConfigurationSection section, String path, ShopConfigSource source, ShopLoadReport report, String label) {
      if (!section.isConfigurationSection(path)) {
         return null;
      }

      try {
         return ItemUtils.loadItemStackFromConfig(section, path);
      } catch (ItemLoadException exception) {
         report.warn(source.describe(path), "invalid " + label + " button item, using default button: " + exception.getMessage());
         return null;
      }
   }

   private List<String> readStringList(ConfigurationSection section, String... keys) {
      for(String key : keys) {
         if (section.isList(key)) {
            return new ArrayList<>(section.getStringList(key));
         }

         if (section.isString(key)) {
            return Collections.singletonList(section.getString(key));
         }
      }

      return Collections.emptyList();
   }

   private List<String> readPermissionList(ConfigurationSection section) {
      if (section == null) {
         return Collections.emptyList();
      }

      if (section.isList("required-permissions")) {
         return new ArrayList<>(section.getStringList("required-permissions"));
      }

      if (section.isList("required_permissions")) {
         return new ArrayList<>(section.getStringList("required_permissions"));
      }

      if (section.isString("permission")) {
         return Collections.singletonList(section.getString("permission"));
      }

      if (section.isList("permissions")) {
         return new ArrayList<>(section.getStringList("permissions"));
      }

      if (section.isString("permissions")) {
         return Collections.singletonList(section.getString("permissions"));
      }

      return Collections.emptyList();
   }
}
