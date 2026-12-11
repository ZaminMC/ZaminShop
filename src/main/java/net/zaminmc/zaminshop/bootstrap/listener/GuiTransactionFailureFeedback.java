package net.zaminmc.zaminshop.bootstrap.listener;

import com.tcoded.folialib.impl.PlatformScheduler;
import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.config.Settings;
import net.zaminmc.zaminshop.config.TransactionFailureFeedbackSettings;
import net.zaminmc.zaminshop.config.TransactionFailureFeedbackSettings.FeedbackEntry;
import net.zaminmc.zaminshop.feature.shop.ShopTransactionResult;
import net.zaminmc.zaminshop.gui.menu.MenuSession;
import net.zaminmc.zaminshop.util.ChatUtils;
import net.zaminmc.zaminshop.util.ItemUtils;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

/**
 * Temporarily replaces a clicked GUI item when a transaction fails.
 *
 * <p>Restoration is tied to the original runtime session. A delayed task can
 * therefore never overwrite a menu opened or refreshed after the failure.</p>
 */
final class GuiTransactionFailureFeedback {
   private final ZaminShopPlugin plugin;
   private final PlatformScheduler scheduler;
   private final Set<ActiveFeedback> active = java.util.Collections.newSetFromMap(new ConcurrentHashMap<ActiveFeedback, Boolean>());

   GuiTransactionFailureFeedback(ZaminShopPlugin plugin, PlatformScheduler scheduler) {
      this.plugin = plugin;
      this.scheduler = scheduler;
   }

   boolean isActive(Player player, MenuSession session, int slot) {
      return player != null && session != null && this.active.contains(new ActiveFeedback(player.getUniqueId(), session, slot));
   }

   void clear(UUID playerId) {
      if (playerId != null) {
         this.active.removeIf(feedback -> feedback.playerId.equals(playerId));
      }
   }

   boolean show(Player player, MenuSession session, int slot, ShopTransactionResult result) {
      TransactionFailureFeedbackSettings settings = Settings.transactionFailureFeedback;
      if (player == null || session == null || result == null || settings == null || !settings.canRender(result.getResult())) {
         return false;
      }

      Inventory inventory = session.getInventory();
      if (inventory == null || slot < 0 || slot >= inventory.getSize()) {
         return false;
      }

      ActiveFeedback token = new ActiveFeedback(player.getUniqueId(), session, slot);
      if (!this.active.add(token)) {
         return true;
      }

      ItemStack original = cloneOrAir(inventory.getItem(slot));
      FeedbackEntry entry = settings.getEntry(result.getResult());
      ItemStack rendered = this.render(player, result, entry.createItem());
      if (this.plugin.getGuiOwnedItemService() != null) {
         rendered = this.plugin.getGuiOwnedItemService().mark(rendered);
      }
      final ItemStack displayed = rendered;
      inventory.setItem(slot, displayed);
      this.plugin.getSoundManager().playSound(player, entry.getSound());

      this.scheduler.runAtEntityLater(player, () -> {
         try {
            if (session.getPlayerData() != null
                  && session.getPlayerData().getOpenMenu() == session
                  && session.getInventory() == inventory
                  && isSameItem(inventory.getItem(slot), displayed)) {
               inventory.setItem(slot, original.getType() == Material.AIR ? null : original);
            }
         } finally {
            this.active.remove(token);
         }
      }, settings.getDurationTicks());
      return true;
   }

   private ItemStack render(Player player, ShopTransactionResult result, ItemStack item) {
      Map<String, String> placeholders = new HashMap<String, String>();
      placeholders.put("%amount%", String.valueOf(Math.max(0, result.getAmount())));
      placeholders.put("%price%", result.getShopItem() == null || result.getShopItem().getShop() == null
         ? String.valueOf(result.getPrice())
         : ChatUtils.formatCurrencyString(result.getShopItem().getShop(), result.getPrice()));
      placeholders.put("%item%", result.getShopItem() == null || result.getShopItem().getItem() == null
         ? ""
         : ItemUtils.formatItemName(result.getShopItem().getItem(), player));
      return ItemUtils.applyViewerPlaceholders(player, item, placeholders);
   }

   private static ItemStack cloneOrAir(ItemStack item) {
      return item == null ? new ItemStack(Material.AIR) : item.clone();
   }

   private static boolean isSameItem(ItemStack first, ItemStack second) {
      return first != null && second != null && first.getAmount() == second.getAmount() && first.isSimilar(second);
   }

   private static final class ActiveFeedback {
      private final UUID playerId;
      private final MenuSession session;
      private final int slot;

      private ActiveFeedback(UUID playerId, MenuSession session, int slot) {
         this.playerId = playerId;
         this.session = session;
         this.slot = slot;
      }

      @Override
      public boolean equals(Object object) {
         if (this == object) {
            return true;
         }
         if (!(object instanceof ActiveFeedback)) {
            return false;
         }

         ActiveFeedback other = (ActiveFeedback)object;
         return this.slot == other.slot && this.session == other.session && this.playerId.equals(other.playerId);
      }

      @Override
      public int hashCode() {
         int result = this.playerId.hashCode();
         result = 31 * result + System.identityHashCode(this.session);
         return 31 * result + this.slot;
      }
   }
}
