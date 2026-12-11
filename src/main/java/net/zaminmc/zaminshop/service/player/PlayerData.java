package net.zaminmc.zaminshop.service.player;

import java.util.UUID;
import net.zaminmc.zaminshop.gui.menu.MenuSession;
import net.zaminmc.zaminshop.service.modifier.command.CommandPriceModifiers;

public class PlayerData {
   private UUID id;
   private String name;
   private final CommandPriceModifiers priceModifiers;
   private final PlayerPreferences preferences;
   private long lastGuiClick;
   private long lastAmountMenuClick;
   private MenuSession openGui;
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

   public MenuSession getOpenMenu() {
      return this.openGui;
   }

   public void setOpenMenu(MenuSession openGui) {
      this.openGui = openGui;
   }

   public boolean hasOpenMenu() {
      return this.openGui != null;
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
      if (this.openGui != null) {
         this.openGui.releaseRuntimeState();
      }

      this.openGui = null;
      this.bypassShopAccessForCurrentMenu = false;
   }
}


