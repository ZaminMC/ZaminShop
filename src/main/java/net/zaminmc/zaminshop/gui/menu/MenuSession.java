package net.zaminmc.zaminshop.gui.menu;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.gui.menu.model.ZRequirement;
import com.tcoded.folialib.wrapper.task.WrappedTask;
import net.zaminmc.zaminshop.service.player.PlayerData;
import net.zaminmc.zaminshop.service.recent.RecentTransactionAction;
import net.zaminmc.zaminshop.feature.shop.Shop;
import net.zaminmc.zaminshop.feature.shop.ShopManager;
import net.zaminmc.zaminshop.feature.shop.item.ShopItem;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;

public class MenuSession {
   protected Inventory inventory;
   protected Player player;
   protected PlayerData playerData;
   protected MenuType type;
   protected Shop shop;
   protected Inventory openInventory;
   protected final String sessionId;
   protected final long configSnapshotVersion;
   protected final long menuRuntimeGeneration;
   protected final long openedAt;
   protected final Map<Integer, String> slotActions;
   protected final Map<Integer, Map<String, List<String>>> configuredClickActions;
   protected final Map<Integer, Map<String, ZRequirement>> configuredClickRequirements;
   protected final Map<Integer, Map<String, Object>> configuredSlotMetadata;
   protected final Map<Integer, ShopItem> contextualShopItems;
   protected final Map<Integer, RecentTransactionAction> contextualRecentActions;
   protected final Map<Integer, String> contextualDynamicTypes;
   protected String menuId;
   protected String shopPackId;
   protected List<String> closeActions;
   protected ShopItem primaryContextShopItem;
   protected int primaryContextAmount;
   protected ShopManager.ShopAction primaryContextAction;
   protected MenuSession previousRuntimeSession;
   protected MenuBackTarget backOnCloseTarget;
   protected boolean suppressBackOnCloseForNextClose;
   protected boolean closed;
   protected WrappedTask refreshTask;

   public MenuSession(Player player, PlayerData playerData, MenuType type, Shop shop) {
      this.player = player;
      this.playerData = playerData;
      this.type = type;
      this.shop = shop;
      this.sessionId = UUID.randomUUID().toString();
      this.configSnapshotVersion = ZaminShopPlugin.getInstance() == null ? 0L : ZaminShopPlugin.getInstance().getConfigSnapshotVersion();
      this.menuRuntimeGeneration = ZaminShopPlugin.getInstance() == null ? 0L : ZaminShopPlugin.getInstance().getMenuRuntimeGeneration();
      this.openedAt = System.currentTimeMillis();
      this.slotActions = new HashMap<>();
      this.configuredClickActions = new HashMap<>();
      this.configuredClickRequirements = new HashMap<>();
      this.configuredSlotMetadata = new HashMap<>();
      this.contextualShopItems = new HashMap<>();
      this.contextualRecentActions = new HashMap<>();
      this.contextualDynamicTypes = new HashMap<>();
      this.menuId = type == null ? "" : type.name().toLowerCase();
      this.closeActions = java.util.Collections.emptyList();
      this.primaryContextAmount = 1;
      this.closed = false;
   }

   public Inventory getInventory() {
      return this.inventory;
   }

   public void setInventory(Inventory inventory) {
      this.inventory = inventory;
   }

   public Player getPlayer() {
      return this.player;
   }

   public void setPlayer(Player player) {
      this.player = player;
   }

   public PlayerData getPlayerData() {
      return this.playerData;
   }

   public void setPlayerData(PlayerData playerData) {
      this.playerData = playerData;
   }

   public MenuType getType() {
      return this.type;
   }

   public void setType(MenuType type) {
      this.type = type;
   }

   public Shop getShop() {
      return this.shop;
   }

   public void setShop(Shop shop) {
      this.shop = shop;
   }

   public Inventory getOpenInventory() {
      return this.openInventory;
   }

   public void setOpenInventory(Inventory openInventory) {
      this.openInventory = openInventory;
   }

   public String getSessionId() {
      return this.sessionId;
   }

   public long getConfigSnapshotVersion() {
      return this.configSnapshotVersion;
   }

   public long getMenuRuntimeGeneration() {
      return this.menuRuntimeGeneration;
   }

   public long getOpenedAt() {
      return this.openedAt;
   }

   public boolean isClosed() {
      return this.closed;
   }

   public void markClosed() {
      this.closed = true;
      this.cancelRefreshTask();
   }

   public void releaseRuntimeState() {
      this.cancelRefreshTask();
      this.resetActions();
      this.inventory = null;
      this.openInventory = null;
      this.player = null;
      this.playerData = null;
      this.shop = null;
      this.primaryContextShopItem = null;
      this.primaryContextAction = null;
      this.primaryContextAmount = 1;
      this.previousRuntimeSession = null;
      this.backOnCloseTarget = null;
      this.suppressBackOnCloseForNextClose = false;
   }

   public void resetActions() {
      this.slotActions.clear();
      this.configuredClickActions.clear();
      this.configuredClickRequirements.clear();
      this.configuredSlotMetadata.clear();
      this.contextualShopItems.clear();
      this.contextualRecentActions.clear();
      this.contextualDynamicTypes.clear();
   }

   public String getMenuId() {
      return this.menuId;
   }

   public void setMenuId(String menuId) {
      this.menuId = menuId == null ? "" : menuId;
   }

   public List<String> getCloseActions() {
      return this.closeActions;
   }

   public void setCloseActions(List<String> closeActions) {
      this.closeActions = closeActions == null ? java.util.Collections.emptyList() : closeActions;
   }

   public ShopItem getPrimaryContextShopItem() {
      return this.primaryContextShopItem;
   }

   public void setPrimaryContextShopItem(ShopItem primaryContextShopItem) {
      this.primaryContextShopItem = primaryContextShopItem;
   }

   public int getPrimaryContextAmount() {
      return this.primaryContextAmount;
   }

   public void setPrimaryContextAmount(int primaryContextAmount) {
      this.primaryContextAmount = Math.max(1, primaryContextAmount);
   }

   public ShopManager.ShopAction getPrimaryContextAction() {
      return this.primaryContextAction;
   }

   public void setPrimaryContextAction(ShopManager.ShopAction primaryContextAction) {
      this.primaryContextAction = primaryContextAction;
   }

   public MenuSession getPreviousRuntimeSession() {
      return this.previousRuntimeSession;
   }

   public void setPreviousRuntimeSession(MenuSession previousRuntimeSession) {
      this.previousRuntimeSession = previousRuntimeSession;
   }

   public MenuBackTarget getBackOnCloseTarget() {
      return this.backOnCloseTarget;
   }

   public void setBackOnCloseTarget(MenuBackTarget backOnCloseTarget) {
      this.backOnCloseTarget = backOnCloseTarget;
   }

   public void suppressBackOnCloseForNextClose() {
      this.suppressBackOnCloseForNextClose = true;
   }

   public boolean consumeBackOnCloseSuppression() {
      boolean suppressed = this.suppressBackOnCloseForNextClose;
      this.suppressBackOnCloseForNextClose = false;
      return suppressed;
   }

   public String getShopPackId() {
      return this.shopPackId;
   }

   public void setShopPackId(String shopPackId) {
      this.shopPackId = shopPackId == null ? "" : shopPackId;
   }

   public void registerAction(int slot, String actionId) {
      if (slot >= 0) {
         this.slotActions.put(slot, actionId);
      }
   }

   public boolean hasAction(int slot) {
      return this.slotActions.containsKey(slot) || this.contextualShopItems.containsKey(slot);
   }

   public String getActionId(int slot) {
      return (String)this.slotActions.get(slot);
   }

   public void registerConfiguredClickActions(int slot, Map<String, List<String>> actions) {
      if (slot >= 0 && actions != null && !actions.isEmpty()) {
         this.configuredClickActions.put(slot, actions);
      }
   }

   public void registerConfiguredClickRequirements(int slot, Map<String, ZRequirement> requirements) {
      if (slot >= 0 && requirements != null && !requirements.isEmpty()) {
         this.configuredClickRequirements.put(slot, requirements);
      }
   }

   public void registerConfiguredSlotMetadata(int slot, Map<String, Object> metadata) {
      if (slot >= 0 && metadata != null && !metadata.isEmpty()) {
         Map<String, Object> normalizedMetadata = new HashMap<>();

         for(Map.Entry<String, Object> entry : metadata.entrySet()) {
            if (entry.getKey() != null && entry.getValue() != null) {
               normalizedMetadata.put(normalizeMetadataKey(entry.getKey()), entry.getValue());
            }
         }

         if (!normalizedMetadata.isEmpty()) {
            this.configuredSlotMetadata.put(slot, normalizedMetadata);
         }
      }
   }

   public void registerContextShopItem(int slot, ShopItem item) {
      if (slot >= 0 && item != null) {
         this.contextualShopItems.put(slot, item);
      }
   }

   public ShopItem getContextShopItem(int slot) {
      return this.contextualShopItems.get(slot);
   }

   public void registerContextRecentAction(int slot, RecentTransactionAction action) {
      if (slot >= 0 && action != null) {
         this.contextualRecentActions.put(slot, action);
      }
   }

   public RecentTransactionAction getContextRecentAction(int slot) {
      return this.contextualRecentActions.get(slot);
   }

   public void registerContextDynamicType(int slot, String type) {
      if (slot >= 0 && type != null && !type.trim().isEmpty()) {
         this.contextualDynamicTypes.put(slot, type);
      }
   }

   public String getContextDynamicType(int slot) {
      return this.contextualDynamicTypes.get(slot);
   }

   public List<String> getConfiguredClickActions(int slot, String clickKey) {
      Map<String, List<String>> actions = this.configuredClickActions.get(slot);
      if (actions == null || actions.isEmpty()) {
         return null;
      }

      List<String> exact = actions.get(clickKey);
      if (exact != null && !exact.isEmpty()) {
         return exact;
      }

      return actions.get("click");
   }

   public ZRequirement getConfiguredClickRequirement(int slot, String clickKey) {
      Map<String, ZRequirement> requirements = this.configuredClickRequirements.get(slot);
      if (requirements == null || requirements.isEmpty()) {
         return null;
      }

      ZRequirement exact = requirements.get(clickKey);
      if (exact != null && !exact.isEmpty()) {
         return exact;
      }

      return requirements.get("click");
   }

   public boolean getConfiguredSlotFlag(int slot, String key) {
      if (key == null || key.trim().isEmpty()) {
         return false;
      }

      Map<String, Object> metadata = this.configuredSlotMetadata.get(slot);
      if (metadata == null || metadata.isEmpty()) {
         return false;
      }

      Object rawValue = metadata.get(normalizeMetadataKey(key));
      if (rawValue instanceof Boolean) {
         return (Boolean)rawValue;
      } else if (rawValue instanceof Number) {
         return ((Number)rawValue).intValue() != 0;
      } else if (rawValue instanceof String) {
         String normalized = ((String)rawValue).trim().toLowerCase(java.util.Locale.ROOT);
         return "true".equals(normalized) || "yes".equals(normalized) || "on".equals(normalized) || "1".equals(normalized);
      } else {
         return false;
      }
   }

   public boolean matchesTopInventory(Inventory inventory) {
      return this.openInventory != null && inventory != null && this.openInventory.equals(inventory);
   }

   public boolean isSnapshotValid(long configSnapshotVersion) {
      return this.configSnapshotVersion == configSnapshotVersion;
   }

   public boolean isMenuRuntimeValid(long menuRuntimeGeneration) {
      return this.menuRuntimeGeneration == menuRuntimeGeneration;
   }

   public WrappedTask getRefreshTask() {
      return this.refreshTask;
   }

   public void setRefreshTask(WrappedTask refreshTask) {
      this.cancelRefreshTask();
      this.refreshTask = refreshTask;
   }

   public void cancelRefreshTask() {
      if (this.refreshTask != null) {
         this.refreshTask.cancel();
         this.refreshTask = null;
      }
   }

   private static String normalizeMetadataKey(String key) {
      return key == null ? "" : key.trim().toLowerCase(java.util.Locale.ROOT).replace('_', '-');
   }

   public static enum MenuType {
      AMOUNT_SELECTION,
      AMOUNT_SELECTION_BULK_BUY,
      AMOUNT_SELECTION_BULK_SELL,
      SHOP,
      MAIN,
      CUSTOM,
      SEARCH_RESULTS,
      FAVORITES,
      RECENT_TRANSACTIONS,
      CURRENCY_SELECTION
   }
}
