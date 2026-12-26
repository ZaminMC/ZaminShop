package net.zaminmc.zaminshop.config.settings;

public final class MenuSettings {
   private final boolean disableMainMenu;
   private final boolean searchEnabled;
   private final SettingsSearchMode searchMode;
   private final boolean searchOnUnknownShopCommand;
   private final int searchMaxResults;
   private final boolean recentMenuEnabled;
   private final boolean recentMenuShowBought;
   private final boolean recentMenuShowSold;
   private final boolean recentMenuMergeDuplicates;
   private final int recentMenuMaxRecordsPerPlayer;
   private final boolean returnToShop;

   public MenuSettings(
      boolean disableMainMenu,
      boolean searchEnabled,
      SettingsSearchMode searchMode,
      boolean searchOnUnknownShopCommand,
      int searchMaxResults,
      boolean recentMenuEnabled,
      boolean recentMenuShowBought,
      boolean recentMenuShowSold,
      boolean recentMenuMergeDuplicates,
      int recentMenuMaxRecordsPerPlayer,
      boolean returnToShop
   ) {
      this.disableMainMenu = disableMainMenu;
      this.searchEnabled = searchEnabled;
      this.searchMode = searchMode == null ? SettingsSearchMode.FUZZY : searchMode;
      this.searchOnUnknownShopCommand = searchOnUnknownShopCommand;
      this.searchMaxResults = searchMaxResults;
      this.recentMenuEnabled = recentMenuEnabled;
      this.recentMenuShowBought = recentMenuShowBought;
      this.recentMenuShowSold = recentMenuShowSold;
      this.recentMenuMergeDuplicates = recentMenuMergeDuplicates;
      this.recentMenuMaxRecordsPerPlayer = recentMenuMaxRecordsPerPlayer;
      this.returnToShop = returnToShop;
   }

   public boolean isDisableMainMenu() {
      return this.disableMainMenu;
   }

   public boolean isSearchEnabled() {
      return this.searchEnabled;
   }

   public SettingsSearchMode getSearchMode() {
      return this.searchMode;
   }

   public boolean isSearchOnUnknownShopCommand() {
      return this.searchOnUnknownShopCommand;
   }

   public int getSearchMaxResults() {
      return this.searchMaxResults;
   }

   public boolean isRecentMenuEnabled() {
      return this.recentMenuEnabled;
   }

   public boolean isRecentMenuShowBought() {
      return this.recentMenuShowBought;
   }

   public boolean isRecentMenuShowSold() {
      return this.recentMenuShowSold;
   }

   public boolean isRecentMenuMergeDuplicates() {
      return this.recentMenuMergeDuplicates;
   }

   public int getRecentMenuMaxRecordsPerPlayer() {
      return this.recentMenuMaxRecordsPerPlayer;
   }

   public boolean isReturnToShop() {
      return this.returnToShop;
   }
}
