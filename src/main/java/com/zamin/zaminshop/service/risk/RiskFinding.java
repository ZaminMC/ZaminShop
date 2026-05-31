package com.zamin.zaminshop.service.risk;

import com.zamin.zaminshop.feature.shop.item.ShopItem;

public class RiskFinding {
   private final String riskId;
   private final String fingerprint;
   private final RiskLevel level;
   private final String rule;
   private final String shopId;
   private final String itemId;
   private final String material;
   private final double buyPrice;
   private final double sellPrice;
   private final String reason;
   private final ShopItem shopItem;

   public RiskFinding(String riskId, String fingerprint, RiskLevel level, String rule, String shopId, String itemId, String material, double buyPrice, double sellPrice, String reason, ShopItem shopItem) {
      this.riskId = riskId;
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
   }

   public String getRiskId() {
      return this.riskId;
   }

   public String getFingerprint() {
      return this.fingerprint;
   }

   public RiskLevel getLevel() {
      return this.level;
   }

   public String getRule() {
      return this.rule;
   }

   public String getShopId() {
      return this.shopId;
   }

   public String getItemId() {
      return this.itemId;
   }

   public String getMaterial() {
      return this.material;
   }

   public double getBuyPrice() {
      return this.buyPrice;
   }

   public double getSellPrice() {
      return this.sellPrice;
   }

   public String getReason() {
      return this.reason;
   }

   public ShopItem getShopItem() {
      return this.shopItem;
   }
}
