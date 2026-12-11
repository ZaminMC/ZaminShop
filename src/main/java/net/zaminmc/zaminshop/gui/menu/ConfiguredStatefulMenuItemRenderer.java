package net.zaminmc.zaminshop.gui.menu;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.feature.shop.Shop;
import net.zaminmc.zaminshop.feature.shop.ShopManager;
import net.zaminmc.zaminshop.feature.shop.item.ShopItem;
import net.zaminmc.zaminshop.service.input.MenuInputService;
import net.zaminmc.zaminshop.platform.text.InventoryTitleResolver;
import net.zaminmc.zaminshop.platform.item.MaterialNameResolver;
import net.zaminmc.zaminshop.util.ChatUtils;
import net.zaminmc.zaminshop.util.ItemUtils;
import net.zaminmc.zaminshop.util.PlaceholderUtils;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.Material;

/**
 * Renders menu items whose appearance depends on runtime context instead of only
 * static YAML fields.
 */
final class ConfiguredStatefulMenuItemRenderer {
   private final ZaminShopPlugin plugin;

   ConfiguredStatefulMenuItemRenderer(ZaminShopPlugin plugin) {
      this.plugin = plugin;
   }

   ItemStack render(Player player, MenuSession session, Shop shop, net.zaminmc.zaminshop.gui.menu.model.ZMenuItemDefinition item, Map<String, String> placeholders) {
      if (item == null) {
         return null;
      }

      if (this.usesSelectedItemMaterial(item)) {
         return this.renderSelectedContextItem(player, session, shop, item, placeholders);
      }

      String type = item.getType() == null ? "" : item.getType().trim().toUpperCase(Locale.ROOT);
      if ("SHOP_ITEM".equals(type)) {
         return this.renderPrimaryShopItem(player, session, shop, item, placeholders);
      }

      if ("PLAYER_SETTING".equals(type) || "CONFIRM".equals(type)) {
         return this.renderToggleItem(player, session, item, placeholders, this.resolvePlayerMode(session, item));
      }

      if ("AMOUNT_INPUT".equals(type)) {
         return this.renderAmountInputItem(player, session, item, placeholders);
      }

      // Amount behavior types (AMOUNT_CONFIRM, OPEN_BULK_BUY, ...) are no longer
      // rendered as typed controls: behavior belongs in click actions and
      // visibility in view requirements.

      return null;
   }

   private boolean usesSelectedItemMaterial(net.zaminmc.zaminshop.gui.menu.model.ZMenuItemDefinition item) {
      if (item == null || item.getItemSpec() == null || item.getItemSpec().getMaterial() == null) {
         return false;
      }

      String material = item.getItemSpec().getMaterial().toLowerCase(Locale.ROOT);
      return material.contains("%selected-item%") || material.contains("%selected-item-exact%");
   }

   private ItemStack renderSelectedContextItem(Player player, MenuSession session, Shop shop, net.zaminmc.zaminshop.gui.menu.model.ZMenuItemDefinition item, Map<String, String> placeholders) {
      if (session == null || session.getPrimaryContextShopItem() == null) {
         return null;
      }

      return this.renderPrimaryShopItem(player, session, shop, item, placeholders);
   }

   private Player playerOf(MenuSession session) {
      return session == null ? null : session.getPlayer();
   }

   private ItemStack renderPrimaryShopItem(Player player, MenuSession session, Shop shop, net.zaminmc.zaminshop.gui.menu.model.ZMenuItemDefinition item, Map<String, String> placeholders) {
      if (session == null || session.getPrimaryContextShopItem() == null) {
         return null;
      }

      ShopItem contextItem = session.getPrimaryContextShopItem();
      ItemStack sourceItem = contextItem.getPlaceholder() == null ? contextItem.getItem() : contextItem.getPlaceholder();
      ItemStack display = sourceItem == null ? null : sourceItem.clone();
      int amount = session.getPrimaryContextAmount();
      if (display != null) {
         display.setAmount(Math.min(Math.max(1, amount), Math.max(1, display.getMaxStackSize())));
      }

      Map<String, String> merged = new HashMap<>(placeholders);
      merged.put("%amount%", String.valueOf(amount));
      merged.put("%quantity%", String.valueOf(amount));
      String selectedItemName = display == null ? "" : ItemUtils.formatItemName(display, player);
      merged.put("%selected-item-name%", selectedItemName);
      merged.put("%selected-item%", this.resolveMaterialDirective(sourceItem));
      merged.put("%selected-item-exact%", this.resolveExactMaterialId(sourceItem));
      display = ItemUtils.applyViewerPlaceholders(player, display, merged);
      Shop owningShop = contextItem.getShop() == null ? shop : contextItem.getShop();
      if (owningShop != null) {
         this.plugin.getShopManager().applyShopLore(display, player, owningShop, contextItem, contextItem.getBuyPriceForAmount(player, amount), contextItem.getSellPriceForAmount(player, amount));
      }

      this.applyConfiguredMeta(player, display, item.getSourceSection(), merged);
      return display;
   }

   private ItemStack renderToggleItem(Player player, MenuSession session, net.zaminmc.zaminshop.gui.menu.model.ZMenuItemDefinition item, Map<String, String> placeholders, String mode) {
      ConfigurationSection source = item.getSourceSection();
      if (source == null) {
         return null;
      }

      ConfigurationSection currentSection = source.getConfigurationSection("current." + mode);
      ConfigurationSection renderSection = currentSection == null ? source : currentSection;
      Map<String, String> merged = new HashMap<>(placeholders);
      merged.put("%zaminshop-setting-mode%", mode);
      merged.put("%setting-mode%", mode);
      merged.putAll(resolveSettingPlaceholders(session, item));
      String material = PlaceholderUtils.apply(player, renderSection.getString("material", source.getString("material", "STONE")), merged);
      return ConfiguredItemRenderer.render(player, renderSection, material, merged);
   }

   private ItemStack renderAmountInputItem(Player player, MenuSession session, net.zaminmc.zaminshop.gui.menu.model.ZMenuItemDefinition item, Map<String, String> placeholders) {
      if (!(session instanceof AmountSelectorMenu) || player == null || item == null || item.getSourceSection() == null) {
         return null;
      }

      AmountSelectorMenu amountMenu = (AmountSelectorMenu)session;
      MenuInputService inputService = this.plugin.getMenuInputService();
      if (inputService == null) {
         return ConfiguredItemRenderer.render(player, item.getSourceSection(), item.getItemSpec(), placeholders);
      }

      MenuInputService.AmountInputView inputView = inputService.describeAmountInput(player, amountMenu.getShop(), amountMenu.getShopItem(), amountMenu.getActionType());
      ConfigurationSection section = item.getSourceSection();
      ConfigurationSection renderSection = this.resolveAmountInputSection(section, inputView);
      Map<String, String> merged = new HashMap<String, String>(placeholders);
      merged.put("%input%", inputView.getDisplayValue());
      merged.put("%amount-input%", inputView.getDisplayValue());
      merged.put("%currency%", amountMenu.resolveCurrencyDisplayName());
      merged.put("%cost%", amountMenu.resolveActionPrice(amountMenu.resolveDisplayedAmount()));

      String material = item.getItemSpec() == null ? renderSection.getString("material", section.getString("material", "PAPER")) : item.getItemSpec().getMaterial();
      if (inputView.isInvalid()) {
         material = inputView.getInvalidMaterial();
      } else if (inputView.isLimitExceeded()) {
         material = inputView.getLimitExceededMaterial();
      } else if (inputView.isValid() && inputView.shouldUseShopItemMaterial()) {
         ItemStack renderedItem = this.renderAmountInputDisplayItem(player, amountMenu, renderSection, merged);
         if (renderedItem != null) {
            return renderedItem;
         }
      }

      return ConfiguredItemRenderer.render(player, renderSection, material, merged);
   }

   private ItemStack renderAmountInputDisplayItem(Player player, AmountSelectorMenu amountMenu, ConfigurationSection renderSection, Map<String, String> placeholders) {
      ItemStack displayItem = amountMenu.getDisplayItem();
      if (displayItem == null || displayItem.getType() == null || displayItem.getType() == Material.AIR) {
         return null;
      }

      ItemStack rendered = displayItem.clone();
      rendered.setAmount(Math.max(1, renderSection.getInt("amount", renderSection.getInt("quantity", 1))));
      this.applyConfiguredMeta(player, rendered, renderSection, placeholders);
      return ItemUtils.applyViewerPlaceholders(player, rendered, placeholders);
   }

   private ConfigurationSection resolveAmountInputSection(ConfigurationSection rootSection, MenuInputService.AmountInputView inputView) {
      if (rootSection == null || inputView == null) {
         return rootSection;
      }

      String statePath;
      if (inputView.isValid()) {
         statePath = "current.valid";
      } else if (inputView.isLimitExceeded()) {
         statePath = "current.limit-exceeded";
      } else if (inputView.isInvalid()) {
         statePath = "current.invalid";
      } else {
         statePath = "current.empty";
      }

      ConfigurationSection stateSection = rootSection.getConfigurationSection(statePath);
      return stateSection == null ? rootSection : stateSection;
   }

   private Map<String, String> resolveSettingPlaceholders(MenuSession session, net.zaminmc.zaminshop.gui.menu.model.ZMenuItemDefinition item) {
      Map<String, String> placeholders = new HashMap<>();
      String playerKey = resolvePlayerSettingKey(item);
      if (!playerKey.isEmpty()) {
         placeholders.put("%zaminshop-setting-key%", playerKey);
         placeholders.put("%setting-key%", playerKey);
      }

      if (session != null && session.getPlayerData() != null && session.getPlayerData().getPreferences() != null) {
         placeholders.putAll(session.getPlayerData().getPreferences().asPlaceholderValues());
      }

      return placeholders;
   }

   private String resolvePlayerMode(MenuSession session, net.zaminmc.zaminshop.gui.menu.model.ZMenuItemDefinition item) {
      if (session == null || session.getPlayerData() == null || session.getPlayerData().getPreferences() == null) {
         return "OFF";
      }

      return session.getPlayerData().getPreferences().getMode(resolvePlayerSettingKey(item));
   }

   static String resolvePlayerSettingKey(net.zaminmc.zaminshop.gui.menu.model.ZMenuItemDefinition item) {
      if (item == null) {
         return "";
      }

      String type = item.getType() == null ? "" : item.getType().trim().toUpperCase(Locale.ROOT);
      if ("CONFIRM".equals(type)) {
         return "confirm-purchases";
      }

      return normalizeKey(item.getStringMetadata("setting-key"));
   }

   private void applyConfiguredMeta(Player player, ItemStack itemStack, ConfigurationSection section, Map<String, String> placeholders) {
      if (itemStack == null || section == null || itemStack.getItemMeta() == null) {
         return;
      }

      ItemMeta meta = itemStack.getItemMeta();
      String configuredName = firstNonBlank(section.getString("display-name"), section.getString("display_name"));
      if (configuredName != null) {
         meta.setDisplayName(resolveConfiguredDisplayName(player, configuredName, placeholders));
      }

      if (section.isList("lore")) {
         List<String> lore = PlaceholderUtils.apply(player, section.getStringList("lore"), placeholders);
         meta.setLore(ChatUtils.fixColors(lore));
      }

      if (section.isList("below-lore") || section.isList("below_lore")) {
         List<String> currentLore = meta.getLore() == null ? new java.util.ArrayList<String>() : new java.util.ArrayList<String>(meta.getLore());
         List<String> belowLore = PlaceholderUtils.apply(player, firstLoreList(section), placeholders);
         currentLore.addAll(ChatUtils.fixColors(belowLore));
         meta.setLore(currentLore);
      }

      itemStack.setItemMeta(meta);
   }

   private List<String> firstLoreList(ConfigurationSection section) {
      if (section.isList("below-lore")) {
         return section.getStringList("below-lore");
      }
      return section.getStringList("below_lore");
   }

   private static String firstNonBlank(String... values) {
      for(String value : values) {
         if (value != null && !value.trim().isEmpty()) {
            return value;
         }
      }

      return null;
   }

   private static String normalizeKey(String key) {
      return key == null ? "" : key.trim().toLowerCase(Locale.ROOT).replace('_', '-');
   }

   private static String resolveConfiguredDisplayName(Player player, String configuredName, Map<String, String> placeholders) {
      String resolved = ChatUtils.fixColors(PlaceholderUtils.apply(player, configuredName, placeholders));
      String plain = resolved == null ? null : org.bukkit.ChatColor.stripColor(resolved);
      if (resolved == null || resolved.isEmpty() || plain == null || plain.trim().isEmpty()) {
         return " ";
      }
      return resolved;
   }

   private String resolveMaterialDirective(ItemStack itemStack) {
      if (itemStack == null) {
         return "";
      }

      if (this.plugin != null && this.plugin.getItemManager() != null) {
         String described = this.plugin.getItemManager().describeMaterial(itemStack);
         if (described != null && !described.trim().isEmpty()) {
            return described;
         }
      }

      Material material = itemStack.getType();
      if (material == null) {
         return "AIR";
      }

      String described = MaterialNameResolver.describeModernMaterial(material, itemStack.getDurability());
      return described == null || described.trim().isEmpty() ? material.name() : described;
   }

   private String resolveExactMaterialId(ItemStack itemStack) {
      Material material = itemStack == null ? null : itemStack.getType();
      return material == null ? "AIR" : material.name();
   }
}
