package net.zaminmc.zaminshop.service.overwatcher;

import net.zaminmc.zaminshop.feature.shop.item.ShopItem;

/**
 * Immutable description of one unconfirmed economy-safety finding.
 */
public class OverwatcherFinding {
   private final String findingId;
   private final String fingerprint;
   private final OverwatcherLevel level;
   private final String rule;
   private final String shopId;
   private final String itemId;
   private final String material;
   private final double buyPrice;
   private final double sellPrice;
   private final String reason;
   private final String providerId;
   private final ShopItem shopItem;

   /**
    * Creates a finding produced by an Overwatcher rule.
    */
   public OverwatcherFinding(String findingId, String fingerprint, OverwatcherLevel level, String rule, String shopId, String itemId, String material, double buyPrice, double sellPrice, String reason, ShopItem shopItem) {
      this(findingId, fingerprint, level, rule, shopId, itemId, material, buyPrice, sellPrice, reason, shopItem, "");
   }

   public OverwatcherFinding(String findingId, String fingerprint, OverwatcherLevel level, String rule, String shopId, String itemId, String material, double buyPrice, double sellPrice, String reason, ShopItem shopItem, String providerId) {
      this.findingId = findingId;
      this.fingerprint = fingerprint;
      this.level = level;
      this.rule = rule;
      this.shopId = shopId;
      this.itemId = itemId;
      this.material = material;
      this.buyPrice = buyPrice;
      this.sellPrice = sellPrice;
      this.reason = reason;
      this.shopItem = shopItem;
      this.providerId = providerId == null ? "" : providerId;
   }

   /** @return stable short ID used by review commands */
   public String getFindingId() {
      return this.findingId;
   }

   /** @return fingerprint persisted when the finding is confirmed */
   public String getFingerprint() {
      return this.fingerprint;
   }

   /** @return finding severity */
   public OverwatcherLevel getLevel() {
      return this.level;
   }

   /** @return rule identifier that produced the finding */
   public String getRule() {
      return this.rule;
   }

   /** @return owning shop ID */
   public String getShopId() {
      return this.shopId;
   }

   /** @return owning item ID */
   public String getItemId() {
      return this.itemId;
   }

   /** @return resolved material name */
   public String getMaterial() {
      return this.material;
   }

   /** @return relevant buy price */
   public double getBuyPrice() {
      return this.buyPrice;
   }

   /** @return relevant sell price or conversion revenue */
   public double getSellPrice() {
      return this.sellPrice;
   }

   /** @return human-readable explanation */
   public String getReason() {
      return this.reason;
   }

   /** @return source shop item, when one is available */
   public ShopItem getShopItem() {
      return this.shopItem;
   }

   public String getProviderId() {
      return this.providerId;
   }
}
