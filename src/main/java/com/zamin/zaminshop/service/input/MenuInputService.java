package com.zamin.zaminshop.service.input;

import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.config.Lang;
import com.zamin.zaminshop.config.Settings;
import com.zamin.zaminshop.feature.shop.Shop;
import com.zamin.zaminshop.feature.shop.ShopManager;
import com.zamin.zaminshop.feature.shop.item.ShopItem;
import com.zamin.zaminshop.gui.menu.AmountSelectorMenu;
import com.zamin.zaminshop.gui.menu.CustomMenuSession;
import com.zamin.zaminshop.gui.menu.MenuSession;
import com.zamin.zaminshop.gui.menu.SearchResultsSession;
import com.zamin.zaminshop.gui.menu.ShopDirectorySession;
import com.zamin.zaminshop.gui.menu.ShopMenuSession;
import com.zamin.zaminshop.hook.economy.EconomyProvider;
import com.zamin.zaminshop.service.currency.CurrencyResolutionService;
import com.zamin.zaminshop.service.notification.NotificationKey;
import com.zamin.zaminshop.service.player.PlayerData;
import com.zamin.zaminshop.util.InventoryUtils;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.ComponentBuilder;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;

public final class MenuInputService {
   private final ZaminShopPlugin plugin;
   private final Map<UUID, InputSession> activeSessions = new ConcurrentHashMap<UUID, InputSession>();
   private final Map<UUID, Map<String, AmountInputState>> amountInputStates = new ConcurrentHashMap<UUID, Map<String, AmountInputState>>();
   private final Map<InputMode, InputBackend> backends = new ConcurrentHashMap<InputMode, InputBackend>();
   private final InputModeResolver modeResolver = new InputModeResolver();
   private final BedrockInputPolicyResolver bedrockInputPolicyResolver = new BedrockInputPolicyResolver();
   private final CurrencyResolutionService currencyResolver;
   private final FloodgateBridge floodgateBridge;
   private final Set<String> warnedBackendReasons = Collections.newSetFromMap(new ConcurrentHashMap<String, Boolean>());

   public MenuInputService(ZaminShopPlugin plugin) {
      this.plugin = plugin;
      this.currencyResolver = new CurrencyResolutionService(plugin);
      this.floodgateBridge = new FloodgateBridge(plugin);
      this.backends.put(InputMode.CHAT, new ChatInputBackend(this));
      this.backends.put(InputMode.ANVIL, new AnvilInputBackend(this));
      this.backends.put(InputMode.SIGN, new SignInputBackend(this));
      this.reportStartupAvailability();
   }

   private void reportStartupAvailability() {
      this.plugin.information("Input backends | chat available.");

      InputBackendAvailability anvilAvailability = this.backends.get(InputMode.ANVIL).availability(null);
      if (anvilAvailability.isAvailable()) {
         this.plugin.information("Input backends | anvil backend available. Live verification pending.");
      } else {
         this.warnedBackendReasons.add(InputMode.ANVIL.name() + ':' + anvilAvailability.getReasonKey());
         this.plugin.warning(anvilAvailability.getMessage());
      }

      InputBackendAvailability signAvailability = this.backends.get(InputMode.SIGN).availability(null);
      if (signAvailability.isAvailable()) {
         this.plugin.information("Input backends | sign backend available. Live verification pending.");
      } else {
         this.warnedBackendReasons.add(InputMode.SIGN.name() + ':' + signAvailability.getReasonKey());
         this.plugin.warning(signAvailability.getMessage());
      }

      if (this.floodgateBridge.isAvailable()) {
         this.plugin.information("Input backends | Floodgate detected, Bedrock sign fallback policy active.");
      }
   }

   public ZaminShopPlugin getPlugin() {
      return this.plugin;
   }

   public boolean requestSearch(Player player, PlayerData playerData, MenuSession session, String forcedMode) {
      if (player == null || playerData == null || session == null) {
         return false;
      }

      String shopPackId = session.getShopPackId();
      Shop scopeShop = session instanceof ShopMenuSession ? ((ShopMenuSession)session).getShop() : session.getShop();
      if (scopeShop == null && (shopPackId == null || shopPackId.trim().isEmpty()) && !(session instanceof ShopDirectorySession) && !(session instanceof CustomMenuSession)) {
         this.notice(player, NotificationKey.INVALID_COMMAND, Lang.MSG_SEARCH_DISABLED.toMsg());
         return false;
      }

      this.applySearchPlaceholderState(player, this.guiValue("input.search.empty-text", "&cNo search entered"));
      return this.open(new InputSession(player, playerData, session, InputPurpose.SEARCH, this.resolveRequestedMode(player, InputPurpose.SEARCH, forcedMode), scopeShop, shopPackId, null, 0));
   }

   public boolean requestAmount(Player player, PlayerData playerData, AmountSelectorMenu session, String forcedMode) {
      if (player == null || playerData == null || session == null || session.getShopItem() == null || session.getShop() == null) {
         return false;
      }

      Integer selected = this.getSelectedAmount(player, session.getShop(), session.getShopItem(), session.getActionType());
      int currentAmount = selected == null ? session.getItemAmount() : selected.intValue();
      return this.open(
         new InputSession(
            player,
            playerData,
            session,
            InputPurpose.AMOUNT,
            this.resolveRequestedMode(player, InputPurpose.AMOUNT, forcedMode),
            session.getShop(),
            session.getShopPackId(),
            session.getShopItem(),
            currentAmount
         )
      );
   }

   private boolean open(InputSession session) {
      this.cancelSession(session.getPlayer().getUniqueId(), InputCancelReason.REPLACED, false);
      this.activeSessions.put(session.getPlayer().getUniqueId(), session);
      List<InputMode> chain = this.modeResolver.resolve(session.getRequestedMode(), this.resolveConfiguredFallback(session.getPurpose())).getChain();

      for (int index = 0; index < chain.size(); index++) {
         InputMode mode = chain.get(index);
         InputBackend backend = this.backends.get(mode);
         if (backend == null) {
            continue;
         }

         InputBackendAvailability availability = backend.availability(session);
         if (!availability.isAvailable()) {
            this.warnBackendFallback(mode, availability, chain.get(Math.min(index + 1, chain.size() - 1)));
            continue;
         }

         try {
            session.setResolvedMode(mode);
            backend.open(session);
            return true;
         } catch (Exception exception) {
            this.warnBackendFailure(mode, exception, chain.get(Math.min(index + 1, chain.size() - 1)));
            backend.cancel(session, InputCancelReason.BACKEND_FAILURE);
         }
      }

      this.activeSessions.remove(session.getPlayer().getUniqueId());
      this.notice(session.getPlayer(), NotificationKey.INVALID_COMMAND, Lang.PREFIX + this.plugin.getLanguageManager().get("MSG.INPUT.SEARCH.CANCELLED"));
      return false;
   }

   public boolean handleChatMessage(Player player, String rawInput) {
      if (player == null) {
         return false;
      }

      final InputSession session = this.activeSessions.get(player.getUniqueId());
      if (session == null || session.getResolvedMode() != InputMode.CHAT) {
         return false;
      }

      if (this.isCancelledWord(rawInput, this.cancelWords(session.getPurpose()))) {
         this.cancelAndRestore(session, InputCancelReason.CANCELLED, true);
         return true;
      }

      final String submittedInput = rawInput == null ? "" : rawInput;
      ZaminShopPlugin.scheduler().runAtEntity(player, ignored -> this.submit(session, submittedInput, true));
      return true;
   }

   public boolean handleInventoryClick(InventoryClickEvent event) {
      if (event == null || !(event.getWhoClicked() instanceof Player)) {
         return false;
      }

      InputSession session = this.activeSessions.get(((Player)event.getWhoClicked()).getUniqueId());
      if (session == null || session.getResolvedMode() == null) {
         return false;
      }

      InputBackend backend = this.backends.get(session.getResolvedMode());
      return backend != null && backend.handleInventoryClick(event, session);
   }

   public boolean handleInventoryClose(InventoryCloseEvent event) {
      if (event == null || !(event.getPlayer() instanceof Player)) {
         return false;
      }

      InputSession session = this.activeSessions.get(((Player)event.getPlayer()).getUniqueId());
      if (session == null || session.getResolvedMode() == null) {
         return false;
      }

      InputBackend backend = this.backends.get(session.getResolvedMode());
      return backend != null && backend.handleInventoryClose(event, session);
   }

   public void handleInventoryOpen(InventoryOpenEvent event) {
      if (event == null || !(event.getPlayer() instanceof Player)) {
         return;
      }

      InputSession session = this.activeSessions.get(((Player)event.getPlayer()).getUniqueId());
      if (session == null) {
         return;
      }

      // Backend transitions intentionally close the source menu before opening the
      // input surface. Do not treat that intermediate open event as an external
      // inventory change or the pending session will cancel itself.
      if (session.getPlayerData() != null && session.getPlayerData().isSwitchingGui()) {
         return;
      }

      if (session.getResolvedMode() == InputMode.ANVIL && this.matchesBackendInventory(session, event.getInventory())) {
         return;
      }

      this.cancelWithoutRestore(session, InputCancelReason.CANCELLED, false);
   }

   private boolean matchesBackendInventory(InputSession session, org.bukkit.inventory.Inventory inventory) {
      if (session == null || inventory == null || session.getBackendInventory() == null) {
         return false;
      }
      if (inventory == session.getBackendInventory()) {
         return true;
      }
      return inventory.getType() == session.getBackendInventory().getType() && inventory.getHolder() == session.getBackendInventory().getHolder();
   }

   public void handlePrepareInventory(Object event) {
      Player player = this.extractPrepareInventoryPlayer(event);
      if (player == null) {
         return;
      }

      InputSession session = this.activeSessions.get(player.getUniqueId());
      if (session == null || session.getResolvedMode() != InputMode.ANVIL) {
         return;
      }
      InputBackend backend = this.backends.get(InputMode.ANVIL);
      if (backend != null) {
         backend.handlePrepareInventory(event, session);
      }
   }

   public void handlePlayerStateChange(Player player) {
      this.cancelSession(player == null ? null : player.getUniqueId(), InputCancelReason.PLAYER_STATE_CHANGED, false);
   }

   public void clearPlayer(Player player) {
      this.cancelSession(player == null ? null : player.getUniqueId(), InputCancelReason.PLAYER_LEFT, false);
   }

   public void clearPlayer(UUID playerId) {
      this.cancelSession(playerId, InputCancelReason.PLAYER_LEFT, false);
   }

   public void clearAll() {
      for (UUID playerId : new ArrayList<UUID>(this.activeSessions.keySet())) {
         this.cancelSession(playerId, InputCancelReason.PLUGIN_RELOAD, false);
      }
      this.amountInputStates.clear();
   }

   public void shutdown() {
      this.clearAll();
      for (InputBackend backend : this.backends.values()) {
         backend.shutdown();
      }
   }

   void cancelAndRestore(InputSession session, InputCancelReason reason, boolean preservePlaceholderState) {
      if (session == null) {
         return;
      }

      this.activeSessions.remove(session.getPlayer().getUniqueId(), session);
      session.markCompleted();
      InputBackend backend = this.backends.get(session.getResolvedMode());
      if (backend != null) {
         backend.cancel(session, reason);
      }
      if (session.getPurpose() == InputPurpose.SEARCH && !preservePlaceholderState) {
         this.applySearchPlaceholderState(session.getPlayer(), this.guiValue("input.search.empty-text", "&cNo search entered"));
      }
      if (reason == InputCancelReason.TIMEOUT) {
         this.notice(session.getPlayer(), NotificationKey.INVALID_COMMAND, this.cancelMessage(session));
      }
      this.restoreFromRequest(session);
   }

   void cancelWithoutRestore(InputSession session, InputCancelReason reason, boolean preservePlaceholderState) {
      if (session == null) {
         return;
      }

      this.activeSessions.remove(session.getPlayer().getUniqueId(), session);
      session.markCompleted();
      InputBackend backend = this.backends.get(session.getResolvedMode());
      if (backend != null) {
         backend.cancel(session, reason);
      }
      if (session.getPurpose() == InputPurpose.SEARCH && !preservePlaceholderState) {
         this.applySearchPlaceholderState(session.getPlayer(), this.guiValue("input.search.empty-text", "&cNo search entered"));
      }
   }

   void submit(InputSession session, String rawInput, boolean preserveChatCapture) {
      if (session == null || session.isCompleted()) {
         return;
      }
      if (!this.activeSessions.remove(session.getPlayer().getUniqueId(), session)) {
         return;
      }

      session.markCompleted();
      InputBackend backend = this.backends.get(session.getResolvedMode());
      if (backend != null) {
         backend.cancel(session, InputCancelReason.CANCELLED);
      }

      if (!this.isSourceContextStillValid(session)) {
         this.notice(session.getPlayer(), NotificationKey.INVALID_COMMAND, Lang.PREFIX + this.plugin.getLanguageManager().get("MSG.INPUT.STALE"));
         return;
      }

      if (session.getPurpose() == InputPurpose.SEARCH) {
         this.completeSearchRequest(session, rawInput);
      } else {
         this.completeAmountRequest(session, rawInput);
      }
   }

   void handleTimeout(InputSession session) {
      if (session == null || !this.activeSessions.containsKey(session.getPlayer().getUniqueId())) {
         return;
      }
      this.cancelAndRestore(session, InputCancelReason.TIMEOUT, false);
   }

   void retryWithFallback(InputSession session) {
      if (session == null) {
         return;
      }

      this.activeSessions.remove(session.getPlayer().getUniqueId(), session);
      session.markCompleted();
      InputBackend backend = this.backends.get(session.getResolvedMode());
      if (backend != null) {
         backend.cancel(session, InputCancelReason.FALLBACK);
      }
      InputMode fallbackMode = this.resolveConfiguredFallback(session.getPurpose());
      InputMode requested = fallbackMode == session.getResolvedMode() ? InputMode.CHAT : fallbackMode;
      this.open(
         new InputSession(
            session.getPlayer(),
            session.getPlayerData(),
            session.getSourceSession(),
            session.getPurpose(),
            requested,
            session.getScopeShop(),
            session.getShopPackId(),
            session.getShopItem(),
            session.getCurrentAmount()
         )
      );
   }

   public void handleMenuClosed(Player player, MenuSession session) {
      if (player == null || session == null) {
         return;
      }

      InputSession active = this.activeSessions.get(player.getUniqueId());
      if (active != null && active.getSourceSession() == session) {
         return;
      }

      this.amountInputStates.remove(player.getUniqueId());
      if (this.plugin.getPlaceholderContextService() != null) {
         this.plugin.getPlaceholderContextService().setPlayerValue(player, "input", "");
         this.plugin.getPlaceholderContextService().setPlayerValue(player, "search_input", "");
         this.plugin.getPlaceholderContextService().setPlayerValue(player, "amount_input", "");
         this.plugin.getPlaceholderContextService().setPlayerValue(player, "max", "");
         this.plugin.getPlaceholderContextService().setPlayerValue(player, "max_buyable", "");
         this.plugin.getPlaceholderContextService().setPlayerValue(player, "amount_max", "");
         this.plugin.getPlaceholderContextService().setPlayerValue(player, "cost", "");
      }
   }

   public Integer getSelectedAmount(Player player, Shop shop, ShopItem item, ShopManager.ShopAction action) {
      if (player == null || shop == null || item == null || action == null) {
         return null;
      }

      AmountInputState state = this.amountState(player.getUniqueId(), key(shop, item, action));
      return state != null && state.state == AmountInputVisualState.VALID ? Integer.valueOf(state.amount) : null;
   }

   public AmountInputView describeAmountInput(Player player, Shop shop, ShopItem item, ShopManager.ShopAction action) {
      String emptyText = this.guiValue("input.amount.empty-text", "&7None");
      String invalidText = this.guiValue("input.amount.invalid-text", "&c-1");
      String exceededText = this.guiValue("input.amount.limit-exceeded-text", "&cLimit exceeded");
      String invalidMaterial = this.guiValue("input.amount.invalid-material", "REDSTONE_BLOCK");
      String exceededMaterial = this.guiValue("input.amount.limit-exceeded-material", invalidMaterial);
      boolean useShopItemMaterial = this.guiBoolean("input.amount.switch-to-shop-item-after-valid-input", true);
      int maxAllowed = this.getMaxAllowedAmount(player, shop, item, action);
      if (player == null || shop == null || item == null || action == null) {
         return AmountInputView.empty(emptyText, invalidText, exceededText, invalidMaterial, exceededMaterial, useShopItemMaterial, maxAllowed);
      }

      AmountInputState state = this.amountState(player.getUniqueId(), key(shop, item, action));
      if (state == null) {
         return AmountInputView.empty(emptyText, invalidText, exceededText, invalidMaterial, exceededMaterial, useShopItemMaterial, maxAllowed);
      }
      if (state.state == AmountInputVisualState.INVALID) {
         return AmountInputView.invalid(invalidText, invalidMaterial, useShopItemMaterial, maxAllowed);
      }
      if (state.state == AmountInputVisualState.LIMIT_EXCEEDED) {
         return AmountInputView.limitExceeded(exceededText, exceededMaterial, useShopItemMaterial, maxAllowed);
      }
      return AmountInputView.valid(String.valueOf(state.amount), invalidMaterial, exceededMaterial, useShopItemMaterial, maxAllowed);
   }

   public int getMaxAllowedAmount(Player player, Shop shop, ShopItem item, ShopManager.ShopAction action) {
      return this.resolveAmountMax(player, shop, item, action);
   }

   private void completeSearchRequest(InputSession session, String rawInput) {
      com.zamin.zaminshop.feature.shop.ShopSearchService.SearchResponse response = this.plugin
         .getShopManager()
         .searchShopItems(
            session.getPlayer(),
            rawInput,
            session.getShopPackId(),
            session.getScopeShop() == null ? null : session.getScopeShop().getId()
         );
      if (!response.isAccepted()) {
         this.applySearchPlaceholderState(session.getPlayer(), this.guiValue("input.search.invalid-text", "&cInvalid input"));
         this.notice(session.getPlayer(), NotificationKey.SEARCH_NO_RESULTS, response.getMessage(this.plugin));
         this.restoreFromRequest(session);
         return;
      }

      this.applySearchPlaceholderState(session.getPlayer(), response.getQuery());
      this.plugin
         .getShopManager()
         .openSearchResults(
            session.getPlayer(),
            response.getQuery(),
            null,
            0,
            false,
            session.getShopPackId(),
            session.getSourceSession().getMenuId(),
            session.getScopeShop() == null ? null : session.getScopeShop().getId()
         );
   }

   private void completeAmountRequest(InputSession session, String rawInput) {
      AmountValidationResult validation = this.validateAmountInput(session, rawInput);
      int maxAllowed = this.resolveAmountMax(session);
      this.storeAmountState(session.getPlayer().getUniqueId(), key(session.getScopeShop(), session.getShopItem(), session.action()), validation.state);
      if (this.plugin.getPlaceholderContextService() != null) {
         String value = validation.state.state == AmountInputVisualState.VALID
            ? String.valueOf(validation.state.amount)
            : validation.state.state == AmountInputVisualState.LIMIT_EXCEEDED
               ? this.guiValue("input.amount.limit-exceeded-text", "&cLimit exceeded")
               : this.guiValue("input.amount.invalid-text", "&c-1");
         this.plugin.getPlaceholderContextService().setPlayerValue(session.getPlayer(), "amount_input", value);
         this.plugin.getPlaceholderContextService().setPlayerValue(session.getPlayer(), "max", String.valueOf(maxAllowed));
         this.plugin.getPlaceholderContextService().setPlayerValue(session.getPlayer(), "max_buyable", String.valueOf(maxAllowed));
         this.plugin.getPlaceholderContextService().setPlayerValue(session.getPlayer(), "amount_max", String.valueOf(maxAllowed));
      }

      AmountSelectorMenu amountSession = (AmountSelectorMenu)session.getSourceSession();
      if (validation.state.state == AmountInputVisualState.VALID) {
         amountSession.setItemAmount(session.getPlayerData(), validation.state.amount);
      } else {
         this.notice(session.getPlayer(), NotificationKey.INVALID_COMMAND, validation.message);
         amountSession.refreshDisplay();
      }
      InventoryUtils.openInventory(session.getPlayer(), session.getPlayerData(), amountSession.getInventory(), amountSession);
   }

   private AmountValidationResult validateAmountInput(InputSession session, String rawInput) {
      String trimmed = this.normalizeInput(rawInput);
      if (trimmed.isEmpty()) {
         return new AmountValidationResult(AmountInputState.invalid(), this.plugin.getLanguageManager().get("MSG.INPUT.AMOUNT.INVALID"));
      }

      long parsed;
      try {
         if (!trimmed.matches("[0-9]+")) {
            throw new NumberFormatException("non-digit");
         }
         parsed = Long.parseLong(trimmed);
      } catch (NumberFormatException exception) {
         return new AmountValidationResult(AmountInputState.invalid(), this.plugin.getLanguageManager().get("MSG.INPUT.AMOUNT.INVALID"));
      }

      int maxAllowed = this.resolveAmountMax(session);
      if (parsed < 1L) {
         return new AmountValidationResult(AmountInputState.invalid(), this.plugin.getLanguageManager().get("MSG.INPUT.AMOUNT.INVALID"));
      }
      if (parsed > (long)maxAllowed) {
         return new AmountValidationResult(AmountInputState.limitExceeded(maxAllowed), this.plugin.getLanguageManager().get("MSG.INPUT.AMOUNT.LIMIT_EXCEEDED").replace("%max%", String.valueOf(maxAllowed)));
      }

      return new AmountValidationResult(AmountInputState.valid((int)parsed), null);
   }

   private int resolveAmountMax(InputSession session) {
      return session == null ? 1 : this.resolveAmountMax(session.getPlayer(), session.getScopeShop(), session.getShopItem(), session.action());
   }

   private int resolveAmountMax(Player player, Shop shop, ShopItem item, ShopManager.ShopAction action) {
      if (item == null) {
         return 1;
      }
      if (item.getType() == com.zamin.zaminshop.feature.shop.item.ShopItemType.PERMISSION || item.getType() == com.zamin.zaminshop.feature.shop.item.ShopItemType.ENCHANTMENT) {
         return 1;
      }
      if (action == ShopManager.ShopAction.SELL) {
         return Math.max(
            1,
            com.zamin.zaminshop.util.InventoryUtils.getPlayersItemAmount(
               player,
               item.getItem(),
               item.isCompareMeta(),
               item.isCompareModel(),
               item.isCompareDamage(),
               item.isCompareNbt(),
               item.isCompareRepairCost(),
               com.zamin.zaminshop.config.Settings.sellAllExcludeArmorSlots,
               com.zamin.zaminshop.config.Settings.sellAllExcludeOffHand && com.zamin.zaminshop.util.NmsUtils.isNmsVersionAtLeast(com.zamin.zaminshop.util.NmsVersion.v1_9)
            )
         );
      }

      int configuredMin = Math.max(1, (int)this.guiLong("input.amount.min", 1L));
      String configuredMax = this.guiValue("input.amount.max", "AUTO");
      if (!"AUTO".equalsIgnoreCase(configuredMax)) {
         try {
            return Math.max(configuredMin, Integer.parseInt(configuredMax.trim()));
         } catch (NumberFormatException ignored) {
         }
      }

      return Math.max(configuredMin, this.resolveAutomaticBuyAmountMax(player, shop, item, action));
   }

   private int resolveAutomaticBuyAmountMax(Player player, Shop shop, ShopItem item, ShopManager.ShopAction action) {
      int fallbackMax = this.resolveFallbackAutoMax(item);
      if (player == null || shop == null || action != ShopManager.ShopAction.BUY) {
         return fallbackMax;
      }

      String selectedProviderId = this.plugin.getCurrencySelectionService() == null ? null : this.plugin.getCurrencySelectionService().getSelectedProvider(player, item, action);
      CurrencyResolutionService.ResolvedCurrency resolvedCurrency = this.currencyResolver.resolve(item, action, selectedProviderId);
      String providerId = resolvedCurrency == null ? selectedProviderId : resolvedCurrency.getProviderId();
      EconomyProvider provider = resolvedCurrency == null ? null : resolvedCurrency.getProvider();
      if (provider == null && shop.getEconomyProvider() != null) {
         provider = shop.getEconomyProvider();
         if (providerId == null || providerId.trim().isEmpty()) {
            providerId = this.plugin.getEconomyManager() == null ? "" : this.plugin.getEconomyManager().getProviderId(provider);
         }
      }

      if (provider == null) {
         return fallbackMax;
      }

      double balance;
      try {
         balance = provider.getBalance(player);
      } catch (RuntimeException exception) {
         return fallbackMax;
      }

      if (!Double.isFinite(balance) || balance <= 0.0D) {
         return fallbackMax;
      }

      int pricingUnit = Math.max(1, item.getOriginalStackSize());
      double unitBundlePrice = this.currencyResolver.resolvePrice(item, action, player, pricingUnit, providerId);
      if (!Double.isFinite(unitBundlePrice) || unitBundlePrice <= 0.0D) {
         return fallbackMax;
      }

      long estimatedUpperBound = (long)Math.floor(balance / unitBundlePrice) * (long)pricingUnit;
      if (estimatedUpperBound < 1L) {
         return fallbackMax;
      }

      int low = 1;
      int high = (int)Math.min((long)Integer.MAX_VALUE, Math.max((long)fallbackMax, estimatedUpperBound + (long)pricingUnit));
      while(low < high) {
         int mid = low + (high - low + 1) / 2;
         double price = this.currencyResolver.resolvePrice(item, action, player, mid, providerId);
         if (Double.isFinite(price) && price <= balance) {
            low = mid;
         } else {
            high = mid - 1;
         }
      }

      return Math.max(1, low);
   }

   private int resolveFallbackAutoMax(ShopItem item) {
      if (item == null) {
         return 1;
      }
      if (item.getType() == com.zamin.zaminshop.feature.shop.item.ShopItemType.COMMAND) {
         return Math.max(1, item.getCommandsLimit() > 0 ? item.getCommandsLimit() : Math.max(1, item.getOriginalStackSize()));
      }
      return Math.max(1, Math.max(item.getMaxStackSize(), item.getOriginalStackSize()));
   }

   private void restoreFromRequest(InputSession session) {
      if (session == null) {
         return;
      }
      if (!this.isSourceContextStillValid(session)) {
         return;
      }

      if (session.getSourceSession() instanceof AmountSelectorMenu) {
         AmountSelectorMenu menu = (AmountSelectorMenu)session.getSourceSession();
         menu.refreshDisplay();
         InventoryUtils.openInventory(session.getPlayer(), session.getPlayerData(), menu.getInventory(), menu);
         return;
      }

      if (session.getSourceSession() instanceof ShopMenuSession) {
         ShopMenuSession shopSession = (ShopMenuSession)session.getSourceSession();
         this.plugin.getShopManager().openShopMenu(session.getPlayer(), shopSession.getShop(), shopSession.getCurrentPage(), false, shopSession);
         return;
      }

      if (session.getSourceSession() instanceof CustomMenuSession) {
         CustomMenuSession customSession = (CustomMenuSession)session.getSourceSession();
         this.plugin.getShopManager().openConfiguredMenu(session.getPlayer(), customSession.getMenuId(), customSession.getPreviousMenuId(), customSession);
         return;
      }

      if (session.getSourceSession() instanceof SearchResultsSession) {
         SearchResultsSession searchSession = (SearchResultsSession)session.getSourceSession();
         this.plugin
            .getShopManager()
            .openSearchResults(
               session.getPlayer(),
               searchSession.getQuery(),
               searchSession.getSortMode(),
               searchSession.getPage(),
               searchSession.isCompactMode(),
               searchSession.getShopPackId(),
               searchSession.getPreviousMenuId(),
               searchSession.getScopeShopId()
            );
         return;
      }

      if (session.getShopPackId() != null && !session.getShopPackId().trim().isEmpty()) {
         this.plugin.getShopManager().openShopPackMain(session.getPlayer(), session.getShopPackId(), false, null);
         return;
      }

      this.plugin.getShopManager().openShopDirectory(session.getPlayer());
   }

   private boolean isSourceContextStillValid(InputSession session) {
      MenuSession source = session.getSourceSession();
      if (source == null) {
         return false;
      }
      return source.getConfigSnapshotVersion() == session.getSourceConfigSnapshotVersion()
         && source.getMenuRuntimeGeneration() == session.getSourceMenuRuntimeGeneration()
         && source.getSessionId().equals(session.getSourceSessionId())
         && source.isSnapshotValid(this.plugin.getConfigSnapshotVersion())
         && source.isMenuRuntimeValid(this.plugin.getMenuRuntimeGeneration());
   }

   private void cancelSession(UUID playerId, InputCancelReason reason, boolean preservePlaceholderState) {
      if (playerId == null) {
         return;
      }

      InputSession session = this.activeSessions.remove(playerId);
      if (session == null) {
         return;
      }

      session.markCompleted();
      InputBackend backend = this.backends.get(session.getResolvedMode());
      if (backend != null) {
         backend.cancel(session, reason);
      }
      if (session.getPurpose() == InputPurpose.SEARCH && !preservePlaceholderState) {
         this.applySearchPlaceholderState(session.getPlayer(), this.guiValue("input.search.empty-text", "&cNo search entered"));
      }
   }

   private void warnBackendFallback(InputMode mode, InputBackendAvailability availability, InputMode fallbackMode) {
      if (availability == null || availability.isAvailable()) {
         return;
      }

      String key = mode.name() + ':' + availability.getReasonKey();
      if (this.warnedBackendReasons.add(key)) {
         this.plugin.warning(availability.getMessage());
      }
      if (Settings.debug && availability.getCause() != null) {
         this.plugin.debug("Input backend " + mode.name() + " failed availability check: " + availability.getCause().getClass().getSimpleName());
      }
   }

   private void warnBackendFailure(InputMode mode, Exception exception, InputMode fallbackMode) {
      String key = mode.name() + ":open-failure";
      if (this.warnedBackendReasons.add(key)) {
         this.plugin.warning(mode.name() + " input failed to open. Falling back to " + fallbackMode.name() + '.');
      }
      if (Settings.debug) {
         this.plugin.debug("Input backend " + mode.name() + " open failure: " + exception.getClass().getSimpleName() + " | " + exception.getMessage());
      }
   }

   private InputMode resolveRequestedMode(Player player, InputPurpose purpose, String forcedMode) {
      InputMode requestedMode;
      if (forcedMode != null && !forcedMode.trim().isEmpty()) {
         requestedMode = InputMode.fromConfig(forcedMode, InputMode.CHAT);
      } else {
         String configuredDefault = purpose == InputPurpose.SEARCH ? this.guiValue("input.search.default-mode", "SIGN") : this.guiValue("input.amount.default-mode", "SIGN");
         requestedMode = InputMode.fromConfig(configuredDefault, InputMode.CHAT);
      }

      if (requestedMode != InputMode.SIGN || !this.floodgateBridge.isBedrockPlayer(player)) {
         return requestedMode;
      }

      BedrockInputPolicy policy = BedrockInputPolicy.fromConfig(this.guiValue("input.sign.bedrock-policy", "FALLBACK"), BedrockInputPolicy.FALLBACK);
      InputMode resolvedMode = this.bedrockInputPolicyResolver.resolveRequestedMode(
         requestedMode,
         this.resolveConfiguredFallback(purpose),
         policy,
         true
      );
      if (Settings.debug && resolvedMode != requestedMode && player != null) {
         this.plugin.debug("Input sign | Bedrock player " + player.getName() + " using " + resolvedMode.name() + " by policy " + policy.name() + '.');
      }
      return resolvedMode;
   }

   private InputMode resolveConfiguredFallback(InputPurpose purpose) {
      return InputMode.fromConfig(this.guiValue(purpose == InputPurpose.SEARCH ? "input.search.fallback-mode" : "input.amount.fallback-mode", "CHAT"), InputMode.CHAT);
   }

   long chatTimeoutSeconds() {
      return Math.max(5L, this.guiLong("input.chat.timeout-seconds", 30L));
   }

   boolean submitOnAnvilCloseWithText() {
      return this.guiBoolean("input.anvil.submit-on-close-with-text", false);
   }

   String inputTitle(InputSession session) {
      String configured = session.getPurpose() == InputPurpose.SEARCH ? this.guiValue("input.anvil.title.search", "&8Search") : this.guiValue("input.anvil.title.amount", "&8Amount");
      return configured == null ? "" : org.bukkit.ChatColor.translateAlternateColorCodes('&', configured);
   }

   String defaultAnvilText(InputSession session) {
      if (session.getPurpose() == InputPurpose.SEARCH) {
         return this.guiValue("input.anvil.initial-text.search", "Search");
      }
      return String.valueOf(Math.max(1, session.getCurrentAmount()));
   }

   List<String> cancelWords(InputPurpose purpose) {
      List<String> configured = this.guiStringList(purpose == InputPurpose.SEARCH ? "input.search.cancel-words" : "input.amount.cancel-words");
      return configured.isEmpty() ? Arrays.asList("cancel", "stop") : configured;
   }

   String promptMessage(InputSession session) {
      return Lang.PREFIX + this.plugin.getLanguageManager().get(session.getPurpose() == InputPurpose.SEARCH ? "MSG.INPUT.SEARCH.PROMPT" : "MSG.INPUT.AMOUNT.PROMPT");
   }

   void sendChatPrompt(InputSession session) {
      if (session == null || session.getPlayer() == null) {
         return;
      }

      Player player = session.getPlayer();
      this.notice(player, NotificationKey.INVALID_COMMAND, this.promptMessage(session));
      String seed = session.getPurpose() == InputPurpose.SEARCH ? this.guiValue("input.chat.initial-text.search", "") : String.valueOf(Math.max(1, session.getCurrentAmount()));
      if (seed == null || seed.trim().isEmpty()) {
         return;
      }

      // Minecraft has no stable cross-version packet for forcing the chat box
      // open, so the fallback is a clickable suggestion that opens the chat bar
      // with editable text when the client supports it.
      player.spigot().sendMessage(
         new ComponentBuilder(org.bukkit.ChatColor.YELLOW + "Click here to type.")
            .event(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, seed))
            .create()
      );
   }

   String cancelMessage(InputSession session) {
      return Lang.PREFIX + this.plugin.getLanguageManager().get(session.getPurpose() == InputPurpose.SEARCH ? "MSG.INPUT.SEARCH.CANCELLED" : "MSG.INPUT.AMOUNT.CANCELLED");
   }

   boolean isCancelledWord(String input, List<String> cancelWords) {
      if (input == null) {
         return false;
      }

      String normalized = input.trim().toLowerCase(Locale.ROOT);
      return !normalized.isEmpty() && cancelWords.contains(normalized);
   }

   void applySearchPlaceholderState(Player player, String value) {
      if (this.plugin.getPlaceholderContextService() == null || player == null) {
         return;
      }

      this.plugin.getPlaceholderContextService().setPlayerValue(player, "search_input", value);
   }

   void detachSourceMenu(InputSession session) {
      if (session == null || session.getPlayerData() == null) {
         return;
      }

      MenuSession sourceSession = session.getSourceSession();
      if (sourceSession != null) {
         sourceSession.cancelRefreshTask();
         sourceSession.setOpenInventory(null);
      }
      session.getPlayerData().setOpenMenu(null);
      session.getPlayerData().setSwitchingGui(true);
   }

   void finishBackendTransition(InputSession session) {
      if (session == null || session.getPlayerData() == null) {
         return;
      }

      ZaminShopPlugin.scheduler().runAtEntityLater(session.getPlayer(), ignored -> session.getPlayerData().setSwitchingGui(false), 1L);
   }

   void notice(Player player, NotificationKey key, String message) {
      if (this.plugin.getNotificationService() != null) {
         this.plugin.getNotificationService().send(player, key, message);
      } else if (player != null && message != null && !message.isEmpty()) {
         player.sendMessage(com.zamin.zaminshop.util.ChatUtils.fixColors(message));
      }
   }

   org.bukkit.Material matchMaterial(String preferred, org.bukkit.Material fallback) {
      try {
         return org.bukkit.Material.valueOf(preferred);
      } catch (IllegalArgumentException ignored) {
         return fallback;
      }
   }

   String guiValue(String path, String fallback) {
      return this.plugin.getConfigGuiSettings() == null || this.plugin.getConfigGuiSettings().getConfig() == null
         ? fallback
         : this.plugin.getConfigGuiSettings().getConfig().getString(path, fallback);
   }

   boolean guiBoolean(String path, boolean fallback) {
      return this.plugin.getConfigGuiSettings() == null || this.plugin.getConfigGuiSettings().getConfig() == null
         ? fallback
         : this.plugin.getConfigGuiSettings().getConfig().getBoolean(path, fallback);
   }

   long guiLong(String path, long fallback) {
      return this.plugin.getConfigGuiSettings() == null || this.plugin.getConfigGuiSettings().getConfig() == null
         ? fallback
         : this.plugin.getConfigGuiSettings().getConfig().getLong(path, fallback);
   }

   List<String> guiStringList(String path) {
      if (this.plugin.getConfigGuiSettings() == null || this.plugin.getConfigGuiSettings().getConfig() == null) {
         return Collections.emptyList();
      }
      List<String> values = this.plugin.getConfigGuiSettings().getConfig().getStringList(path);
      if (values == null || values.isEmpty()) {
         return Collections.emptyList();
      }
      List<String> normalized = new ArrayList<String>();
      for (String value : values) {
         if (value != null && !value.trim().isEmpty()) {
            normalized.add(value.trim().toLowerCase(Locale.ROOT));
         }
      }
      return normalized;
   }

   String normalizeInput(String value) {
      return value == null ? "" : value.trim().replaceAll("\\s+", " ");
   }

   InputSession activeSession(UUID playerId) {
      return playerId == null ? null : this.activeSessions.get(playerId);
   }

   private Player extractPrepareInventoryPlayer(Object event) {
      if (event == null) {
         return null;
      }

      try {
         Object view = event.getClass().getMethod("getView").invoke(event);
         if (view == null) {
            return null;
         }

         Object player = view.getClass().getMethod("getPlayer").invoke(view);
         return player instanceof Player ? (Player)player : null;
      } catch (ReflectiveOperationException ignored) {
         return null;
      }
   }

   private void storeAmountState(UUID playerId, String key, AmountInputState state) {
      Map<String, AmountInputState> states = this.amountInputStates.computeIfAbsent(playerId, ignored -> new ConcurrentHashMap<String, AmountInputState>());
      states.put(key, state);
   }

   private AmountInputState amountState(UUID playerId, String key) {
      Map<String, AmountInputState> states = this.amountInputStates.get(playerId);
      return states == null ? null : states.get(key);
   }

   private static String key(Shop shop, ShopItem item, ShopManager.ShopAction action) {
      String shopId = shop == null ? "" : shop.getId().toLowerCase(Locale.ROOT);
      String itemId = item == null ? "" : item.getId().toLowerCase(Locale.ROOT);
      String actionId = action == null ? "" : action.name().toLowerCase(Locale.ROOT);
      return shopId + "|" + itemId + "|" + actionId;
   }

   public static final class AmountInputView {
      private final String displayValue;
      private final AmountInputVisualState state;
      private final String invalidMaterial;
      private final String limitExceededMaterial;
      private final boolean useShopItemMaterial;
      private final int maxAllowed;

      private AmountInputView(String displayValue, AmountInputVisualState state, String invalidMaterial, String limitExceededMaterial, boolean useShopItemMaterial, int maxAllowed) {
         this.displayValue = displayValue == null ? "" : displayValue;
         this.state = state == null ? AmountInputVisualState.EMPTY : state;
         this.invalidMaterial = invalidMaterial == null ? "REDSTONE_BLOCK" : invalidMaterial;
         this.limitExceededMaterial = limitExceededMaterial == null ? this.invalidMaterial : limitExceededMaterial;
         this.useShopItemMaterial = useShopItemMaterial;
         this.maxAllowed = Math.max(1, maxAllowed);
      }

      public static AmountInputView empty(String emptyText, String invalidText, String exceededText, String invalidMaterial, String exceededMaterial, boolean useShopItemMaterial, int maxAllowed) {
         return new AmountInputView(emptyText, AmountInputVisualState.EMPTY, invalidMaterial, exceededMaterial, useShopItemMaterial, maxAllowed);
      }

      public static AmountInputView invalid(String invalidText, String invalidMaterial, boolean useShopItemMaterial, int maxAllowed) {
         return new AmountInputView(invalidText, AmountInputVisualState.INVALID, invalidMaterial, invalidMaterial, useShopItemMaterial, maxAllowed);
      }

      public static AmountInputView limitExceeded(String exceededText, String exceededMaterial, boolean useShopItemMaterial, int maxAllowed) {
         return new AmountInputView(exceededText, AmountInputVisualState.LIMIT_EXCEEDED, exceededMaterial, exceededMaterial, useShopItemMaterial, maxAllowed);
      }

      public static AmountInputView valid(String value, String invalidMaterial, String exceededMaterial, boolean useShopItemMaterial, int maxAllowed) {
         return new AmountInputView(value, AmountInputVisualState.VALID, invalidMaterial, exceededMaterial, useShopItemMaterial, maxAllowed);
      }

      public String getDisplayValue() {
         return this.displayValue;
      }

      public boolean isValid() {
         return this.state == AmountInputVisualState.VALID;
      }

      public boolean isInvalid() {
         return this.state == AmountInputVisualState.INVALID;
      }

      public boolean isLimitExceeded() {
         return this.state == AmountInputVisualState.LIMIT_EXCEEDED;
      }

      public boolean isEmpty() {
         return this.state == AmountInputVisualState.EMPTY;
      }

      public AmountInputVisualState getState() {
         return this.state;
      }

      public String getInvalidMaterial() {
         return this.invalidMaterial;
      }

      public String getLimitExceededMaterial() {
         return this.limitExceededMaterial;
      }

      public boolean shouldUseShopItemMaterial() {
         return this.useShopItemMaterial;
      }

      public int getMaxAllowed() {
         return this.maxAllowed;
      }
   }

   private static final class AmountInputState {
      private final AmountInputVisualState state;
      private final int amount;

      private AmountInputState(AmountInputVisualState state, int amount) {
         this.state = state;
         this.amount = amount;
      }

      private static AmountInputState valid(int amount) {
         return new AmountInputState(AmountInputVisualState.VALID, amount);
      }

      private static AmountInputState invalid() {
         return new AmountInputState(AmountInputVisualState.INVALID, 0);
      }

      private static AmountInputState limitExceeded(int maxAllowed) {
         return new AmountInputState(AmountInputVisualState.LIMIT_EXCEEDED, Math.max(1, maxAllowed));
      }
   }

   private static final class AmountValidationResult {
      private final AmountInputState state;
      private final String message;

      private AmountValidationResult(AmountInputState state, String message) {
         this.state = state;
         this.message = message;
      }
   }

   public static enum AmountInputVisualState {
      EMPTY,
      INVALID,
      LIMIT_EXCEEDED,
      VALID;
   }
}
