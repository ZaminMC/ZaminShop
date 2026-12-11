package net.zaminmc.zaminshop.gui.menu;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.config.Settings;
import net.zaminmc.zaminshop.feature.shop.ShopManager;
import net.zaminmc.zaminshop.feature.shop.item.ShopItem;
import net.zaminmc.zaminshop.hook.economy.EconomyProvider;
import net.zaminmc.zaminshop.inventory.ConfiguredMenuInventoryHolder;
import net.zaminmc.zaminshop.service.currency.CurrencyResolutionService;
import net.zaminmc.zaminshop.service.currency.CurrencySelectionTemplate;
import net.zaminmc.zaminshop.service.player.PlayerData;
import net.zaminmc.zaminshop.util.ChatUtils;
import net.zaminmc.zaminshop.util.ItemUtils;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

/**
 * Displays only providers that can complete the pending buy or sell action.
 */
public final class CurrencySelectionMenu extends MenuSession {
   private final ShopItem shopItem;
   private final ShopManager.ShopAction action;
   private final int amount;
   private final Map<Integer, String> providersBySlot = new LinkedHashMap<Integer, String>();

   public CurrencySelectionMenu(Player player, PlayerData playerData, ShopItem shopItem, ShopManager.ShopAction action, int amount, MenuSession source, List<CurrencyResolutionService.ResolvedCurrency> currencies) {
      super(player, playerData, MenuType.CURRENCY_SELECTION, shopItem.getShop());
      this.shopItem = shopItem;
      this.action = action;
      this.amount = Math.max(1, amount);
      this.setMenuId("currency-selection");
      this.setPreviousRuntimeSession(source);
      this.createInventory(currencies);
   }

   public ShopItem getShopItem() { return this.shopItem; }
   public ShopManager.ShopAction getAction() { return this.action; }
   public int getAmount() { return this.amount; }
   public String getProviderId(int slot) { return this.providersBySlot.get(slot); }

   private void createInventory(List<CurrencyResolutionService.ResolvedCurrency> currencies) {
      CurrencySelectionTemplate template = ZaminShopPlugin.getInstance().getCurrencySelectionTemplate();
      int rows = template == null ? 3 : template.getRows();
      String title = ChatUtils.fixColors(template == null ? "&8Choose Currency" : template.getTitle());
      Inventory menu = new ConfiguredMenuInventoryHolder(rows * 9, title).getInventory();
      List<Integer> slots = template == null ? java.util.Arrays.asList(11, 13, 15) : template.getSlots();
      this.renderFiller(menu, template == null ? null : template.getFiller());
      int index = 0;
      for(CurrencyResolutionService.ResolvedCurrency currency : currencies) {
         int slot = index < slots.size() ? slots.get(index) : index;
         if (slot < 0 || slot >= menu.getSize()) {
            ++index;
            continue;
         }
         menu.setItem(slot, this.renderProvider(currency));
         this.providersBySlot.put(slot, currency.getProviderId());
         this.registerAction(slot, "currency:" + currency.getProviderId());
         ++index;
      }
      this.setInventory(menu);
      if (template != null && !template.getOpenSound().trim().isEmpty()) {
         ZaminShopPlugin.getInstance().getSoundManager().playConfiguredSound(player, template.getOpenSound());
      }
   }

   private ItemStack renderProvider(CurrencyResolutionService.ResolvedCurrency currency) {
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
      String formattedBalance = economy.getCurrencyPrefix() + economy.getBalance(this.player) + economy.getCurrencySuffix();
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
         for(String line : lore) {
            colored.add(ChatUtils.fixColors(this.replaceCurrencyPlaceholders(providerStyle, line, currency, displayName, formattedBalance)));
         }
         meta.setLore(colored);
         item.setItemMeta(meta);
      }
      return item;
   }

   private void renderFiller(Inventory inventory, CurrencySelectionTemplate.FillerStyle filler) {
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
      for(int slot = 0; slot < inventory.getSize(); ++slot) {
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
      for(String line : lines) {
         result.add(ChatUtils.fixColors(line));
      }
      return result;
   }
}
