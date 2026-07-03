package com.zamin.zaminshop.service.player;

import com.zamin.zaminshop.config.Settings;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Stores player-owned GUI preferences that should survive reconnects and restarts.
 *
 * <p>The preferences are intentionally small and serializable because they are
 * persisted alongside the rest of the player profile in the configured database
 * backend.</p>
 */
public class PlayerPreferences {
   private boolean confirmPurchases;
   private boolean returnToShop;

   public PlayerPreferences() {
      this(false, true);
   }

   public PlayerPreferences(boolean confirmPurchases, boolean returnToShop) {
      this.confirmPurchases = confirmPurchases;
      this.returnToShop = returnToShop;
   }

   public static PlayerPreferences createDefaults() {
      return new PlayerPreferences(Settings.playerSettingDefaultConfirmPurchases, Settings.playerSettingDefaultReturnToShop);
   }

   public static PlayerPreferences fromStorage(PlayerPreferences storedPreferences) {
      PlayerPreferences defaults = createDefaults();
      if (storedPreferences == null) {
         return defaults;
      }

      return new PlayerPreferences(
         storedPreferences.confirmPurchases,
         storedPreferences.returnToShop
      );
   }

   public boolean isConfirmPurchases() {
      return this.confirmPurchases;
   }

   public void setConfirmPurchases(boolean confirmPurchases) {
      this.confirmPurchases = confirmPurchases;
   }

   public boolean isReturnToShop() {
      return this.returnToShop;
   }

   public void setReturnToShop(boolean returnToShop) {
      this.returnToShop = returnToShop;
   }

   public String getMode(String key) {
      return this.getBoolean(key) ? "ON" : "OFF";
   }

   public boolean toggle(String key) {
      boolean nextValue = !this.getBoolean(key);
      this.setBoolean(key, nextValue);
      return nextValue;
   }

   public boolean getBoolean(String key) {
      String normalized = normalizeKey(key);
      if ("confirm-purchases".equals(normalized)) {
         return this.confirmPurchases;
      }

      if ("return-to-shop".equals(normalized)) {
         return this.returnToShop;
      }

      return false;
   }

   public void setBoolean(String key, boolean value) {
      String normalized = normalizeKey(key);
      if ("confirm-purchases".equals(normalized)) {
         this.confirmPurchases = value;
      } else if ("return-to-shop".equals(normalized)) {
         this.returnToShop = value;
      }
   }

   public Map<String, String> asPlaceholderValues() {
      Map<String, String> values = new LinkedHashMap<>();
      values.put("%zaminshop_confirm_purchases%", this.confirmPurchases ? "ON" : "OFF");
      values.put("%zaminshop_return_to_shop%", this.returnToShop ? "ON" : "OFF");
      return values;
   }

   private static String normalizeKey(String key) {
      return key == null ? "" : key.trim().toLowerCase(java.util.Locale.ROOT).replace('_', '-');
   }
}
