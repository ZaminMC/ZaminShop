package net.zaminmc.zaminshop.libs.deluxemenus.action;

import net.zaminmc.zaminshop.libs.deluxemenus.DeluxeMenusEngine;
import net.zaminmc.zaminshop.libs.deluxemenus.menu.Menu;
import net.zaminmc.zaminshop.libs.deluxemenus.menu.MenuHolder;
import net.zaminmc.zaminshop.libs.deluxemenus.persistentmeta.PersistentMetaHandler;
import net.zaminmc.zaminshop.libs.deluxemenus.utils.*;
import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.logging.Level;

/**
 * A single {@code [zshop_*]} / DeluxeMenus click action. Plain {@link Runnable}
 * since the scheduling decision lives in the click handler: the task is
 * dispatched onto the acting player's region thread (main thread on Paper,
 * where it used to be scheduled with {@code BukkitRunnable#runTask}).
 */
public class ClickActionTask implements Runnable {

    private final DeluxeMenusEngine plugin;
    private final UUID uuid;
    private final ActionType actionType;
    private final String exec;
    // Ugly hack to get around the fact that arguments are not available at task execution time
    private final Map<String, String> arguments;
    private final boolean parsePlaceholdersInArguments;
    private final boolean parsePlaceholdersAfterArguments;

    public ClickActionTask(
            @NotNull final DeluxeMenusEngine plugin,
            @NotNull final UUID uuid,
            @NotNull final ActionType actionType,
            @NotNull final String exec,
            @NotNull final Map<String, String> arguments,
            final boolean parsePlaceholdersInArguments,
            final boolean parsePlaceholdersAfterArguments
    ) {
        this.plugin = plugin;
        this.uuid = uuid;
        this.actionType = actionType;
        this.exec = exec;
        this.arguments = arguments;
        this.parsePlaceholdersInArguments = parsePlaceholdersInArguments;
        this.parsePlaceholdersAfterArguments = parsePlaceholdersAfterArguments;
    }

    @Override
    public void run() {
        final Player player = Bukkit.getPlayer(this.uuid);
        if (player == null) {
            return;
        }

        final Optional<MenuHolder> holder = Menu.getMenuHolder(player);
        final Player target = holder.isPresent() && holder.get().getPlaceholderPlayer() != null
                ? holder.get().getPlaceholderPlayer()
                : player;


        final String executable = StringUtils.replacePlaceholdersAndArguments(
                this.exec,
                this.arguments,
                target,
                this.parsePlaceholdersInArguments,
                this.parsePlaceholdersAfterArguments);

        switch (actionType) {
            case META:
                if (plugin.getPersistentMetaHandler() == null) {
                    plugin.debug(DebugLevel.HIGHEST, Level.INFO, "Meta action not supported on this server version.");
                    break;
                }
                final PersistentMetaHandler.OperationResult result = plugin.getPersistentMetaHandler().parseAndExecuteMetaActionFromString(player, executable);
                switch (result) {
                    case INVALID_SYNTAX:
                        plugin.debug(DebugLevel.HIGHEST, Level.INFO, "Invalid meta action! Make sure you have the right syntax.");
                        break;
                    case NEW_VALUE_IS_DIFFERENT_TYPE:
                        plugin.debug(DebugLevel.HIGHEST, Level.INFO, "Invalid meta action! New value is a different type than the old value!");
                        break;
                    case INVALID_TYPE:
                        plugin.debug(DebugLevel.HIGHEST, Level.INFO, "Invalid meta action! The specified type is not supported for the specified action!");
                        break;
                    case EXISTENT_VALUE_IS_DIFFERENT_TYPE:
                        plugin.debug(DebugLevel.HIGHEST, Level.INFO, "Invalid meta action! Existent value is a different type than the new value!");
                        break;
                    case VALUE_NOT_FOUND:
                    case SUCCESS:
                    default:
                        break;
                }
                break;

            case PLAYER:
                player.performCommand(executable);
                break;
            case PLAYER_COMMAND_EVENT:
                player.chat("/" + executable);
                break;

            case PLACEHOLDER:
                holder.ifPresent(it -> it.setPlaceholders(executable));
                break;

            case CHAT:
                player.chat(executable);
                break;

            case CONSOLE:
                Bukkit.dispatchCommand(Bukkit.getConsoleSender(), executable);
                break;

            case MINI_MESSAGE:
                // MiniMessage is a kyori (Paper-only) API and cannot be used on legacy servers.
                // The text is treated as a legacy '&'-coded string instead.
                player.sendMessage(StringUtils.color(executable));
                break;

            case MINI_BROADCAST:
                AdventureUtils.broadcast(StringUtils.color(executable));
                break;

            case MESSAGE:
                player.sendMessage(StringUtils.color(executable));
                break;

            case ACTION_BAR:
                // sendActionBar(Component) is Paper-only; use the bungee chat action bar channel
                // (Player#spigot() exists on every supported version from 1.8.8) with a plain
                // chat fallback for 1.8.8.
                if (VersionHelper.hasMainHand()) {
                    player.spigot().sendMessage(
                            ChatMessageType.ACTION_BAR,
                            TextComponent.fromLegacyText(StringUtils.color(executable))
                    );
                } else {
                    player.sendMessage(StringUtils.color(executable));
                }
                break;

            case LOG:
                final String[] logParts = executable.split(" ", 2);

                if (logParts.length == 0 || logParts[0].trim().isEmpty()) {
                    plugin.debug(DebugLevel.HIGHEST, Level.WARNING, "LOG command requires at least a message");
                    break;
                }

                Level logLevel;
                String message;

                if (logParts.length == 1) {
                    logLevel = Level.INFO;
                    message = logParts[0];
                } else {
                    message = logParts[1];

                    try {
                        logLevel = Level.parse(logParts[0].toUpperCase());
                    } catch (IllegalArgumentException e) {
                        logLevel = Level.INFO;
                        plugin.debug(DebugLevel.HIGHEST, Level.WARNING, "Log level " + logParts[0] + " is not a valid log level! Using INFO instead.");
                    }
                }

                plugin.getLogger().log(logLevel, String.format("[%s]: %s", holder.map(MenuHolder::getMenuName).orElse("Unknown Menu"), message));
                break;

            case BROADCAST:
                AdventureUtils.broadcast(StringUtils.color(executable));
                break;

            case CLOSE:
                Menu.closeMenu(plugin, player, true, true);
                break;

            case OPEN_GUI_MENU:
            case OPEN_MENU:
                final String temporaryExecutable = executable.replaceAll("\\s+", " ").replace("  ", " ");
                final String[] executableParts = temporaryExecutable.split(" ", 2);

                if (executableParts.length == 0) {
                    plugin.debug(DebugLevel.HIGHEST, Level.WARNING, "Could not find and open menu " + executable);
                    break;
                }

                final String menuName = executableParts[0];

                final Optional<Menu> optionalMenuToOpen = Menu.getMenuByName(menuName);

                if (!optionalMenuToOpen.isPresent()) {
                    plugin.debug(DebugLevel.HIGHEST, Level.WARNING, "Could not find and open menu " + executable);
                    break;
                }

                final Menu menuToOpen = optionalMenuToOpen.get();

                final List<String> menuArgumentNames = menuToOpen.options().arguments();

                String[] passedArgumentValues = null;
                if (executableParts.length > 1) {
                    passedArgumentValues = executableParts[1].split(" ");
                }

                if (menuArgumentNames.isEmpty()) {
                    if (passedArgumentValues != null && passedArgumentValues.length > 0) {
                        plugin.debug(
                                DebugLevel.HIGHEST,
                                Level.WARNING,
                                "Arguments were given for menu " + menuName + " in action [openguimenu] or [openmenu], but the menu does not support arguments!"
                        );
                    }

                    if (!holder.isPresent()) {
                        menuToOpen.openMenu(player);
                        break;
                    }

                    menuToOpen.openMenu(player, holder.get().getTypedArgs(), holder.get().getPlaceholderPlayer());
                    break;
                }

                if (passedArgumentValues == null || passedArgumentValues.length == 0) {
                    // Replicate old behavior: If no arguments are given, open the menu with the arguments from the current menu
                    if (!holder.isPresent()) {
                        menuToOpen.openMenu(player);
                        break;
                    }

                    menuToOpen.openMenu(player, holder.get().getTypedArgs(), holder.get().getPlaceholderPlayer());
                    break;
                }

                if (passedArgumentValues.length < menuArgumentNames.size()) {
                    plugin.debug(
                            DebugLevel.HIGHEST,
                            Level.WARNING,
                            "Not enough arguments given for menu " + menuName + " when opening using the [openguimenu] or [openmenu] action!"
                    );
                    break;
                }

                final Map<String, String> argumentsMap = new HashMap<>();
                if (holder.isPresent() && holder.get().getTypedArgs() != null) {
                    // Pass the arguments from the current menu to the new menu. If the new menu has arguments with the
                    // same name, they will be overwritten
                    argumentsMap.putAll(holder.get().getTypedArgs());
                }

                for (int index = 0; index < menuArgumentNames.size(); index++) {
                    final String argumentName = menuArgumentNames.get(index);

                    if (passedArgumentValues.length <= index) {
                        // This should never be the case!
                        plugin.debug(
                                DebugLevel.HIGHEST,
                                Level.WARNING,
                                "Not enough arguments given for menu " + menuName + " when opening using the [openguimenu] or [openmenu] action!"
                        );
                        break;
                    }

                    if (menuArgumentNames.size() == index + 1) {
                        // If this is the last argument, get all remaining values and join them
                        final String lastArgumentValue = String.join(" ", Arrays.asList(passedArgumentValues).subList(index, passedArgumentValues.length));
                        argumentsMap.put(argumentName, lastArgumentValue);
                        break;
                    }

                    argumentsMap.put(argumentName, passedArgumentValues[index]);
                }

                if (!holder.isPresent()) {
                    menuToOpen.openMenu(player, argumentsMap, null);
                    break;
                }

                menuToOpen.openMenu(player, argumentsMap, holder.get().getPlaceholderPlayer());
                break;

            case CONNECT:
                plugin.connect(player, executable);
                break;

            case JSON_MESSAGE:
                AdventureUtils.sendJson(player, executable);
                break;

            case JSON_BROADCAST:
            case BROADCAST_JSON:
                AdventureUtils.broadcastJson(executable);
                break;

            case REFRESH:
                if (!holder.isPresent()) {
                    plugin.debug(
                            DebugLevel.MEDIUM,
                            Level.WARNING,
                            player.getName() + " does not have menu open! Nothing to refresh!"
                    );
                    break;
                }

                holder.get().refreshMenu();
                break;

            case TAKE_MONEY:
                if (plugin.getVault() == null || !plugin.getVault().hooked()) {
                    plugin.debug(DebugLevel.HIGHEST, Level.WARNING, "Vault not hooked! Cannot take money!");
                    break;
                }

                try {
                    plugin.getVault().takeMoney(player, Double.parseDouble(executable));
                } catch (final NumberFormatException exception) {
                    plugin.debug(
                            DebugLevel.HIGHEST,
                            Level.WARNING,
                            "Amount for take money action: " + executable + ", is not a valid number!"
                    );
                }
                break;

            case GIVE_MONEY:
                if (plugin.getVault() == null || !plugin.getVault().hooked()) {
                    plugin.debug(DebugLevel.HIGHEST, Level.WARNING, "Vault not hooked! Cannot give money!");
                    break;
                }

                try {
                    plugin.getVault().giveMoney(player, Double.parseDouble(executable));
                } catch (final NumberFormatException exception) {
                    plugin.debug(
                            DebugLevel.HIGHEST,
                            Level.WARNING,
                            "Amount for give money action: " + executable + ", is not a valid number!"
                    );
                }
                break;

            case TAKE_EXP:
            case GIVE_EXP:
                final String lowerCaseExecutable = executable.toLowerCase();

                try {
                    if (Integer.parseInt(lowerCaseExecutable.replaceAll("l", "")) <= 0) break;

                    if (actionType == ActionType.TAKE_EXP) {
                        ExpUtils.setExp(player, "-" + lowerCaseExecutable);
                        break;
                    }

                    ExpUtils.setExp(player, lowerCaseExecutable);
                    break;

                } catch (final NumberFormatException exception) {
                    if (actionType == ActionType.TAKE_EXP) {
                        plugin.debug(
                                DebugLevel.HIGHEST,
                                Level.WARNING,
                                "Amount for take exp action: " + executable + ", is not a valid number!"
                        );
                        break;
                    }

                    plugin.debug(
                            DebugLevel.HIGHEST,
                            Level.WARNING,
                            "Amount for give exp action: " + executable + ", is not a valid number!"
                    );
                    break;
                }

            case GIVE_PERM:
                if (plugin.getVault() == null || !plugin.getVault().hooked()) {
                    plugin.debug(
                            DebugLevel.HIGHEST,
                            Level.WARNING,
                            "Vault not hooked! Cannot give permission: " + executable + "!");
                    break;
                }

                plugin.getVault().givePermission(player, executable);
                break;

            case TAKE_PERM:
                if (plugin.getVault() == null || !plugin.getVault().hooked()) {
                    plugin.debug(
                            DebugLevel.HIGHEST,
                            Level.WARNING,
                            "Vault not hooked! Cannot take permission: " + executable + "!");
                    break;
                }

                plugin.getVault().takePermission(player, executable);
                break;

            case SET_EPHEMERAL_COOLDOWN:
                final String[] cooldownParts = executable.trim().split("\\s+");

                if (cooldownParts.length != 2) {
                    plugin.debug(
                            DebugLevel.HIGHEST,
                            Level.WARNING,
                            "Invalid ephemeral cooldown action: " + executable + "!",
                            "Correct usage: [ephemeralcooldown] <id> <duration>");
                    break;
                }

                final Double parsedCooldown = parseCooldownSeconds(cooldownParts[1]);

                if (parsedCooldown == null) {
                    plugin.debug(
                            DebugLevel.HIGHEST,
                            Level.WARNING,
                            "Invalid ephemeral cooldown duration: " + cooldownParts[1] + "!",
                            "The duration is a number of seconds, optionally suffixed with s, m or h.");
                    break;
                }

                double cooldownSeconds = Math.max(0, parsedCooldown);
                final int maxCooldownSeconds = plugin.getGeneralConfig().maxEphemeralCooldownSeconds();

                // A max of 0 or less means the server owner opted out of the limit entirely.
                if (maxCooldownSeconds > 0 && cooldownSeconds > maxCooldownSeconds) {
                    plugin.debug(
                            DebugLevel.HIGHEST,
                            Level.WARNING,
                            "Ephemeral cooldown '" + cooldownParts[0] + "' of " + cooldownSeconds + "s is longer than max_ephemeral_cooldown_seconds (" + maxCooldownSeconds + ")!",
                            "Clamping it. Ephemeral cooldowns are lost on restart, so use a dedicated cooldown plugin for longer ones.");
                    cooldownSeconds = maxCooldownSeconds;
                }

                plugin.getEphemeralCooldownManager().set(this.uuid, cooldownParts[0], (long) (cooldownSeconds * 1000L));
                break;

            case ZSHOP_OPEN:
                executeZShopAction(player, executable, (commerce, p, exec) -> commerce.openCategory(p, exec));
                break;

            case ZSHOP_BACK:
                executeZShopAction(player, executable, (commerce, p, exec) -> commerce.openBack(p));
                break;

            case ZSHOP_BUY:
                executeZShopAction(player, executable, (commerce, p, exec) -> commerce.buy(p, exec));
                break;

            case ZSHOP_SELL:
                executeZShopAction(player, executable, (commerce, p, exec) -> commerce.sell(p, exec));
                break;

            case ZSHOP_SELL_ALL:
                executeZShopAction(player, executable, (commerce, p, exec) -> commerce.sellAll(p, exec));
                break;

            case ZSHOP_AMOUNT_SELECTOR:
                executeZShopAction(player, executable, (commerce, p, exec) -> commerce.openAmountSelector(p, exec));
                break;

            case ZSHOP_FAVORITES:
                executeZShopAction(player, executable, (commerce, p, exec) -> commerce.openFavorites(p, exec));
                break;

            case ZSHOP_RECENT:
                executeZShopAction(player, executable, (commerce, p, exec) -> commerce.openRecent(p, exec));
                break;

            case ZSHOP_SEARCH:
                executeZShopAction(player, executable, (commerce, p, exec) -> commerce.openSearch(p));
                break;

            case ZSHOP_CATEGORY_PAGE:
                executeZShopAction(player, executable, (commerce, p, exec) -> commerce.openCategoryPage(p, exec));
                break;

            case ZSHOP_SEARCH_RESULTS:
                executeZShopAction(player, executable, (commerce, p, exec) -> commerce.openSearchResults(p, exec));
                break;

            case ZSHOP_SORT_NEXT:
                executeZShopAction(player, executable, (commerce, p, exec) -> commerce.cycleSort(p, 1));
                break;

            case ZSHOP_SORT_PREV:
                executeZShopAction(player, executable, (commerce, p, exec) -> commerce.cycleSort(p, -1));
                break;

            case ZSHOP_SORT_RESET:
                executeZShopAction(player, executable, (commerce, p, exec) -> commerce.cycleSort(p, 0));
                break;

            case ZSHOP_AMOUNT:
                executeZShopAction(player, executable, (commerce, p, exec) -> commerce.mutateAmount(p, exec));
                break;

            case ZSHOP_AMOUNT_INPUT:
                executeZShopAction(player, executable, (commerce, p, exec) -> commerce.requestAmountInput(p));
                break;

            case ZSHOP_AMOUNT_BUY:
            case ZSHOP_CONFIRM_BUY:
                executeZShopAction(player, executable, (commerce, p, exec) -> commerce.confirmPendingBuy(p));
                break;

            case ZSHOP_AMOUNT_SELL:
            case ZSHOP_CONFIRM_SELL:
                executeZShopAction(player, executable, (commerce, p, exec) -> commerce.confirmPendingSell(p));
                break;

            case ZSHOP_AMOUNT_SELLALL:
                executeZShopAction(player, executable, (commerce, p, exec) -> commerce.sellPendingAll(p));
                break;

            case ZSHOP_BULK_BUY:
                executeZShopAction(player, executable, (commerce, p, exec) -> commerce.bulkPending(p, exec, true));
                break;

            case ZSHOP_BULK_SELL:
                executeZShopAction(player, executable, (commerce, p, exec) -> commerce.bulkPending(p, exec, false));
                break;

            case ZSHOP_BULK_BUY_MENU:
                executeZShopAction(player, executable, (commerce, p, exec) -> commerce.openBulkMenu(p, true));
                break;

            case ZSHOP_BULK_SELL_MENU:
                executeZShopAction(player, executable, (commerce, p, exec) -> commerce.openBulkMenu(p, false));
                break;

            case ZSHOP_CANCEL_PENDING:
                executeZShopAction(player, executable, (commerce, p, exec) -> commerce.cancelPending(p));
                break;

            case ZSHOP_FAVORITE_TOGGLE:
                executeZShopAction(player, executable, (commerce, p, exec) -> commerce.toggleFavoriteAction(p, exec));
                break;

            case ZSHOP_SLOT:
                executeZShopAction(player, executable, (commerce, p, exec) -> commerce.slotClick(p, "left", exec));
                break;

            case ZSHOP_SLOT_RIGHT:
                executeZShopAction(player, executable, (commerce, p, exec) -> commerce.slotClick(p, "right", exec));
                break;

            case ZSHOP_SLOT_SHIFT_LEFT:
                executeZShopAction(player, executable, (commerce, p, exec) -> commerce.slotClick(p, "shift_left", exec));
                break;

            case ZSHOP_SLOT_SHIFT_RIGHT:
                executeZShopAction(player, executable, (commerce, p, exec) -> commerce.slotClick(p, "shift_right", exec));
                break;

            case ZSHOP_SLOT_MIDDLE:
                executeZShopAction(player, executable, (commerce, p, exec) -> commerce.slotClick(p, "middle", exec));
                break;

            case BROADCAST_SOUND:
            case BROADCAST_RAW_SOUND:
            case BROADCAST_WORLD_SOUND:
            case BROADCAST_WORLD_RAW_SOUND:
            case PLAY_RAW_SOUND:
            case PLAY_SOUND:
                boolean isRaw = isRaw(actionType);

                Sound sound = null;
                String soundName = executable;
                float volume = 1;
                float pitch = 1;

                if (!executable.contains(" ")) {
                    if (!isRaw) {
                        sound = SoundUtils.getSound(executable.toUpperCase());
                    }
                } else {
                    String[] parts = executable.split(" ", 3);
                    soundName = parts[0];

                    if (!isRaw) {
                        sound = SoundUtils.getSound(parts[0].toUpperCase());
                    }

                    if (parts.length == 3) {
                        try {
                            pitch = Float.parseFloat(parts[2]);
                        } catch (final NumberFormatException exception) {
                            plugin.debug(
                                    DebugLevel.HIGHEST,
                                    Level.WARNING,
                                    "Pitch given for sound action: " + parts[2] + ", is not a valid number!"
                            );

                            plugin.printStacktrace(
                                    "Pitch given for sound action: " + parts[2] + ", is not a valid number!",
                                    exception
                            );
                        }
                    }


                    try {
                        volume = Float.parseFloat(parts[1]);
                    } catch (final NumberFormatException exception) {
                        plugin.debug(
                                DebugLevel.HIGHEST,
                                Level.WARNING,
                                "Volume given for sound action: " + parts[1] + ", is not a valid number!"
                        );

                        plugin.printStacktrace(
                                "Volume given for sound action: " + parts[1] + ", is not a valid number!",
                                exception
                        );
                    }
                }

                switch (actionType) {
                    case BROADCAST_WORLD_RAW_SOUND:
                        for (final Player broadcastTarget : player.getWorld().getPlayers()) {
                            broadcastTarget.playSound(broadcastTarget.getLocation(), soundName, volume, pitch);
                        }
                        break;

                    case BROADCAST_RAW_SOUND:
                        for (final Player broadcastTarget : Bukkit.getOnlinePlayers()) {
                            broadcastTarget.playSound(broadcastTarget.getLocation(), soundName, volume, pitch);
                        }
                        break;

                    case PLAY_RAW_SOUND:
                        player.playSound(player.getLocation(), soundName, volume, pitch);
                        break;

                    case BROADCAST_SOUND:
                        if (sound == null) {
                            plugin.debug(
                                    DebugLevel.HIGHEST,
                                    Level.WARNING,
                                    "Sound name given for sound action: " + executable + ", is not a valid sound!"
                            );
                            break;
                        }
                        for (final Player broadcastTarget : Bukkit.getOnlinePlayers()) {
                            broadcastTarget.playSound(broadcastTarget.getLocation(), sound, volume, pitch);
                        }
                        break;

                    case BROADCAST_WORLD_SOUND:
                        if (sound == null) {
                            plugin.debug(
                                    DebugLevel.HIGHEST,
                                    Level.WARNING,
                                    "Sound name given for sound action: " + executable + ", is not a valid sound!"
                            );
                            break;
                        }
                        for (final Player broadcastTarget : player.getWorld().getPlayers()) {
                            broadcastTarget.playSound(broadcastTarget.getLocation(), sound, volume, pitch);
                        }
                        break;

                    case PLAY_SOUND:
                        if (sound == null) {
                            plugin.debug(
                                    DebugLevel.HIGHEST,
                                    Level.WARNING,
                                    "Sound name given for sound action: " + executable + ", is not a valid sound!"
                            );
                            break;
                        }
                        player.playSound(player.getLocation(), sound, volume, pitch);
                        break;
                }
                break;

            default:
                break;
        }
    }

    private boolean isRaw(ActionType actionType) {
        return actionType == ActionType.PLAY_RAW_SOUND || actionType == ActionType.BROADCAST_RAW_SOUND || actionType == ActionType.BROADCAST_WORLD_RAW_SOUND;
    }

    /**
     * Functional contract for a ZaminShop commerce action: receives the bridge,
     * the acting player and the (already placeholder-parsed) executable.
     */
    private interface ZShopActionInvoker {
        void run(ZShopCommerceActions commerce, Player player, String executable);
    }

    /**
     * Runs a {@code [zshop_*]} action through the ZaminShop commerce bridge. When
     * the bridge is unavailable (engine started without the shop manager) the
     * action logs a warning instead of failing.
     */
    private void executeZShopAction(@NotNull final Player player, @NotNull final String executable, @NotNull final ZShopActionInvoker invoker) {
        final ZShopCommerceActions commerce = plugin.getZShopCommerce();
        if (commerce == null) {
            plugin.debug(DebugLevel.HIGHEST, Level.WARNING, "ZaminShop commerce is unavailable, skipping action: " + actionType.getIdentifier());
            return;
        }

        invoker.run(commerce, player, executable);
    }

    /**
     * Parses an ephemeral cooldown duration into seconds.
     * <p>
     * Accepts a plain number of seconds ({@code 30}, {@code 0.25}) or a number suffixed with
     * {@code s}, {@code m} or {@code h} ({@code 30s}, {@code 5m}, {@code 1h}).
     *
     * @return the duration in seconds, or null if it could not be parsed
     */
    private @Nullable Double parseCooldownSeconds(@NotNull final String input) {
        if (input.isEmpty()) {
            return null;
        }

        String amount = input;
        double multiplier = 1;

        switch (Character.toLowerCase(input.charAt(input.length() - 1))) {
            case 'h':
                multiplier = 3600;
                amount = input.substring(0, input.length() - 1);
                break;
            case 'm':
                multiplier = 60;
                amount = input.substring(0, input.length() - 1);
                break;
            case 's':
                amount = input.substring(0, input.length() - 1);
                break;
            default:
                break;
        }

        try {
            return Double.parseDouble(amount) * multiplier;
        } catch (final NumberFormatException exception) {
            return null;
        }
    }

}