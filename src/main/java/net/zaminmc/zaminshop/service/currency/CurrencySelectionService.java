package net.zaminmc.zaminshop.service.currency;

import java.util.ArrayList;
import java.util.List;
import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.config.Settings;
import net.zaminmc.zaminshop.feature.shop.ShopManager;
import net.zaminmc.zaminshop.feature.shop.item.ShopItem;
import net.zaminmc.zaminshop.hook.economy.EconomyProvider;
import net.zaminmc.zaminshop.service.player.PlayerData;
import net.zaminmc.zaminshop.util.ChatUtils;
import net.zaminmc.zaminshop.util.InventoryUtils;
import net.zaminmc.zaminshop.util.ItemUtils;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

/**
 * Keeps short-lived provider choices between GUI stages without coupling
 * transaction code to inventory rendering. The selection GUI is one of the
 * remaining ZaminShop-built inventories (it cannot be expressed as a static
 * engine config because its buttons depend on the available providers).
 */
public final class CurrencySelectionService {
   private final ZaminShopPlugin plugin;
   private final CurrencyResolutionService resolver;
   private final Map<UUID, Selection> selections = new ConcurrentHashMap<UUID, Selection>();

   public CurrencySelectionService(ZaminShopPlugin plugin) {
      this.plugin = plugin;
      this.resolver = new CurrencyResolutionService(plugin);
   }

   public boolean shouldSelect(Player player, ShopItem item, ShopManager.ShopAction action) {
      if (!Settings.currencySelectionEnabled || item == null
            || item.getCurrencyProviderId() != null && !item.getCurrencyProviderId().isEmpty()) {
         return false;
      }
      List<CurrencyResolutionService.ResolvedCurrency> available = this.resolver.resolveAvailable(item, action);
      if (available.size() <= 1) {
         return false;
      }
      Selection current = this.selections.get(player.getUniqueId());
      return current == null || !current.matches(item, action) || this.resolver.resolve(item, action, current.providerId) == null;
   }

   public boolean canTransact(Player player, ShopItem item, ShopManager.ShopAction action) {
      return this.resolver.resolve(item, action, this.getSelectedProvider(player, item, action)) != null;
   }

   /**
    * Opens the currency selection GUI for the pending transaction.
    *
    * @param sourceMenuId serialized target of the menu the selection was opened
    *        from; recorded as the player's open menu
    * @return true when the GUI was opened
    */
   public boolean open(Player player, PlayerData playerData, ShopItem item, ShopManager.ShopAction action, int amount, String sourceMenuId) {
      List<CurrencyResolutionService.ResolvedCurrency> available = this.resolver.resolveAvailable(item, action);
      if (available.size() <= 1 || playerData == null) {
         return false;
      }

      CurrencySelectionTemplate template = ZaminShopPlugin.getInstance().getCurrencySelectionTemplate();
      int rows = template == null ? 3 : Math.max(1, template.getRows());
      String title = ChatUtils.fixColors(template == null ? "&8Choose Currency" : template.getTitle());
      CurrencySelectionHolder holder = new CurrencySelectionHolder(rows * 9, title, item, action, amount);

      List<Integer> slots = template == null ? java.util.Arrays.asList(11, 13, 15) : template.getSlots();
      this.renderFiller(holder.getInventory(), template == null ? null : template.getFiller());
      int index = 0;
      for (CurrencyResolutionService.ResolvedCurrency currency : available) {
         int slot = index < slots.size() ? slots.get(index) : index;
         if (slot < 0 || slot >= holder.getSize()) {
            ++index;
            continue;
         }
         holder.getInventory().setItem(slot, this.renderProvider(player, currency));
         holder.putProvider(slot, currency.getProviderId());
         ++index;
      }

      if (template != null && !template.getOpenSound().trim().isEmpty()) {
         ZaminShopPlugin.getInstance().getSoundManager().playConfiguredSound(player, template.getOpenSound());
      }

      if (this.plugin.getGuiOwnedItemService() != null) {
         this.plugin.getGuiOwnedItemService().markInventory(holder.getInventory());
      }
      InventoryUtils.openInventory(player, playerData, holder.getInventory(), sourceMenuId == null || sourceMenuId.trim().isEmpty() ? ShopManager.CURRENCY_SELECTION_MENU_ID : sourceMenuId);
      return true;
   }

   public void select(Player player, ShopItem item, ShopManager.ShopAction action, String providerId) {
      this.selections.put(player.getUniqueId(), new Selection(item, action, providerId));
   }

   public String getSelectedProvider(Player player, ShopItem item, ShopManager.ShopAction action) {
      if (player == null) {
         return null;
      }
      Selection selection = this.selections.get(player.getUniqueId());
      return selection != null && selection.matches(item, action) ? selection.providerId : null;
   }

   public void transactionFinished(Player player) {
      if (player != null && !Settings.currencySelectionRememberLastProvider) {
         this.selections.remove(player.getUniqueId());
      }
   }

   public void clear(Player player) {
      if (player != null) {
         this.selections.remove(player.getUniqueId());
      }
   }

   public void clearAll() {
      this.selections.clear();
   }

   private ItemStack renderProvider(Player player, CurrencyResolutionService.ResolvedCurrency currency) {
      CurrencySelectionTemplate template = ZaminShopPlugin.getInstance().getCurrencySelectionTemplate();
      CurrencySelectionTemplate.ProviderStyle providerStyle = template == null ? CurrencySelectionTemplate.ProviderStyle.DEFAULT : template.getProviderStyle(currency.getProviderId());
      String materialName = providerStyle.getIconMaterial();
      ItemStack item;
      try {
         item = ItemUtils.loadSimpleItemStack(materialName);
      } catch (RuntimeException exception) {
         item = new ItemStack(Material.GOLD_INGOT);
      }
      EconomyProvider economy = currency.getProvider();
      String displayName = providerStyle.getDisplayName().trim().isEmpty() ? currency.getProviderId() : providerStyle.getDisplayName();
      String formattedBalance = economy.getCurrencyPrefix() + economy.getBalance(player) + economy.getCurrencySuffix();
      List<String> lore = new ArrayList<String>(providerStyle.getIconLore());
      if (lore.isEmpty() && !providerStyle.getDescription().isEmpty()) {
         lore.addAll(providerStyle.getDescription());
         lore.add("");
         lore.add("&7Balance: &f%currency_balance%");
      }
      ItemMeta meta = item.getItemMeta();
      if (meta != null) {
         meta.setDisplayName(ChatUtils.fixColors(this.replaceCurrencyPlaceholders(providerStyle, providerStyle.getIconDisplayName(), currency, displayName, formattedBalance)));
         List<String> colored = new ArrayList<String>();
         for (String line : lore) {
            colored.add(ChatUtils.fixColors(this.replaceCurrencyPlaceholders(providerStyle, line, currency, displayName, formattedBalance)));
         }
         meta.setLore(colored);
         item.setItemMeta(meta);
      }
      return item;
   }

   private void renderFiller(org.bukkit.inventory.Inventory inventory, CurrencySelectionTemplate.FillerStyle filler) {
      if (filler == null) {
         return;
      }
      ItemStack item;
      try {
         item = ItemUtils.loadSimpleItemStack(filler.getMaterial());
      } catch (RuntimeException exception) {
         return;
      }
      ItemMeta meta = item.getItemMeta();
      if (meta != null) {
         meta.setDisplayName(ChatUtils.fixColors(filler.getDisplayName()));
         meta.setLore(color(filler.getLore()));
         item.setItemMeta(meta);
      }
      for (int slot = 0; slot < inventory.getSize(); ++slot) {
         inventory.setItem(slot, item);
      }
   }

   private String replaceCurrencyPlaceholders(CurrencySelectionTemplate.ProviderStyle providerStyle, String value, CurrencyResolutionService.ResolvedCurrency currency, String displayName, String balance) {
      String description = providerStyle == null ? "" : String.join(" ", providerStyle.getDescription());
      String icon = providerStyle == null ? "" : providerStyle.getIconMaterial();
      return value
         .replace("%currency_id%", currency.getProviderId())
         .replace("%currency_name%", displayName)
         .replace("%currency_balance%", balance)
         .replace("%currency_icon%", icon)
         .replace("%currency_description%", description);
   }

   private static List<String> color(List<String> lines) {
      List<String> result = new ArrayList<String>();
      for (String line : lines) {
         result.add(ChatUtils.fixColors(line));
      }
      return result;
   }

   private static final class Selection {
      private final String shopId;
      private final String itemId;
      private final ShopManager.ShopAction action;
      private final String providerId;

      private Selection(ShopItem item, ShopManager.ShopAction action, String providerId) {
         this.shopId = item.getShop().getId();
         this.itemId = item.getId();
         this.action = action;
         this.providerId = providerId;
      }

      private boolean matches(ShopItem item, ShopManager.ShopAction requestedAction) {
         return item != null && item.getShop() != null && requestedAction == this.action
            && this.shopId.equalsIgnoreCase(item.getShop().getId())
            && this.itemId.equalsIgnoreCase(item.getId());
      }
   }
}
