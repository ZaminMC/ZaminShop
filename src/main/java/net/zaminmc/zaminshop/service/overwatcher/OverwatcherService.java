package net.zaminmc.zaminshop.service.overwatcher;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.config.Settings;
import net.zaminmc.zaminshop.feature.shop.Shop;
import net.zaminmc.zaminshop.feature.shop.ShopManager;
import net.zaminmc.zaminshop.feature.shop.item.ShopItem;
import net.zaminmc.zaminshop.feature.shop.item.ShopItemType;
import net.zaminmc.zaminshop.security.permission.PermissionManager;
import net.zaminmc.zaminshop.service.currency.CurrencyResolutionService;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

/**
 * Audits loaded shops for unsafe direct and crafting-based price relationships.
 */
public class OverwatcherService {
   private final ZaminShopPlugin main;
   private final File storageFile;
   private final CraftingArbitrageAnalyzer craftingArbitrageAnalyzer;
   private final DirectSellArbitrageAnalyzer directSellArbitrageAnalyzer;
   private final CurrencyResolutionService currencyResolver;
   private final Set<String> confirmedFingerprints = new LinkedHashSet<>();
   private final Map<String, OverwatcherFinding> findingsById = new LinkedHashMap<>();
   private final Map<String, OverwatcherFinding> activeCriticalByItem = new LinkedHashMap<>();

   /**
    * Creates the Overwatcher service and restores confirmed fingerprints.
    *
    * @param main active plugin instance
    */
   public OverwatcherService(ZaminShopPlugin main) {
      this(main, new CraftingArbitrageAnalyzer(), new DirectSellArbitrageAnalyzer());
   }

   OverwatcherService(ZaminShopPlugin main, CraftingArbitrageAnalyzer craftingArbitrageAnalyzer, DirectSellArbitrageAnalyzer directSellArbitrageAnalyzer) {
      this.main = main;
      this.storageFile = new File(main.getDataFolder(), "overwatcher-confirmations.yml");
      this.craftingArbitrageAnalyzer = craftingArbitrageAnalyzer;
      this.directSellArbitrageAnalyzer = directSellArbitrageAnalyzer;
      this.currencyResolver = new CurrencyResolutionService(main);
      this.loadConfirmations();
   }

   /**
    * Rebuilds findings from the currently active shops.
    *
    * @param shopManager loaded shop registry
    */
   public void analyze(ShopManager shopManager) {
      this.findingsById.clear();
      this.activeCriticalByItem.clear();
      if (!Settings.overwatcherEnabled) {
         return;
      }

      for(Shop shop : shopManager.shops) {
         for(ShopItem item : shop.getShopItems()) {
            this.inspectItem(item);
         }
      }

      this.inspectCrossShopConversions(shopManager.shops);
      this.inspectDirectSellArbitrage(shopManager.shops);
      this.inspectCommercePlatform();

      if (!this.findingsById.isEmpty() && Settings.overwatcherNotifyAdmins) {
            String summary = this.main.getLanguageManager() == null
               ? "ZaminShop detected " + this.findingsById.size() + " unsafe price configuration(s). Use /zaminshop dump."
               : net.zaminmc.zaminshop.util.ChatUtils.fixColors(this.main.getLanguageManager().get("MSG.OVERWATCHER.NOTIFY.ADMINS", "%count%", String.valueOf(this.findingsById.size())));
            for(Player player : Bukkit.getOnlinePlayers()) {
               if (PermissionManager.hasPermission(player, "zaminshop.admin.*")) {
                  player.sendMessage(summary);
               }
            }
      }
   }

   /** @return immutable view of active unconfirmed findings */
   public Collection<OverwatcherFinding> getFindings() {
      return Collections.unmodifiableCollection(this.findingsById.values());
   }

   /**
    * Confirms a finding and immediately unblocks every listing tied to it.
    *
    * @param findingId case-insensitive finding ID
    * @return whether an active finding was confirmed
    */
   public boolean confirm(String findingId) {
      if (findingId == null) {
         return false;
      }
      OverwatcherFinding finding = this.findingsById.remove(findingId.trim().toUpperCase(Locale.ROOT));
      if (finding == null) {
         return false;
      }

      this.confirmedFingerprints.add(finding.getFingerprint());
      this.activeCriticalByItem.values().removeIf(activeFinding -> activeFinding == finding);
      this.saveConfirmations();
      return true;
   }

   /**
    * Clears persisted confirmations. Findings are rebuilt on the next analysis.
    */
   public void reset() {
      this.confirmedFingerprints.clear();
      this.saveConfirmations();
   }

   /** @return whether any item in the shop is blocked by a critical finding */
   public boolean isShopBlocked(Shop shop) {
      return this.getFirstShopBlocker(shop) != null;
   }

   /** @return whether the item is blocked by a critical finding */
   public boolean isItemBlocked(ShopItem item) {
      return item != null && Settings.overwatcherEnabled && Settings.overwatcherBlockCriticalShops && this.activeCriticalByItem.containsKey(this.toItemKey(item.getShop().getId(), item.getId()));
   }

   /** @return first critical finding affecting the shop, or {@code null} */
   public OverwatcherFinding getFirstShopBlocker(Shop shop) {
      if (shop == null || !Settings.overwatcherEnabled || !Settings.overwatcherBlockCriticalShops) {
         return null;
      }

      for(ShopItem item : shop.getShopItems()) {
         OverwatcherFinding finding = this.getItemBlocker(item);
         if (finding != null) {
            return finding;
         }
      }

      return null;
   }

   /** @return critical finding affecting the item, or {@code null} */
   public OverwatcherFinding getItemBlocker(ShopItem item) {
      return item == null ? null : this.activeCriticalByItem.get(this.toItemKey(item.getShop().getId(), item.getId()));
   }

   private void inspectItem(ShopItem item) {
      if (item == null || item.getShop() == null || item.getType() != ShopItemType.ITEM) {
         return;
      }

      String material = item.getItem() == null ? "unknown" : item.getItem().getType().name();
      if (this.main.getEconomyManager() == null) {
         this.inspectItemPricePair(item, material, item.getBuyPrice(), item.getSellPrice(), "");
         return;
      }
      for(CurrencyResolutionService.ResolvedCurrency currency : this.currencyResolver.resolveAvailable(item, ShopManager.ShopAction.BUY)) {
         String providerId = currency.getProviderId();
         this.inspectItemPricePair(item, material, item.getBuyPrice(providerId), item.getSellPrice(providerId), providerId);
      }
   }

   private void inspectItemPricePair(ShopItem item, String material, double buyPrice, double sellPrice, String providerId) {
      if (buyPrice <= 0.0D || sellPrice <= 0.0D) {
         return;
      }
      if (sellPrice > buyPrice && !Settings.overwatcherAllowSellHigherThanBuy) {
         this.registerFinding(item, material, buyPrice, sellPrice, "sell-above-buy", OverwatcherLevel.CRITICAL, "sell price is higher than buy price", providerId);
         return;
      }
      double ratio = sellPrice / buyPrice;
      if (ratio > Settings.overwatcherMaxSellBuyRatio) {
         this.registerFinding(item, material, buyPrice, sellPrice, "high-sell-ratio", OverwatcherLevel.WARNING, "sell price is " + String.format(Locale.ROOT, "%.2f", ratio * 100.0D) + "% of buy price", providerId);
      }
   }

   private void inspectCrossShopConversions(Collection<Shop> shops) {
      CurrencyResolutionService resolver = this.main.getEconomyManager() == null ? null : this.currencyResolver;
      for(CraftingArbitrageAnalyzer.CraftingArbitrageOpportunity opportunity : this.craftingArbitrageAnalyzer.analyze(shops, resolver)) {
         ShopItem sourceItem = opportunity.getSourceItem();
         ShopItem sellTarget = opportunity.getSellTarget();
         String sourceMaterial = sourceItem.getItem() == null ? "unknown" : sourceItem.getItem().getType().name();
         OverwatcherFinding finding = this.registerFinding(
            sourceItem,
            sourceMaterial,
            opportunity.getSourceCost(),
            opportunity.getCraftedRevenue(),
            "crafting-arbitrage",
            OverwatcherLevel.CRITICAL,
            opportunity.describeReason(),
            opportunity.getProviderId()
         );
         this.blockRelatedCriticalItem(sellTarget, finding);
      }
   }

   private void inspectDirectSellArbitrage(Collection<Shop> shops) {
      CurrencyResolutionService resolver = this.main.getEconomyManager() == null ? null : this.currencyResolver;
      for(DirectSellArbitrageAnalyzer.DirectSellArbitrageOpportunity opportunity : this.directSellArbitrageAnalyzer.analyze(shops, resolver)) {
         ShopItem sourceItem = opportunity.getSourceItem();
         ShopItem sellTarget = opportunity.getSellTarget();
         String material = sourceItem.getItem() == null ? "unknown" : sourceItem.getItem().getType().name();
         OverwatcherFinding finding = this.registerFinding(
            sourceItem,
            material,
            opportunity.getSourceCost(),
            opportunity.getSellRevenue(),
            "cross-shop-sell-arbitrage",
            OverwatcherLevel.CRITICAL,
            opportunity.describeReason(),
            opportunity.getProviderId()
         );
         this.blockRelatedCriticalItem(sellTarget, finding);
      }
   }

   private void inspectCommercePlatform() {
   }

   private OverwatcherFinding registerFinding(ShopItem item, String material, double buyPrice, double sellPrice, String rule, OverwatcherLevel level, String reason) {
      return this.registerFinding(item, material, buyPrice, sellPrice, rule, level, reason, "");
   }

   private OverwatcherFinding registerFinding(ShopItem item, String material, double buyPrice, double sellPrice, String rule, OverwatcherLevel level, String reason, String providerId) {
      if (level == null) {
         return null;
      }

      String shopId = item.getShop().getId();
      String itemId = item.getId();
      String fingerprint = shopId + "|" + itemId + "|" + rule + "|" + providerId + "|" + buyPrice + "|" + sellPrice + "|" + material;
      if (this.confirmedFingerprints.contains(fingerprint)) {
         return null;
      }

      String findingId = UUID.nameUUIDFromBytes(fingerprint.getBytes(StandardCharsets.UTF_8)).toString().substring(0, 8).toUpperCase();
      OverwatcherFinding finding = new OverwatcherFinding(findingId, fingerprint, level, rule, shopId, itemId, material, buyPrice, sellPrice, reason, item, providerId);
      this.findingsById.put(findingId, finding);
      if (level == OverwatcherLevel.CRITICAL) {
         this.activeCriticalByItem.putIfAbsent(this.toItemKey(shopId, itemId), finding);
      }

      return finding;
   }

   private OverwatcherFinding registerCommerceFinding(String rule, OverwatcherLevel level, String material, String reason) {
      String fingerprint = "commerce-platform|global|" + rule + "|" + material + "|" + reason;
      if (this.confirmedFingerprints.contains(fingerprint)) {
         return null;
      }
      String findingId = UUID.nameUUIDFromBytes(fingerprint.getBytes(StandardCharsets.UTF_8)).toString().substring(0, 8).toUpperCase();
      OverwatcherFinding finding = new OverwatcherFinding(
         findingId,
         fingerprint,
         level,
         rule,
         "commerce-platform",
         "global",
         material,
         0.0D,
         0.0D,
         reason,
         null,
         ""
      );
      this.findingsById.put(findingId, finding);
      return finding;
   }

   private void blockRelatedCriticalItem(ShopItem item, OverwatcherFinding finding) {
      if (finding == null || item == null || item.getShop() == null || finding.getLevel() != OverwatcherLevel.CRITICAL) {
         return;
      }

      // Once a profitable conversion path is confirmed, blocking only the source
      // listing still leaves a resale hole if the target sell listing remains open.
      this.activeCriticalByItem.putIfAbsent(this.toItemKey(item.getShop().getId(), item.getId()), finding);
   }

   private String toItemKey(String shopId, String itemId) {
      return shopId.toLowerCase() + ":" + itemId.toLowerCase();
   }

   private void loadConfirmations() {
      this.confirmedFingerprints.clear();
      if (!this.storageFile.exists()) {
         return;
      }

      YamlConfiguration config = YamlConfiguration.loadConfiguration(this.storageFile);
      this.confirmedFingerprints.addAll(config.getStringList("confirmed"));
   }

   private void saveConfirmations() {
      YamlConfiguration config = new YamlConfiguration();
      config.set("confirmed", new ArrayList<>(this.confirmedFingerprints));

      try {
         config.save(this.storageFile);
      } catch (IOException exception) {
         this.main.getLogger().log(java.util.logging.Level.SEVERE, "Failed to save price safety confirmations.", exception);
      }
   }
}
