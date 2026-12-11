package net.zaminmc.zaminshop.libs.deluxemenus.utils;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Engine messages. The upstream enum built Adventure {@code Component}s; this embedded
 * version keeps the same message names and placeholder tokens but stores legacy
 * '&'/section-coded strings so no kyori classes are needed.
 */
public enum Messages {

    PLUGIN_TITLE("§6§lDeluxe§eMenus"),

    PLUGIN_VERSION(PLUGIN_TITLE.message
            + " §fversion §e<version>"
            + "\n§7Created by §f<authors>"),

    HELP(PLUGIN_TITLE.message
            + " §fhelp"
            + "\n§b>  §f/dm open <menu-name> [player]"
            + "\n§b>  §f/dm list [page/all]"
            + "\n§b>  §f/dm dump <menu-name/config>"
            + "\n§b>  §f/dm reload [menu-name]"),

    HELP_OP(PLUGIN_TITLE.message
            + " §fhelp"
            + "\n§b>  §f/dm open <menu-name> [player]"
            + "\n§b>  §f/dm list [page/all]"
            + "\n§b>  §f/dm execute <player> <action>"
            + "\n§b>  §f/dm dump <menu-name/config>"
            + "\n§b>  §f/dm meta <player> <set/remove/add/subtract/list/show>"
            + "\n§b>  §f/dm reload [menu-name]"),

    NO_PERMISSION("§cYou don't have permission to do that!"),
    NO_PERMISSION_PLAYER_ARGUMENT("§cYou don't have permission to use the argument -p:<player>!"),
    WRONG_USAGE_BASE("§cIncorrect Usage! §fUse "),
    WRONG_USAGE(WRONG_USAGE_BASE.message + "§7/dm help"),
    WRONG_USAGE_EXECUTE_COMMAND(WRONG_USAGE_BASE.message + "§7/dm execute <player> <action>"),
    WRONG_USAGE_DUMP_COMMAND(WRONG_USAGE_BASE.message + "§7/dm dump <menu-name/config>"),

    WRONG_USAGE_OPEN_COMMAND(WRONG_USAGE_BASE.message + "§7/dm open <menu-name> [player]"),
    WRONG_USAGE_REFRESH_COMMAND(WRONG_USAGE_BASE.message + "§7/dm refresh <menu-name>"),
    PLAYER_IS_NOT_ONLINE("§cPlayer: §f<player> §cis not online!"),
    PLAYER_IS_EXEMPT("§f<player> §7is exempt from placeholder target arguments."),

    MUST_SPECIFY_PLAYER("§cYou must specify a player to open a menu for!"),
    MENUS_ARE_PLAYER_ONLY("§cMenus can only be opened by players!"),
    WRONG_ACTION_TYPE("§cAction type specified does not exist!"),
    CHANCE_FAIL("§cThe chance for this action determined the action should not execute!"),

    ACTION_TO_BE_EXECUTED("§aAction set to be executed in §f<amount> §fticks."),
    ACTION_EXECUTED_FOR("§aAction executed for player: §f<player>"),

    RELOAD_FAIL("§cErrors detected in config.yml. Failed to reload."),
    RELOAD_SUCCESS(PLUGIN_TITLE.message + " §asuccessfully reloaded!"),

    INVALID_MENU("§cCould not find menu: §6<menu>§c."),
    MENU_RELOADED("§6<menu> §amenu successfully reloaded!"),
    MENU_NOT_RELOADED("§6<menu> §cmenu could not be reloaded!"),
    MENU_LOADED("§e<amount> menu loaded..."),
    MENUS_LOADED("§e<amount> menus loaded..."),
    MENU_REFRESHED("§6<menu> §emenu refreshed for <amount> players..."),

    DUMP_FAILED("§cFailed to create and post dump!"),

    DUMP_SUCCESS("§aDump created successfully! Find it at: "),

    UPDATE_AVAILABLE("§aAn update for " + Messages.PLUGIN_TITLE.message
            + " §ais available. Version§f<latest-version>§a, You are running §f<current-version>"
            + "\n§aDownload the latest version at: §fhttps://www.spigotmc.org/resources/deluxemenus.11734/"
    ),

    // Meta related messages
    WRONG_USAGE_META_COMMAND(WRONG_USAGE_BASE.message + "§7/dm meta <player> <set/remove/add/subtract/switch/list/show>"),

    WRONG_USAGE_META_LIST_COMMAND(WRONG_USAGE_BASE.message + "§7/dm meta <player> list <type> [page]"),
    WRONG_USAGE_META_SWITCH_COMMAND(WRONG_USAGE_BASE.message + "§7/dm meta <player> switch <key>"),
    WRONG_USAGE_META_SHOW_COMMAND(WRONG_USAGE_BASE.message + "§7/dm meta <player> show <key> <type>"),
    WRONG_USAGE_META_REMOVE_COMMAND(WRONG_USAGE_BASE.message + "§7/dm meta <player> remove <key> <type>"),
    WRONG_USAGE_META_SET_COMMAND(WRONG_USAGE_BASE.message + "§7/dm meta <player> set <key> <type> <value>"),
    WRONG_USAGE_META_ADD_COMMAND(WRONG_USAGE_BASE.message + "§7/dm meta <player> add <key> <type> <value>"),
    WRONG_USAGE_META_SUBTRACT_COMMAND(WRONG_USAGE_BASE.message + "§7/dm meta <player> subtract <key> <type> <value>"),

    META_NOT_SUPPORTED("§cMeta is not supported on this server version!"),
    // The supported names are inlined (instead of calling DataType.getSupportedTypeNames())
    // so that loading the Messages enum never loads DataType (and through it
    // PersistentDataType, which does not exist below 1.14) on legacy servers.
    META_TYPE_UNSUPPORTED("§cUnsupported meta type §6<type>§c! Supported values are: §6DOUBLE, INTEGER, LONG, STRING, BOOLEAN"),
    META_KEY_INVALID("§cAn invalid meta key was provided: '§6<key>§c'!"),
    META_ADD_TYPE_MISMATCH("§cOnly NUMBERS can be added, and '§6<value>§c' is not a number!"),
    META_SUBTRACT_TYPE_MISMATCH("§cOnly NUMBERS can be subtracted, and '§6<value>§c' is not a number!"),
    META_VALUE_TYPE_MISMATCH("§cGiven value '§6<value>§c' does not match the given type '§6<type>§c'!"),
    META_EXISTENT_VALUE_WRONG_TYPE("§cGiven key '§6<key>§c' stores a value with a different type!"),
    NO_META_VALUE("§cCould not find a meta value with key §6<key>§c and type §6<type>§c for §6<player>"),
    NO_META_VALUES("§cCould not find any meta values with type §6<type>§c for §6<player>"),
    META_VALUE_FOUND("§7Meta value with key §a<key>§7 and type §a<type>§7 for §a<player>§7: §a<value>"),
    META_VALUE_SET("§7Meta value with key §a<key>§7 and type §a<type>§7 for §a<player>§7 set to: §a<value>"),
    META_VALUE_REMOVED("§7Meta value with key §a<key>§7 and type §a<type>§7 for §a<player>§7 removed."),
    META_VALUE_ADDED("§7Added §a<value>§7 to the meta value with key §a<key>§7 and type §a<type>§7 for §a<player>§7. New value: §a<new-value>"),
    META_VALUE_SUBTRACTED("§7Subtracted §a<value>§7 from the meta value with key §a<key>§7 and type §a<type>§7 for §a<player>§7. New value: §a<new-value>"),
    META_VALUE_SWITCHED("§7Meta value with key §a<key>§7 for §a<player>§7 switched to: §a<new-value>");


    private static final Map<String, Messages> BY_NAME = new HashMap<>();

    static {
        for (Messages message : values()) {
            BY_NAME.put(message.name().toLowerCase(Locale.ROOT), message);
        }
    }

    private final String message;

    Messages(final @NotNull String message) {
        this.message = message;
    }

    public static @Nullable Messages getMessage(@NotNull final String name) {
        return BY_NAME.getOrDefault(name.toLowerCase(Locale.ROOT), null);
    }

    public @NotNull String message() {
        return message;
    }
}
