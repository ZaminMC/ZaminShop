package net.zaminmc.zaminshop.service.player;

import net.zaminmc.zaminshop.config.Settings;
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
   private boolean confirmSells;
   private boolean returnToShop;

   public PlayerPreferences() {
      this(Settings.playerSettingDefaultConfirmPurchases, false, Settings.playerSettingDefaultReturnToShop);
   }

   public PlayerPreferences(boolean confirmPurchases, boolean confirmSells, boolean returnToShop) {
      this.confirmPurchases = confirmPurchases;
      this.confirmSells = confirmSells;
      this.returnToShop = returnToShop;
   }

   public static PlayerPreferences createDefaults() {
      return new PlayerPreferences();
   }

   public static PlayerPreferences fromStorage(PlayerPreferences storedPreferences) {
      PlayerPreferences defaults = createDefaults();
      if (storedPreferences == null) {
         return defaults;
      }

      return new PlayerPreferences(
         storedPreferences.confirmPurchases,
         storedPreferences.confirmSells,
         storedPreferences.returnToShop
      );
   }

   public boolean isConfirmPurchases() {
      return this.confirmPurchases;
   }

   public void setConfirmPurchases(boolean confirmPurchases) {
      this.confirmPurchases = confirmPurchases;
   }

   public boolean isConfirmSells() {
      return this.confirmSells;
   }

   public void setConfirmSells(boolean confirmSells) {
      this.confirmSells = confirmSells;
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

      if ("confirm-sells".equals(normalized)) {
         return this.confirmSells;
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
      } else if ("confirm-sells".equals(normalized)) {
         this.confirmSells = value;
      } else if ("return-to-shop".equals(normalized)) {
         this.returnToShop = value;
      }
   }

   public Map<String, String> asPlaceholderValues() {
      Map<String, String> values = new LinkedHashMap<>();
      values.put("%zaminshop_confirm_purchases%", this.confirmPurchases ? "ON" : "OFF");
      values.put("%zaminshop_confirm_sells%", this.confirmSells ? "ON" : "OFF");
      values.put("%zaminshop_return_to_shop%", this.returnToShop ? "ON" : "OFF");
      return values;
   }

   private static String normalizeKey(String key) {
      return key == null ? "" : key.trim().toLowerCase(java.util.Locale.ROOT).replace('_', '-');
   }
}
