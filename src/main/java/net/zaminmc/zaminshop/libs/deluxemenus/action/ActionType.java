package net.zaminmc.zaminshop.libs.deluxemenus.action;

import java.util.Arrays;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public enum ActionType {
  META("[meta]", "Handle meta for a player",
      "- '[meta] <set/remove/add/subtract/switch> <key> <value type> <value>'"),
  CONSOLE("[console]", "Execute a command from the console",
      "- '[console] <command with no slash>'"),
  PLAYER("[player]", "Execute a command for the menu viewer",
      "- '[player] <command with no slash>'"),
  PLAYER_COMMAND_EVENT("[commandevent]",
      "Fire a PlayerCommandPreprocessEvent for commands that do not use the bukkit command system",
      "- '[commandevent] <command with no slash>'"),
  MINI_MESSAGE("[minimessage]", "Send a message to the menu viewer using the minimessage style",
      "- '[minimessage] <message>'"),
  MINI_BROADCAST("[minibroadcast]", "Broadcast a message to the server using the minimessage style",
      "- '[minibroadcast] <message>'"),
  MESSAGE("[message]", "Send a message to the menu viewer",
      "- [message] <message>"),
  ACTION_BAR("[actionbar]", "Send a action bar message to the menu viewer", "- [actionbar] <message>"),
  LOG("[log]", "Log a message to the console", "- [log] <level> <message>"),
  BROADCAST("[broadcast]", "Broadcast a message to the server", "- '[broadcast] <message>"),
  CHAT("[chat]", "Send a chat message as the player performing the action", "- '[chat] <message>"),
  OPEN_GUI_MENU("[openguimenu]", "Open a GUI menu", "- '[openguimenu] <menu-name>'"),
  OPEN_MENU("[openmenu]", "Open a GUI menu", "- '[openmenu] <menu-name>'"),
  CONNECT("[connect]", "Connect to the specified bungee server", "- '[connect] <serverName>'"),
  CLOSE("[close]", "Close the viewers open menu", "- '[close]"),
  REFRESH("[refresh]", "Refresh items in the current menu view", "- '[refresh]"),
  BROADCAST_SOUND("[broadcastsound]", "Broadcast a sound to the server", "- '[broadcastsound]"),
  BROADCAST_RAW_SOUND("[broadcastrawsound]", "Broadcast a RAW sound to the server", "- '[broadcastrawsound]"),
  BROADCAST_WORLD_SOUND("[broadcastsoundworld]", "Broadcast a sound to the player's world", "- '[broadcastsoundworld]"),
  BROADCAST_WORLD_RAW_SOUND("[broadcastrawsoundworld]", "Broadcast a RAW sound to the player's world", "- '[broadcastrawsoundworld]"),
  PLAY_SOUND("[sound]", "Play a sound for a the specific player", "- '[sound]"),
  PLAY_RAW_SOUND("[rawsound]", "Play a RAW sound for a the specific player", "- '[rawsound]"),
  TAKE_MONEY("[takemoney]", "Take money from a player (requires Vault)", "- '[takemoney] <amount>"),
  GIVE_MONEY("[givemoney]", "Give money to a player (requires Vault)", "- '[givemoney] <amount>"),
  TAKE_EXP("[takeexp]", "Take exp points/levels from a player", "- '[takeexp] <amount>L'"),
  GIVE_EXP("[giveexp]", "Give exp points/levels to a player", "- '[giveexp] <amount>L'"),
  TAKE_PERM("[takepermission]", "Take a permission from a player (requires Vault)", "- '[takepermission] <permission>'"),
  GIVE_PERM("[givepermission]", "Give a permission to a player (requires Vault)", "- '[givepermission] <permission>'"),
  JSON_MESSAGE("[json]", "Send a json message to the menu viewer",
      "- '[json] {\"text\":\"message\"}'"),
  JSON_BROADCAST("[jsonbroadcast]", "Broadcast a json message to all online players",
      "- '[jsonbroadcast] {\"text\":\"message\"}'"),
  BROADCAST_JSON("[broadcastjson]", "Broadcast a json message to all online players",
      "- '[broadcastjson] {\"text\":\"message\"}'"),
  PLACEHOLDER("[placeholder]", "Parse placeholders for a player without any chat or console output",
      "- '[placeholder] %placeholder%'"),
  SET_EPHEMERAL_COOLDOWN("[ephemeralcooldown]",
      "Start an ephemeral cooldown for the menu viewer. Cooldowns are kept in memory only and are lost on server restart. A duration of 0 clears the cooldown",
      "- '[ephemeralcooldown] <id> <duration>' where duration is seconds, optionally suffixed with s, m or h"),
  ZSHOP_OPEN("[zshop_open]", "Open a ZaminShop category, or the shop main menu when no (or 'main') category is given",
      "- '[zshop_open] <category>'"),
  ZSHOP_BACK("[zshop_back]", "Reopen the previous ZaminShop menu (falls back to the shop main menu)",
      "- '[zshop_back]'"),
  ZSHOP_BUY("[zshop_buy]", "Execute a ZaminShop buy transaction for an item",
      "- '[zshop_buy] <category> <itemId> [amount]'"),
  ZSHOP_SELL("[zshop_sell]", "Execute a ZaminShop sell transaction for an item",
      "- '[zshop_sell] <category> <itemId> [amount]'"),
  ZSHOP_SELL_ALL("[zshop_sellall]", "Sell all matching inventory items through ZaminShop, or open the sell-all GUI without arguments",
      "- '[zshop_sellall] [category] [itemId]'"),
  ZSHOP_AMOUNT_SELECTOR("[zshop_amount_selector]", "Open ZaminShop's amount selector for an item",
      "- '[zshop_amount_selector] <buy|sell> <category> <itemId>'"),
  ZSHOP_FAVORITES("[zshop_favorites]", "Open ZaminShop's favorites menu", "- '[zshop_favorites] [page] [sort]'"),
  ZSHOP_RECENT("[zshop_recent]", "Open ZaminShop's recent transactions menu", "- '[zshop_recent] [page] [sort]'"),
  ZSHOP_SEARCH("[zshop_search]", "Open ZaminShop's search input", "- '[zshop_search]'"),
  ZSHOP_CATEGORY_PAGE("[zshop_category_page]", "Reopen the current category menu on another page",
      "- '[zshop_category_page] <next|prev|first|last|N>'"),
  ZSHOP_SEARCH_RESULTS("[zshop_search_results]", "Reopen the search results for the last query",
      "- '[zshop_search_results] [page] [sort]'"),
  ZSHOP_SORT_NEXT("[zshop_sort_next]", "Cycle the sort mode of the open list menu forward", "- '[zshop_sort_next]'"),
  ZSHOP_SORT_PREV("[zshop_sort_prev]", "Cycle the sort mode of the open list menu backwards", "- '[zshop_sort_prev]'"),
  ZSHOP_SORT_RESET("[zshop_sort_reset]", "Reset the sort mode of the open list menu", "- '[zshop_sort_reset]'"),
  ZSHOP_AMOUNT("[zshop_amount]", "Mutate the pending amount of the open amount selector",
      "- '[zshop_amount] <set|add|remove|max> [n]'"),
  ZSHOP_AMOUNT_INPUT("[zshop_amount_input]", "Open the typed amount input (sign or chat)", "- '[zshop_amount_input]'"),
  ZSHOP_AMOUNT_BUY("[zshop_amount_buy]", "Buy the pending item at the pending amount", "- '[zshop_amount_buy]'"),
  ZSHOP_AMOUNT_SELL("[zshop_amount_sell]", "Sell the pending item at the pending amount", "- '[zshop_amount_sell]'"),
  ZSHOP_AMOUNT_SELLALL("[zshop_amount_sellall]", "Sell every matching item of the pending item", "- '[zshop_amount_sellall]'"),
  ZSHOP_BULK_BUY("[zshop_bulk_buy]", "Buy whole stacks of the pending item", "- '[zshop_bulk_buy] <stacks>'"),
  ZSHOP_BULK_SELL("[zshop_bulk_sell]", "Sell whole stacks of the pending item", "- '[zshop_bulk_sell] <stacks>'"),
  ZSHOP_BULK_BUY_MENU("[zshop_bulk_buy_menu]", "Open the engine bulk buy menu for the pending item", "- '[zshop_bulk_buy_menu]'"),
  ZSHOP_BULK_SELL_MENU("[zshop_bulk_sell_menu]", "Open the engine bulk sell menu for the pending item", "- '[zshop_bulk_sell_menu]'"),
  ZSHOP_CONFIRM_BUY("[zshop_confirm_buy]", "Confirm the pending purchase in the confirmation menu", "- '[zshop_confirm_buy]'"),
  ZSHOP_CONFIRM_SELL("[zshop_confirm_sell]", "Confirm the pending sale in the confirmation menu", "- '[zshop_confirm_sell]'"),
  ZSHOP_CANCEL_PENDING("[zshop_cancel_pending]", "Cancel the pending trade and return to the shop", "- '[zshop_cancel_pending]'"),
  ZSHOP_FAVORITE_TOGGLE("[zshop_favorite_toggle]", "Toggle an item in the player's favorites",
      "- '[zshop_favorite_toggle] <category> <itemId>'"),
  ZSHOP_SLOT("[zshop_slot]", "Apply the configured left-click default to a category slot", "- '[zshop_slot] <slot>'"),
  ZSHOP_SLOT_RIGHT("[zshop_slot_right]", "Apply the configured right-click default to a category slot", "- '[zshop_slot_right] <slot>'"),
  ZSHOP_SLOT_SHIFT_LEFT("[zshop_slot_shift_left]", "Apply the configured shift-left-click default to a category slot", "- '[zshop_slot_shift_left] <slot>'"),
  ZSHOP_SLOT_SHIFT_RIGHT("[zshop_slot_shift_right]", "Apply the configured shift-right-click default to a category slot", "- '[zshop_slot_shift_right] <slot>'"),
  ZSHOP_SLOT_MIDDLE("[zshop_slot_middle]", "Apply the configured middle-click default to a category slot", "- '[zshop_slot_middle] <slot>'");

  private static final Map<String, ActionType> BY_NAME = Arrays.stream(values())
      .collect(Collectors.toMap(e -> e.name().toUpperCase(Locale.ROOT), Function.identity()));

  private final String identifier;
  private final String description;
  private final String usage;

  ActionType(@NotNull final String identifier, @NotNull final String description, @NotNull final String usage) {
    this.identifier = identifier;
    this.description = description;
    this.usage = usage;
  }

  /**
   * Get an {@link ActionType} by its name.
   *
   * @param name The name of the action type.
   * @return The {@link ActionType} or null if it does not exist.
   */
  public static @Nullable ActionType getByName(@NotNull final String name) {
    return BY_NAME.get(name.toUpperCase(Locale.ROOT));
  }

  /**
   * Get an {@link ActionType} by its identifier.
   *
   * @param identifier The identifier of the action type.
   * @return The {@link ActionType} or null if it does not exist.
   */
  public static @Nullable ActionType getByIdentifier(@NotNull final String identifier) {
    return BY_NAME.values().stream()
        .filter(e -> e.identifier.equalsIgnoreCase(identifier))
        .findFirst()
        .orElse(null);
  }

  /**
   * Get an {@link ActionType} from the start of the string.
   * <br>
   * This is used for passing the executable directly instead of the action name.
   * <br>
   * When one identifier is a prefix of another (for example {@code [zshop_sell]}
   * and {@code [zshop_sellall]}), the longest matching identifier wins so parsing
   * is deterministic regardless of map iteration order.
   *
   * @param string The string to get the action from.
   * @return The {@link ActionType} or null if it does not exist.
   */
  public static @Nullable ActionType getByStart(@NotNull final String string) {
    ActionType match = null;
    for (final ActionType type : values()) {
      final String identifier = type.getIdentifier();
      if (!string.startsWith(identifier)) {
        continue;
      }
      if (match == null || identifier.length() > match.getIdentifier().length()) {
        match = type;
      }
    }
    return match;
  }

  /**
   * Get a formatted string listing all action types, their description and their usage.
   *
   * @return The list of actions in a string.
   */
  public static String listAllActionTypes() {
    final StringBuilder builder = new StringBuilder();

    for (final ActionType type : BY_NAME.values()) {
      builder
          .append("\n")
          .append(type.getIdentifier()).append(" - ").append(type.getDescription())
          .append("\n")
          .append("Usage: ").append(type.getUsage())
          .append("\n");
    }

    return builder.toString();
  }

  public @NotNull String getIdentifier() {
    return identifier;
  }

  public @NotNull String getDescription() {
    return description;
  }

  public @NotNull String getUsage() {
    return usage;
  }

}
