package net.zaminmc.zaminshop.service.player;

import java.util.UUID;
import net.zaminmc.zaminshop.service.modifier.command.CommandPriceModifiers;

public class PlayerData {
   private UUID id;
   private String name;
   private final CommandPriceModifiers priceModifiers;
   private final PlayerPreferences preferences;
   private long lastGuiClick;
   private long lastAmountMenuClick;
   /** Engine menu id currently open ("shop-main", "favorites", "category", ...). */
   private String openMenuId;
   /** Back-chain target of the menu the player came from, e.g. "category:food:1". */
   private String previousMenuTarget;
   private boolean switchingGui;
   private boolean bypassShopAccessForCurrentMenu;

   public PlayerData(UUID id, String name, CommandPriceModifiers priceModifiers) {
      this(id, name, priceModifiers, PlayerPreferences.createDefaults());
   }

   public PlayerData(UUID id, String name, CommandPriceModifiers priceModifiers, PlayerPreferences preferences) {
      this.id = id;
      this.name = name;
      this.priceModifiers = priceModifiers;
      this.preferences = preferences == null ? PlayerPreferences.createDefaults() : PlayerPreferences.fromStorage(preferences);
      this.lastGuiClick = 0L;
      this.lastAmountMenuClick = 0L;
      this.bypassShopAccessForCurrentMenu = false;
   }

   public UUID getId() {
      return this.id;
   }

   public void setId(UUID id) {
      this.id = id;
   }

   public String getName() {
      return this.name;
   }

   public void setName(String name) {
      this.name = name;
   }

   public CommandPriceModifiers getPriceModifiers() {
      return this.priceModifiers;
   }

   public PlayerPreferences getPreferences() {
      return this.preferences;
   }

   public long getLastGuiClick() {
      return this.lastGuiClick;
   }

   public void setLastGuiClick(long lastGuiClick) {
      this.lastGuiClick = lastGuiClick;
   }

   public long getLastAmountMenuClick() {
      return this.lastAmountMenuClick;
   }

   public void setLastAmountMenuClick(long lastAmountMenuClick) {
      this.lastAmountMenuClick = lastAmountMenuClick;
   }

   /** @return the id of the currently open engine menu, or null when none is open */
   public String getOpenMenuId() {
      return this.openMenuId;
   }

   public void setOpenMenuId(String openMenuId) {
      this.openMenuId = openMenuId == null || openMenuId.trim().isEmpty() ? null : openMenuId.trim();
   }

   public boolean hasOpenMenu() {
      return this.openMenuId != null;
   }

   /** @return the serialized back-chain target recorded for the previous menu */
   public String getPreviousMenuTarget() {
      return this.previousMenuTarget;
   }

   public void setPreviousMenuTarget(String previousMenuTarget) {
      this.previousMenuTarget = previousMenuTarget == null || previousMenuTarget.trim().isEmpty() ? null : previousMenuTarget.trim();
   }

   /**
    * Records the back target of the menu about to open: the previously open
    * menu becomes the back target; opening the same target again clears it so
    * navigating back and forth stays stable.
    */
   public void advanceBackTarget(String newTarget) {
      String normalized = newTarget == null || newTarget.trim().isEmpty() ? null : newTarget.trim();
      if (normalized == null) {
         return;
      }

      String current = this.openMenuId == null ? "" : this.openMenuId.trim();
      if (normalized.equals(current)) {
         return;
      }

      this.previousMenuTarget = current.isEmpty() ? null : current;
   }

   public boolean isSwitchingGui() {
      return this.switchingGui;
   }

   public void setSwitchingGui(boolean switchingGui) {
      this.switchingGui = switchingGui;
   }

   public boolean canBypassShopAccessForCurrentMenu() {
      return this.bypassShopAccessForCurrentMenu;
   }

   public void setBypassShopAccessForCurrentMenu(boolean bypassShopAccessForCurrentMenu) {
      this.bypassShopAccessForCurrentMenu = bypassShopAccessForCurrentMenu;
   }

   public void resetOpenMenu() {
      this.openMenuId = null;
      this.bypassShopAccessForCurrentMenu = false;
   }
}
