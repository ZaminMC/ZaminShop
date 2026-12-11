package net.zaminmc.zaminshop.service.blocklink;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.config.Settings;
import net.zaminmc.zaminshop.config.settings.BlockLinkSettings;
import net.zaminmc.zaminshop.feature.shop.Shop;
import net.zaminmc.zaminshop.feature.shop.ShopPackDefinition;
import net.zaminmc.zaminshop.security.permission.PermissionManager;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.event.block.Action;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

/**
 * Owns persisted block links and short-lived administrator link sessions.
 */
public final class BlockLinkService {
   private final ZaminShopPlugin plugin;
   private final File storageFile;
   private final Map<BlockPosition, String> links = new LinkedHashMap<BlockPosition, String>();
   private final Map<UUID, PendingLink> pending = new ConcurrentHashMap<UUID, PendingLink>();
   private boolean enabled;
   private boolean cancelInteraction;
   private boolean requireUsePermission;
   private boolean allowLeftClickInfo;
   private boolean preventBreaking;
   private boolean removeOnBreak;
   private boolean openOnLeftClick;
   private boolean openOnRightClick;
   private String usePermission;
   private long timeoutMillis;

   public BlockLinkService(ZaminShopPlugin plugin) {
      this.plugin = plugin;
      this.storageFile = new File(plugin.getDataFolder(), "block-links.yml");
   }

   public void reload() {
      this.pending.clear();
      this.links.clear();
      BlockLinkSettings snapshot = Settings.getSnapshot() == null ? null : Settings.getSnapshot().getBlockLinkSettings();
      if (snapshot != null) {
         this.enabled = snapshot.isEnabled();
         this.cancelInteraction = snapshot.isCancelVanillaInteraction();
         this.requireUsePermission = snapshot.isRequirePermissionToUse();
         this.allowLeftClickInfo = snapshot.isAllowLeftClickInfo();
         this.preventBreaking = snapshot.isPreventBreakingLinkedBlocks();
         this.removeOnBreak = snapshot.isRemoveLinkIfBlockBreaks();
         List<String> openActions = snapshot.getOpenActions();
         this.openOnLeftClick = containsAction(openActions, "LEFT_CLICK");
         this.openOnRightClick = openActions.isEmpty() || containsAction(openActions, "RIGHT_CLICK");
         this.usePermission = snapshot.getPermission();
         this.timeoutMillis = Math.max(1L, snapshot.getLinkToolTimeoutSeconds()) * 1000L;
      } else {
         ConfigurationSection config = this.plugin.getConfigMain().getConfig().getConfigurationSection("block-links");
         this.enabled = config == null || config.getBoolean("enabled", true);
         this.cancelInteraction = config == null || config.getBoolean("cancel-vanilla-interaction", true);
         this.requireUsePermission = config != null && config.getBoolean("require-permission-to-use", false);
         this.allowLeftClickInfo = config == null || config.getBoolean("allow-left-click-info", true);
         this.preventBreaking = config == null || config.getBoolean("prevent-breaking-linked-blocks", true);
         this.removeOnBreak = config != null && config.getBoolean("remove-link-if-block-breaks", false);
         List<String> openActions = config == null ? Collections.<String>emptyList() : config.getStringList("open-actions");
         this.openOnLeftClick = containsAction(openActions, "LEFT_CLICK");
         this.openOnRightClick = openActions.isEmpty() || containsAction(openActions, "RIGHT_CLICK");
         this.usePermission = config == null ? "zaminshop.player.block-links" : config.getString("permission", "zaminshop.player.block-links");
         this.timeoutMillis = Math.max(1L, config == null ? 60L : config.getLong("link-tool-timeout-seconds", 60L)) * 1000L;
      }

      if (!this.storageFile.isFile()) {
         return;
      }
      YamlConfiguration data = YamlConfiguration.loadConfiguration(this.storageFile);
      for(Map<?, ?> entry : data.getMapList("links")) {
         Object positionValue = entry.get("position");
         Object targetValue = entry.get("target");
         if (positionValue == null || targetValue == null) {
            continue;
         }
         try {
            String target = String.valueOf(targetValue);
            this.links.put(BlockPosition.parse(String.valueOf(positionValue)), target);
            if (!this.targetExists(target)) {
               this.plugin.warning("Block link '" + positionValue + "' points to missing shop target '" + target + "'.");
            }
         } catch (IllegalArgumentException exception) {
            this.plugin.warning("Ignored invalid block link position '" + positionValue + "'.");
         }
      }
   }

   public boolean isEnabled() {
      return this.enabled;
   }

   public boolean shouldCancelInteraction() {
      return this.cancelInteraction;
   }

   public boolean shouldPreventBreaking() {
      return this.preventBreaking;
   }

   public boolean shouldShowLeftClickInfo() {
      return this.allowLeftClickInfo;
   }

   public boolean shouldShowDebugInfo(Player player) {
      return Settings.debug && player != null && (
         PermissionManager.hasPermission(player, "zaminshop.admin.*")
            || PermissionManager.hasPermission(player, "zaminshop.admin.block-links.add")
            || PermissionManager.hasPermission(player, "zaminshop.admin.block-links.remove")
            || PermissionManager.hasPermission(player, "zaminshop.admin.block-links.list")
            || PermissionManager.hasPermission(player, "zaminshop.admin.block-links.clear")
      );
   }

   public boolean shouldRemoveOnBreak() {
      return this.removeOnBreak;
   }

   public boolean shouldOpenOn(Action action) {
      if (action == Action.LEFT_CLICK_BLOCK) {
         return this.openOnLeftClick;
      }
      if (action == Action.RIGHT_CLICK_BLOCK) {
         return this.openOnRightClick;
      }
      return false;
   }

   public String getTarget(BlockPosition position) {
      return this.links.get(position);
   }

   public boolean canUse(Player player) {
      return !this.requireUsePermission || PermissionManager.hasPermission(player, this.usePermission);
   }

   public void beginAdd(Player player, String shopTarget) {
      this.pruneExpiredPending();
      this.pending.put(player.getUniqueId(), new PendingLink(PendingAction.ADD, shopTarget, System.currentTimeMillis() + this.timeoutMillis));
   }

   public void beginRemove(Player player) {
      this.pruneExpiredPending();
      this.pending.put(player.getUniqueId(), new PendingLink(PendingAction.REMOVE, null, System.currentTimeMillis() + this.timeoutMillis));
   }

   public boolean hasPending(Player player) {
      return this.getPending(player) != null;
   }

   public LinkResult applyPending(Player player, BlockPosition position) {
      PendingLink pendingLink = this.getPending(player);
      if (pendingLink == null) {
         return LinkResult.NONE;
      }
      this.pending.remove(player.getUniqueId());
      if (pendingLink.action == PendingAction.ADD) {
         if (this.links.containsKey(position)) {
            return LinkResult.ALREADY_EXISTS;
         }
         this.links.put(position, pendingLink.target);
         this.save();
         return LinkResult.ADDED;
      }
      if (this.links.remove(position) == null) {
         return LinkResult.NOT_FOUND;
      }
      this.save();
      return LinkResult.REMOVED;
   }

   public boolean remove(BlockPosition position) {
      boolean removed = this.links.remove(position) != null;
      if (removed) {
         this.save();
      }
      return removed;
   }

   public int clear(String target) {
      int before = this.links.size();
      this.links.entrySet().removeIf(entry -> entry.getValue().equalsIgnoreCase(target));
      int removed = before - this.links.size();
      if (removed > 0) {
         this.save();
      }
      return removed;
   }

   public List<String> list(String target) {
      List<String> positions = new ArrayList<String>();
      for(Map.Entry<BlockPosition, String> entry : this.links.entrySet()) {
         if (target == null || target.trim().isEmpty() || entry.getValue().equalsIgnoreCase(target)) {
            positions.add(entry.getValue() + " @ " + this.formatPosition(entry.getKey()));
         }
      }
      return Collections.unmodifiableList(positions);
   }

   public List<BlockLinkEntry> listEntries(String target) {
      List<BlockLinkEntry> entries = new ArrayList<BlockLinkEntry>();
      for (Map.Entry<BlockPosition, String> entry : this.links.entrySet()) {
         if (target == null || target.trim().isEmpty() || entry.getValue().equalsIgnoreCase(target)) {
            entries.add(new BlockLinkEntry(entry.getKey(), entry.getValue()));
         }
      }
      return Collections.unmodifiableList(entries);
   }

   public boolean targetExists(String target) {
      if (this.plugin.getShopManager().getShopPack(target) != null) {
         return true;
      }
      for(Shop shop : this.plugin.getShopManager().shops) {
         if (shop.getId().equalsIgnoreCase(target) || shop.getLocalId().equalsIgnoreCase(target)) {
            return true;
         }
      }
      return false;
   }

   public boolean open(Player player, String target) {
      ShopPackDefinition pack = this.plugin.getShopManager().getShopPack(target);
      if (pack != null) {
         this.plugin.getShopManager().openShopPackMain(player, pack.getId(), false, null);
         return true;
      }
      for(Shop shop : this.plugin.getShopManager().shops) {
         if (shop.getId().equalsIgnoreCase(target) || shop.getLocalId().equalsIgnoreCase(target)) {
            this.plugin.getShopManager().openShopMenu(player, shop, false);
            return true;
         }
      }
      return false;
   }

   public void clearPlayer(Player player) {
      if (player != null) {
         this.pending.remove(player.getUniqueId());
      }
   }

   public boolean cancel(Player player) {
      return player != null && this.pending.remove(player.getUniqueId()) != null;
   }

   public void clearAllPending() {
      this.pending.clear();
   }

   private PendingLink getPending(Player player) {
      PendingLink value = this.pending.get(player.getUniqueId());
      if (value != null && value.expiresAt < System.currentTimeMillis()) {
         this.pending.remove(player.getUniqueId());
         return null;
      }
      return value;
   }

   private void pruneExpiredPending() {
      long now = System.currentTimeMillis();
      this.pending.entrySet().removeIf(entry -> entry.getValue().expiresAt < now);
   }

   private String formatPosition(BlockPosition position) {
      return position.getWorldName() + " " + position.getX() + " " + position.getY() + " " + position.getZ();
   }

   private static boolean containsAction(List<String> values, String action) {
      if (values == null) {
         return false;
      }
      for (String value : values) {
         if (action.equalsIgnoreCase(String.valueOf(value).replace('-', '_').trim())) {
            return true;
         }
      }
      return false;
   }

   private void save() {
      YamlConfiguration data = new YamlConfiguration();
      List<Map<String, String>> stored = new ArrayList<Map<String, String>>();
      for(Map.Entry<BlockPosition, String> entry : this.links.entrySet()) {
         Map<String, String> serialized = new LinkedHashMap<String, String>();
         serialized.put("position", entry.getKey().serialize());
         serialized.put("target", entry.getValue());
         stored.add(serialized);
      }
      data.set("links", stored);
      try {
         File parent = this.storageFile.getParentFile();
         if (parent != null && !parent.isDirectory() && !parent.mkdirs()) {
            throw new IOException("could not create plugin data directory");
         }
         data.save(this.storageFile);
      } catch (IOException exception) {
         this.plugin.getLogger().warning("Could not save block-links.yml: " + exception.getMessage());
      }
   }

   public enum LinkResult {
      NONE,
      ADDED,
      REMOVED,
      ALREADY_EXISTS,
      NOT_FOUND
   }

   private enum PendingAction {
      ADD,
      REMOVE
   }

   private static final class PendingLink {
      private final PendingAction action;
      private final String target;
      private final long expiresAt;

      private PendingLink(PendingAction action, String target, long expiresAt) {
         this.action = action;
         this.target = target;
         this.expiresAt = expiresAt;
      }
   }

   public static final class BlockLinkEntry {
      private final BlockPosition position;
      private final String target;

      private BlockLinkEntry(BlockPosition position, String target) {
         this.position = position;
         this.target = target;
      }

      public BlockPosition getPosition() {
         return this.position;
      }

      public String getTarget() {
         return this.target;
      }
   }
}
