package com.zamin.zaminshop.config;

import com.zamin.zaminshop.service.language.LanguageManager;
import com.zamin.zaminshop.util.ChatUtils;

public enum Lang {
   PREFIX("&aZaminShop > &f"),
   LANG_CONSOLE("Console"),
   MSG_AND(" and "),
   MSG_ERROR("An internal error occurred. Ask the server owner to review the console for details."),
   MSG_INGAMEONLY("Only in-game players can run this command."),
   MSG_NOACCESS("You do not have permission to do that."),
   MSG_NOTLOADED("ZaminShop is still starting up. Please try again in a moment."),
   MSG_STARTUPFAILED("ZaminShop failed to finish startup. Check the server log and fix the reported shop or config error."),
   MSG_RELOADED("ZaminShop configuration reloaded."),
   MSG_RELOADFAILED("ZaminShop could not finish reloading. Check the server log for the reported configuration errors."),
   MSG_OVERWATCHER_BLOCKED_SHOP("This shop is temporarily blocked because ZaminShop detected an unsafe price configuration. Review finding %findingId% before opening it."),
   MSG_OVERWATCHER_BLOCKED_ITEM("This item is temporarily blocked because ZaminShop detected an unsafe price configuration. Review finding %findingId% before using it."),
   MSG_OVERWATCHER_ITEM_DISABLED_LORE("&cTemporarily disabled."),
   MSG_OVERWATCHER_LIST_EMPTY("No unsafe price configurations are active."),
   MSG_OVERWATCHER_LIST_ENTRY("&7[%level%]&f %findingId% &8|&f shop=%shop% item=%item% material=%material% buy=%buy% sell=%sell% &8|&f %reason%"),
   MSG_OVERWATCHER_CONFIRM_OK("Price safety approval saved for %findingId%."),
   MSG_OVERWATCHER_CONFIRM_UNKNOWN("Finding %findingId% was not found."),
   MSG_OVERWATCHER_RESET_OK("Price safety approvals were cleared."),
   MSG_SEARCH_DISABLED("Shop search is disabled."),
   MSG_SEARCH_NO_RESULTS("No shop items matched &c%query%&f."),
   MSG_RECENT_DISABLED("Recent transactions are disabled."),
   MSG_RECENT_EMPTY("You do not have any recent transactions yet."),
   MSG_FAVORITES_EMPTY("You do not have any favorite items yet."),
   MSG_FAVORITE_ADDED("Added &c%item%&f to favorites."),
   MSG_FAVORITE_REMOVED("Removed &c%item%&f from favorites."),
   MSG_USAGE_SUBCOMMAND("Invalid command. Use %help%."),
   MSG_CMD_ZAMINSHOP_SEARCH_USAGE("/shop search <query>"),
   MSG_CMD_ZAMINSHOP_RECENT_USAGE("/shop recent"),
   MSG_CMD_ZAMINSHOP_FAVORITES_USAGE("/shop favorites"),
   MSG_LANGUAGE_HEADER("Available languages:"),
   MSG_LANGUAGE_RELOADED("Language files reloaded."),
   MSG_LANGUAGE_CHANGED("Language changed to &c%language%&f."),
   MSG_LANGUAGE_UNKNOWN("Language &c%language%&f is not available."),
   MSG_LANGUAGE_ALREADY_ACTIVE("Language &c%language%&f is already active."),
   HELP_COMMANDS_PER_PAGE("5"),
   HELP_NEXT_BUTTON("&a[Next]"),
   HELP_PREVIOUS_BUTTON("&c[Previous]"),
   MSG_CMD_ZAMINSHOP_ADDMODIFIER_ITEM_USAGE("/zaminshop addmodifier item <player> <shop> <item> <value> [buy|sell]"),
   MSG_CMD_ZAMINSHOP_ADDMODIFIER_ITEM_ADDED("Set &c%player%&f's %type% modifier for %item% in %shop% to &c%modifier%&f."),
   MSG_CMD_ZAMINSHOP_ADDMODIFIER_ITEM_ADDEDBY("&c%player%&f set your %type% modifier for %item% in %shop% to &c%modifier%&f."),
   MSG_CMD_ZAMINSHOP_ADDMODIFIER_SHOP_USAGE("/zaminshop addmodifier shop <player> <shop> <value> [buy|sell]"),
   MSG_CMD_ZAMINSHOP_ADDMODIFIER_SHOP_ADDED("Set &c%player%&f's %type% modifier for every item in %shop% to &c%modifier%&f."),
   MSG_CMD_ZAMINSHOP_ADDMODIFIER_SHOP_ADDEDBY("&c%player%&f set your %type% modifier for every item in %shop% to &c%modifier%&f."),
   MSG_CMD_ZAMINSHOP_ADDMODIFIER_GLOBAL_USAGE("/zaminshop addmodifier global <player> <value> [buy|sell]"),
   MSG_CMD_ZAMINSHOP_ADDMODIFIER_GLOBAL_ADDED("Set &c%player%&f's global %type% modifier to &c%modifier%&f."),
   MSG_CMD_ZAMINSHOP_ADDMODIFIER_GLOBAL_ADDEDBY("&c%player%&f set your global %type% modifier to &c%modifier%&f."),
   MSG_CMD_ZAMINSHOP_CHECK_ITEM("Held item material: &c%material%&f, damage: &c%damage%&f."),
   MSG_CMD_ZAMINSHOP_CHECK_NOITEM("Hold an item first, then run the check command again."),
   MSG_CMD_ZAMINSHOP_WORTH_NOITEM("Hold an item first, then run the worth command again."),
   MSG_CMD_ZAMINSHOP_WORTH_NOTFOUND("No shop entry matches the item in your hand."),
   MSG_CMD_ZAMINSHOP_WORTH_FOUND("This item is currently %purchasable%&f and %sellable%&f."),
   MSG_CMD_ZAMINSHOP_WORTH_FOUNDPURCHASEABLE("buyable for &a%buyprice%&f in &a%buyShopId%"),
   MSG_CMD_ZAMINSHOP_WORTH_FOUNDSELLABLE("sellable for &a%sellprice%&f in &a%sellShopId%"),
   MSG_CMD_ZAMINSHOP_WORTH_FOUNDNOTPURCHASEABLE("not buyable"),
   MSG_CMD_ZAMINSHOP_WORTH_FOUNDNOTSELLABLE("not accepted for selling"),
   MSG_CMD_ZAMINSHOP_CHECKMODIFIERS_VIEW("Command modifiers for &c%player%&f:\nGlobal modifiers:\n%global%\nShop modifiers:\n%shop%\nItem modifiers:\n%item%"),
   MSG_CMD_ZAMINSHOP_CHECKMODIFIERS_PERMISSION_VIEW("Permission modifiers for &c%player%&f:\nGlobal modifiers:\n%global%\nShop modifiers:\n%shop%\nItem modifiers:\n%item%"),
   MSG_CMD_ZAMINSHOP_CHECKMODIFIERS_ENTRY_ITEM("&7Item &c%item%&7 in &c%shop%&7: buy=&c%buy%&7, sell=&c%sell%"),
   MSG_CMD_ZAMINSHOP_CHECKMODIFIERS_ENTRY_SHOP("&7Shop &c%shop%&7: buy=&c%buy%&7, sell=&c%sell%"),
   MSG_CMD_ZAMINSHOP_CHECKMODIFIERS_ENTRY_GLOBAL("&7Global: buy=&c%buy%&7, sell=&c%sell%"),
   MSG_CMD_ZAMINSHOP_RESETMODIFIER_ITEM_USAGE("/zaminshop resetmodifier item <player> <shop> <item> [buy|sell]"),
   MSG_CMD_ZAMINSHOP_RESETMODIFIER_ITEM_RESET("Cleared &c%player%&f's %type% modifier for %item% in %shop%."),
   MSG_CMD_ZAMINSHOP_RESETMODIFIER_ITEM_RESETBY("&c%player%&f cleared your %type% modifier for %item% in %shop%."),
   MSG_CMD_ZAMINSHOP_RESETMODIFIER_SHOP_USAGE("/zaminshop resetmodifier shop <player> <shop> [buy|sell]"),
   MSG_CMD_ZAMINSHOP_RESETMODIFIER_SHOP_RESET("Cleared &c%player%&f's %type% modifier for every item in %shop%."),
   MSG_CMD_ZAMINSHOP_RESETMODIFIER_SHOP_RESETBY("&c%player%&f cleared your %type% modifier for every item in %shop%."),
   MSG_CMD_ZAMINSHOP_RESETMODIFIER_GLOBAL_USAGE("/zaminshop resetmodifier global <player> [buy|sell]"),
   MSG_CMD_ZAMINSHOP_RESETMODIFIER_GLOBAL_RESET("Cleared &c%player%&f's global %type% modifier."),
   MSG_CMD_ZAMINSHOP_RESETMODIFIER_GLOBAL_RESETBY("&c%player%&f cleared your global %type% modifier."),
   MSG_MODIFIER_INVALIDAMOUNT("Modifier value must be a decimal multiplier, such as 0.5 for half price or 2.0 for double price."),
   MSG_MODIFIER_INVALIDTYPE("Modifier type must be buy, sell, or both."),
   MSG_MODIFIER_BUY("buy"),
   MSG_MODIFIER_SELL("sell"),
   MSG_MODIFIER_BOTH("buy & sell"),
   MSG_MISSINGPLAYER("Missing player name. Usage: %usage%"),
   MSG_INVALIDPLAYER("That player could not be found."),
   MSG_INVALIDSHOP("No shop exists with ID &c%shop%&f."),
   MSG_INVALIDPAGE("Page &c%page%&f is not available for shop &c%shop%&f."),
   MSG_INVALIDITEM("Shop &c%shop%&f does not contain item &c%item%&f."),
   MSG_NOACCESSTOSHOP("You are not allowed to open &c%shop%&f."),
   MSG_NODIRECTACCESSTOSHOP("&c%shop%&f cannot be opened directly."),
   MSG_MAIN_MENU_DISABLED("The shop directory is disabled. Use /zaminshop <shop> instead."),
   MSG_WORLDBLACKLISTED("%shop% is not available in this world."),
   MSG_WORLDBANNED("The shop is not available in this world."),
   MSG_WORLDBANNEDTARGET("%player% cannot use the shop in that world."),
   MSG_GAMEMODEBANNED("The shop is not available while you are in %gamemode%."),
   MSG_GAMEMODEBANNEDTARGET("%player% cannot use the shop while in %gamemode%."),
   MSG_ITEM_FULLINVENTORY("Make more inventory space before buying this item."),
   MSG_ITEM_CANNOTAFFORD("You need &c%price%&f for &c%amount% x %item%&f."),
   MSG_ITEM_CANNOTBUY("This item is not available for purchase."),
   MSG_ITEM_CANNOTSELL("This item is not accepted for selling."),
   MSG_ITEM_BOUGHT("Purchased &c%amount% x %item%&f for &c%price%&f."),
   MSG_ITEM_BOUGHTFREE("Received &c%amount% x %item%&f."),
   MSG_ITEM_NOTENOUGH("You need &c%amount% x %item%&f to complete this sale."),
   MSG_ITEM_SOLD("Sold &a%amount% x %item%&f for &a%price%&f."),
   MSG_ITEM_SOLDFREE("Removed &a%amount% x %item%&f."),
   MSG_ITEM_SOLDALL("Sold all matching &a%item%&f (&a%amount% total&f) for &a%price%&f."),
   MSG_ITEM_SOLDALLFREE("Removed all matching &a%item%&f (&a%amount% total&f)."),
   MSG_SELLGUI_DISABLED("The sell GUI is disabled."),
   MSG_SELLGUI_INVALID_ITEM("You cannot sell this item here."),
   MSG_SELLGUI_SOLD("Sold %amount%x items for %money%."),
   MSG_SELL_LIMIT_REACHED("You reached the %period% sell limit for this item. Remaining money: &c%remaining_money%&f, remaining items: &c%remaining_items%&f."),
   MSG_SUSPICIOUS_SELL_BLOCKED("Selling is temporarily blocked due to suspicious activity checks. Please wait and try again."),
   MSG_ITEM_NOACCESS("You are not allowed to use this item."),
   MSG_TRANSACTION_LOW_TPS("Transactions are temporarily paused while server TPS is unstable (&c%tps%&f / minimum &c%minimum%&f). Please try again shortly."),
   WARN_COMMAND_PACK_DUPLICATE("Warning: command '%command%' is already mapped to shop pack '%existing%'. Shop pack '%target%' will not claim it."),
   WARN_COMMAND_SHOP_DUPLICATE("Warning: command '%command%' is already mapped to shop '%existing%'. Shop '%target%' will not claim it."),
   WARN_COMMAND_SHOP_SUB_DUPLICATE("Warning: command '%command%' is already mapped to shop '%existing%'. Shop '%target%' will not claim it."),
   WARN_COMMAND_ROOT_DUPLICATE("Warning: command '%command%' is already registered by %existing%. Skipping duplicate registration from %target%."),
   WARN_COMMAND_ROOT_CONFLICT("Warning: open command '%command%' is already registered by another command source. Skipping dynamic registration for %target%."),
   WARN_COMMAND_ROOT_FALLBACK("Warning: open command '%command%' is already registered by another command source. Registered fallback alias '/zaminshop:%command%' for %target%."),
   WARN_DYNAMIC_COMMAND_REGISTER_FAILED("Failed to register dynamic shop command '%command%': %reason%."),
   WARN_RELOAD_VALIDATION_RESTORED("Warning: reload found configuration problems and the previous runtime snapshot was kept active."),
   WARN_RELOAD_RUNTIME_RESTORED("Warning: reload failed and the previous runtime snapshot was restored."),
   WARN_STARTUP_VALIDATION_DISABLE("Disabling ZaminShop because startup found configuration problems."),
   WARN_GUI_INVALID_MENU_PATH("Invalid GUI menu path for '%menu%': %path%. Using %fallback% instead."),
   WARN_LANGUAGE_PROVIDER_UNAVAILABLE("Skipping LangUtils language provider because its API is not available: %reason%"),
   WARN_PERMISSIONS_PROVIDER_MISSING("No permissions plugin was detected; permission checks will use Bukkit defaults only."),
   WARN_PLACEHOLDER_REGISTRATION_FAILED("Warning: PlaceholderAPI expansion could not be registered."),
   WARN_LANGUAGE_DEFAULT_LOAD_FAILED("Warning: en_US.yml could not be loaded. Built-in message defaults are active."),
   WARN_LANGUAGE_SELECTED_MISSING("Warning: language '%language%' was not found. Falling back to en_US."),
   WARN_RECENT_INVALID_PLAYER_KEY("Warning: ignored invalid recent transaction entry for player key '%playerKey%'."),
   WARN_SOUND_CONFIG_MISSING("Error occurred when loading sounds (shops/gui-settings.yml), no sounds loaded"),
   WARN_SOUND_COMPATIBILITY("Config compatibility warning: sound '%sound%' for %action% could not be resolved on %version%."),
   WARN_TRANSACTION_LOCK_BLOCKED("Warning: blocked overlapping transaction for %player% while %action% was requested."),
   WARN_TRANSACTION_INVALID_PRICE("Warning: transaction %transactionId% rejected invalid price for %action% on %shop%/%item% (%player%): %reason%."),
   WARN_TRANSACTION_ECONOMY_FAILURE("Transaction %transactionId% was rolled back for %player% (%uuid%) while processing %action% on %shop%/%item% amount=%amount% price=%price%. Reason: %reason%. Provider: %provider%. Details: %details%."),
   WARN_TRANSACTION_ECONOMY_FAILURE_TRACE("Economy failure stack trace for transaction %transactionId%"),
   WARN_SUSPICIOUS_ACTIVITY("Suspicious sell activity from %player%: %transactions% transactions in 10 seconds, %money% earned in 1 minute, %items% items sold in 1 minute, %sameItem% same-item sells in 10 seconds."),
   WARN_GUI_ITEM_SKIPPED("GUI item skipped in %menu%: id=%item% material=%material% reason=%reason%."),
   WARN_GUI_REQUIRED_ITEM_MISSING("GUI item failed to load in %menu%: id=%item% reason=%reason%."),
   WARN_MENU_ITEM_DISABLED_TARGET("Menu item disabled in %menu%: id=%item% references missing shop/category '%shop%'."),
   WARN_SHOP_ITEM_DUPLICATE_SLOT("Shop '%shop%' has items with IDs %items% configured to use the same slot (slot %slot% on page %page%). Ensure all shop items have unique slots."),
   WARN_SHOP_ITEM_PERMISSIONS_DISABLED("Permissions are not enabled, item %shop% > %item% not loaded."),
   WARN_SHOP_ITEM_MISSING_PERMISSIONS("Missing permissions for item %shop% > %item%, item not loaded."),
   WARN_SHOP_ITEM_INVALID_ENCHANT("Missing or invalid enchantment type/level for item %shop% > %item%, item not loaded."),
   WARN_SHOP_ITEM_MISSING_COMMANDS("Missing commands for item %shop% > %item%, item not loaded."),
   WARN_SHOP_ITEM_INVALID_LINK("Invalid shop ID specified for shop link %shop% > %item%, item not loaded."),
   WARN_SHOP_ITEM_INVALID_LINK_PAGE("Invalid shop page specified for shop link %shop% > %item%, defaulted to page 1."),
   WARN_SHOP_ITEM_INVALID_SPECIAL("Invalid special item type specified for %shop% > %item%, item not loaded."),
   MSG_ENCHANT_CANNOTAPPLY("&c%enchantment%&f cannot be applied to the item in your hand."),
   MSG_ENCHANT_ALREADYAPPLIED("The item already has &c%enchantment%&f."),
   MSG_ENCHANT_LEVELDIFF("The item must already have &c%enchantment% %level%&f or higher."),
   MSG_ENCHANT_CANNOTAFFORD("You need &c%price%&f for &c%enchantment%&f."),
   MSG_ENCHANT_MAX("This item has reached its enchantment limit (%amount%)."),
   MSG_ENCHANT_TOOMANY("You may enchant at most %amount% items at once."),
   MSG_ENCHANT_BOUGHT("Purchased &c%enchantment%&f for &c%price%&f."),
   MSG_ENCHANT_BOUGHTFREE("Received &c%enchantment%&f."),
   MSG_PERMISSION_PERMISSIONSDISABLED("Permission purchases are unavailable on this server."),
   MSG_PERMISSION_ALREADYHAVE("You already own &c%permission%&f."),
   MSG_PERMISSION_CANNOTAFFORD("You need &c%price%&f for &c%permission%&f."),
   MSG_PERMISSION_BOUGHT("Purchased &c%permission%&f for &c%price%&f."),
   MSG_PERMISSION_BOUGHTFREE("Received &c%permission%&f."),
   MSG_COMMAND_BOUGHT("Purchased command &c%command%&f for &c%price%&f."),
   MSG_COMMAND_BOUGHTFREE("Received command &c%command%&f."),
   MSG_COMMAND_CANNOTAFFORD("You need &c%price%&f for command &c%command%&f."),
   MSG_SELLHAND_NOITEM("Hold the item you want to sell, then try again."),
   MSG_SELLHAND_INVALIDQUANTITY("Quantity must be between 1 and %max%."),
   MSG_SELLHAND_CANNOTSELL("The item in your hand cannot be sold."),
   MSG_SELLHAND_MULTIPLEQUANTITYONLY("This item can only be sold in multiples of %quantity%."),
   MSG_SELLHANDALL_SOLD("Sold &a%quantity% x %item%&f for &a%price%&f total."),
   MSG_SELLALL_NOITEMS("No sellable items were found in your inventory."),
   MSG_SELLALL_NOITEMSOTHER("No sellable items were found for %player%."),
   MSG_SELLALL_SOLD("Sold &a%quantity% items&f for &a%price%&f total."),
   MSG_SELLALL_SOLDOTHER("&a%player% &fsold &a%quantity% items&f for &a%price%&f total."),
   MSG_SELLALL_INVALIDSHOP("That shop cannot be used for sell-all."),
   MSG_INPUT_SEARCH_PROMPT("Type your search in chat. Type 'cancel' to stop."),
   MSG_INPUT_SEARCH_CANCELLED("Search input cancelled."),
   MSG_INPUT_AMOUNT_PROMPT("Type the amount in chat. Type 'cancel' to stop."),
   MSG_INPUT_AMOUNT_CANCELLED("Amount input cancelled."),
   DIALOG_FAVORITES_NAME("&8Favorite items"),
   DIALOG_RECENT_NAME("&8Recent transactions"),
   DIALOG_SEARCH_RESULTS_NAME("&8Search: %query%"),
   DIALOG_AMOUNTSELECTION_BUY_NAME("&2Buy %item%"),
   DIALOG_AMOUNTSELECTION_SELL_NAME("&cSell %item%"),
   DIALOG_AMOUNTSELECTION_BULKBUY_NAME("&cBulk buy %item%"),
   DIALOG_AMOUNTSELECTION_BULKSELL_NAME("&cBulk sell %item%"),
   SHOP_PERMISSION_ALREADYOWNED("&4(Owned)"),
   SHOP_PERMISSION_NOTOWNED("&a(Available)"),
   MSG_NUMBERFORMAT_SHORTSCALE_THOUSAND(" Thousand"),
   MSG_NUMBERFORMAT_SHORTSCALE_MILLION(" Million"),
   MSG_NUMBERFORMAT_SHORTSCALE_BILLION(" Billion"),
   MSG_NUMBERFORMAT_SHORTSCALE_TRILLION(" Trillion"),
   MSG_NUMBERFORMAT_SHORTSCALE_QUADRILLION(" quadrillion"),
   MSG_NUMBERFORMAT_SHORTSCALE_QUINTILLION(" quintillion"),
   MSG_NUMBERFORMAT_SHORTSCALE_SEXTILLION(" Sextillion"),
   MSG_NUMBERFORMAT_SHORTSCALE_SEPTILLION(" Septillion"),
   MSG_NUMBERFORMAT_SHORTSCALE_OCTILLION(" Octillion"),
   MSG_NUMBERFORMAT_SHORTSCALE_NONILLION(" Nonillion"),
   MSG_NUMBERFORMAT_SHORTSCALE_DECILLION(" Decillion");

   private static LanguageManager languageManager;
   private final String defaultValue;

   Lang(String defaultValue) {
      this.defaultValue = defaultValue;
   }

   public static void setLanguageManager(LanguageManager manager) {
      languageManager = manager;
   }

   public String getPath() {
      return this.name().replace("_", ".");
   }

   public String getDefaultValue() {
      return this.defaultValue;
   }

   @Override
   public String toString() {
      return this.fixColors(languageManager == null ? this.defaultValue : languageManager.get(this.getPath()));
   }

   public String toMsg() {
      String prefix = languageManager == null ? PREFIX.getDefaultValue() : languageManager.get(PREFIX.getPath());
      String message = languageManager == null ? this.defaultValue : languageManager.get(this.getPath());
      return this == PREFIX ? this.fixColors(prefix) : this.fixColors(prefix + message);
   }

   public String format(Object... replacements) {
      String message = this.toString();
      if (replacements == null) {
         return message;
      }

      for(int index = 0; index + 1 < replacements.length; index += 2) {
         message = message.replace(String.valueOf(replacements[index]), String.valueOf(replacements[index + 1]));
      }

      return message;
   }

   public String toMsg(Object... replacements) {
      String prefix = languageManager == null ? PREFIX.getDefaultValue() : languageManager.get(PREFIX.getPath());
      return this == PREFIX ? this.fixColors(prefix) : this.fixColors(prefix + this.format(replacements));
   }

   private String fixColors(String value) {
      return ChatUtils.fixColors(value);
   }
}
