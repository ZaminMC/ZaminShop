package com.zamin.zaminshop.service.risk;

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
import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.config.Lang;
import com.zamin.zaminshop.config.Settings;
import com.zamin.zaminshop.feature.shop.Shop;
import com.zamin.zaminshop.feature.shop.ShopManager;
import com.zamin.zaminshop.feature.shop.item.ShopItem;
import com.zamin.zaminshop.feature.shop.item.ShopItemType;
import com.zamin.zaminshop.util.ChatUtils;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

public class RiskGuardService {
   private final ZaminShopPlugin main;
   private final File storageFile;
   private final CraftingArbitrageAnalyzer craftingArbitrageAnalyzer;
   private final DirectSellArbitrageAnalyzer directSellArbitrageAnalyzer;
   private final Set<String> confirmedFingerprints = new LinkedHashSet<>();
   private final Map<String, RiskFinding> findingsById = new LinkedHashMap<>();
   private final Map<String, RiskFinding> activeCriticalByItem = new LinkedHashMap<>();

   public RiskGuardService(ZaminShopPlugin main) {
      this(main, new CraftingArbitrageAnalyzer(), new DirectSellArbitrageAnalyzer());
   }

   RiskGuardService(ZaminShopPlugin main, CraftingArbitrageAnalyzer craftingArbitrageAnalyzer, DirectSellArbitrageAnalyzer directSellArbitrageAnalyzer) {
      this.main = main;
      this.storageFile = new File(main.getDataFolder(), "risk-confirmations.yml");
      this.craftingArbitrageAnalyzer = craftingArbitrageAnalyzer;
      this.directSellArbitrageAnalyzer = directSellArbitrageAnalyzer;
      this.loadConfirmations();
   }

   public void analyze(ShopManager shopManager) {
      this.findingsById.clear();
      this.activeCriticalByItem.clear();
      if (!Settings.riskGuardEnabled) {
         return;
      }

      for(Shop shop : shopManager.shops) {
         for(ShopItem item : shop.getShopItems()) {
            this.inspectItem(item);
         }
      }

      this.inspectCrossShopConversions(shopManager.shops);
      this.inspectDirectSellArbitrage(shopManager.shops);

      if (!this.findingsById.isEmpty()) {
         for(RiskFinding finding : this.findingsById.values()) {
            this.main.warning(
               Lang.WARN_RISK_FINDING.format(
                  "%riskId%", finding.getRiskId(),
                  "%level%", String.valueOf(finding.getLevel()),
                  "%shop%", finding.getShopId(),
                  "%item%", finding.getItemId(),
                  "%material%", finding.getMaterial(),
                  "%buy%", String.valueOf(finding.getBuyPrice()),
                  "%sell%", String.valueOf(finding.getSellPrice()),
                  "%reason%", finding.getReason()
               )
            );
         }

         if (Settings.riskGuardNotifyAdmins) {
            String summary = this.main.getLanguageManager() == null
               ? "ZaminShop detected " + this.findingsById.size() + " active economy risk issue(s). Use /zaminshop risk list."
               : ChatUtils.fixColors(this.main.getLanguageManager().get("MSG.RISK.NOTIFY.ADMINS", "%count%", String.valueOf(this.findingsById.size())));
            for(Player player : Bukkit.getOnlinePlayers()) {
               if (player.hasPermission("zaminshop.admin")) {
                  player.sendMessage(summary);
               }
            }
         }
      }
   }

   public Collection<RiskFinding> getFindings() {
      return Collections.unmodifiableCollection(this.findingsById.values());
   }

   public boolean confirm(String riskId) {
      RiskFinding finding = this.findingsById.remove(riskId);
      if (finding == null) {
         return false;
      }

      this.confirmedFingerprints.add(finding.getFingerprint());
      this.activeCriticalByItem.remove(this.toItemKey(finding.getShopId(), finding.getItemId()));
      this.saveConfirmations();
      return true;
   }

   public void reset() {
      this.confirmedFingerprints.clear();
      this.saveConfirmations();
   }

   public boolean isShopBlocked(Shop shop) {
      return false;
   }

   public boolean isItemBlocked(ShopItem item) {
      return item != null && Settings.riskGuardEnabled && Settings.riskGuardBlockCriticalShops && this.activeCriticalByItem.containsKey(this.toItemKey(item.getShop().getId(), item.getId()));
   }

   public RiskFinding getFirstShopBlocker(Shop shop) {
      return null;
   }

   public RiskFinding getItemBlocker(ShopItem item) {
      return item == null ? null : this.activeCriticalByItem.get(this.toItemKey(item.getShop().getId(), item.getId()));
   }

   private void inspectItem(ShopItem item) {
      if (item == null || item.getShop() == null || item.getType() != ShopItemType.ITEM) {
         return;
      }

      double buyPrice = item.getBuyPrice();
      double sellPrice = item.getSellPrice();
      String material = item.getItem() == null ? "unknown" : item.getItem().getType().name();
      boolean canBuy = buyPrice > 0.0D;
      boolean canSell = sellPrice > 0.0D;
      if (!canBuy || !canSell) {
         return;
      }

      if (sellPrice > buyPrice && !Settings.riskGuardAllowSellHigherThanBuy) {
         this.registerFinding(item, material, buyPrice, sellPrice, "sell-above-buy", RiskLevel.CRITICAL, "sell price is higher than buy price");
      }

      if (sellPrice <= buyPrice) {
         double ratio = sellPrice / buyPrice;
         if (ratio > Settings.riskGuardMaxSellBuyRatio) {
            this.registerFinding(item, material, buyPrice, sellPrice, "high-sell-ratio", RiskLevel.WARNING, "sell price is " + String.format(Locale.ROOT, "%.2f", ratio * 100.0D) + "% of buy price");
         }
      }
   }

   private void inspectCrossShopConversions(Collection<Shop> shops) {
      for(CraftingArbitrageAnalyzer.CraftingArbitrageOpportunity opportunity : this.craftingArbitrageAnalyzer.analyze(shops)) {
         ShopItem sourceItem = opportunity.getSourceItem();
         ShopItem sellTarget = opportunity.getSellTarget();
         String sourceMaterial = sourceItem.getItem() == null ? "unknown" : sourceItem.getItem().getType().name();
         RiskFinding finding = this.registerFinding(
            sourceItem,
            sourceMaterial,
            sourceItem.getBuyPrice(),
            sellTarget.getSellPrice(),
            "crafting-arbitrage",
            RiskLevel.CRITICAL,
            opportunity.describeReason()
         );
         this.blockRelatedCriticalItem(sellTarget, finding);
      }
   }

   private void inspectDirectSellArbitrage(Collection<Shop> shops) {
      for(DirectSellArbitrageAnalyzer.DirectSellArbitrageOpportunity opportunity : this.directSellArbitrageAnalyzer.analyze(shops)) {
         ShopItem sourceItem = opportunity.getSourceItem();
         ShopItem sellTarget = opportunity.getSellTarget();
         String material = sourceItem.getItem() == null ? "unknown" : sourceItem.getItem().getType().name();
         RiskFinding finding = this.registerFinding(
            sourceItem,
            material,
            opportunity.getSourceCost(),
            opportunity.getSellRevenue(),
            "cross-shop-sell-arbitrage",
            RiskLevel.CRITICAL,
            opportunity.describeReason()
         );
         this.blockRelatedCriticalItem(sellTarget, finding);
      }
   }

   private RiskFinding registerFinding(ShopItem item, String material, double buyPrice, double sellPrice, String rule, RiskLevel level, String reason) {
      if (level == null) {
         return null;
      }

      String shopId = item.getShop().getId();
      String itemId = item.getId();
      String fingerprint = shopId + "|" + itemId + "|" + rule + "|" + buyPrice + "|" + sellPrice + "|" + material;
      if (this.confirmedFingerprints.contains(fingerprint)) {
         return null;
      }

      String riskId = UUID.nameUUIDFromBytes(fingerprint.getBytes(StandardCharsets.UTF_8)).toString().substring(0, 8).toUpperCase();
      RiskFinding finding = new RiskFinding(riskId, fingerprint, level, rule, shopId, itemId, material, buyPrice, sellPrice, reason, item);
      this.findingsById.put(riskId, finding);
      if (level == RiskLevel.CRITICAL) {
         this.activeCriticalByItem.putIfAbsent(this.toItemKey(shopId, itemId), finding);
      }

      return finding;
   }

   private void blockRelatedCriticalItem(ShopItem item, RiskFinding finding) {
      if (finding == null || item == null || item.getShop() == null || finding.getLevel() != RiskLevel.CRITICAL) {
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
         this.main.getLogger().log(java.util.logging.Level.SEVERE, "Failed to save risk confirmations.", exception);
      }
   }
}
