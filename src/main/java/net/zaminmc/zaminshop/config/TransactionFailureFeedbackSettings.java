package net.zaminmc.zaminshop.config;

import net.zaminmc.zaminshop.exception.item.ItemLoadException;
import net.zaminmc.zaminshop.feature.shop.ShopTransactionResult.ShopTransactionResultType;
import net.zaminmc.zaminshop.service.sound.SoundAction;
import net.zaminmc.zaminshop.util.ChatUtils;
import net.zaminmc.zaminshop.util.ItemUtils;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

/**
 * Precompiled temporary item feedback for failed GUI transactions.
 *
 * <p>Materials and metadata are resolved while settings load so transaction
 * clicks only clone an already validated item.</p>
 */
public final class TransactionFailureFeedbackSettings {
   private static final String ROOT = "transaction-failure-feedback";
   private final boolean enabled;
   private final boolean sendMessage;
   private final long durationTicks;
   private final Map<ShopTransactionResultType, FeedbackEntry> entries;

   private TransactionFailureFeedbackSettings(boolean enabled, boolean sendMessage, long durationTicks, Map<ShopTransactionResultType, FeedbackEntry> entries) {
      this.enabled = enabled;
      this.sendMessage = sendMessage;
      this.durationTicks = durationTicks;
      this.entries = entries;
   }

   /**
    * Loads feedback settings from {@code shops/gui-settings.yml}.
    *
    * @param config shared GUI configuration
    * @return compiled feedback settings
    */
   public static TransactionFailureFeedbackSettings load(FileConfiguration config) {
      Map<ShopTransactionResultType, FeedbackEntry> entries = new EnumMap<ShopTransactionResultType, FeedbackEntry>(ShopTransactionResultType.class);
      addEntry(config, entries, ShopTransactionResultType.FAILURE_NO_MONEY, "insufficient-funds", SoundAction.INSUFFICIENT_FUNDS, "&c&lInsufficient funds");
      addEntry(config, entries, ShopTransactionResultType.FAILURE_NO_ITEMS, "insufficient-items", SoundAction.CANCEL, "&c&lNot enough items");
      addEntry(config, entries, ShopTransactionResultType.FAILURE_FULL_INVENTORY, "inventory-full", SoundAction.FULL_INVENTORY, "&c&lInventory full");
      return new TransactionFailureFeedbackSettings(
         config.getBoolean(ROOT + ".enabled", true),
         config.getBoolean(ROOT + ".send-message", false),
         Math.max(1L, config.getLong(ROOT + ".duration-ticks", 40L)),
         entries
      );
   }

   private static void addEntry(FileConfiguration config, Map<ShopTransactionResultType, FeedbackEntry> entries, ShopTransactionResultType resultType, String key, SoundAction defaultSound, String defaultName) {
      String path = ROOT + ".failures." + key;
      if (!config.getBoolean(path + ".enabled", true)) {
         return;
      }

      ItemStack item = loadItem(config, path + ".item", defaultName);
      SoundAction sound = parseSound(config.getString(path + ".sound"), defaultSound);
      entries.put(resultType, new FeedbackEntry(item, sound));
   }

   private static ItemStack loadItem(FileConfiguration config, String path, String defaultName) {
      if (config.isConfigurationSection(path)) {
         try {
            return ItemUtils.loadItemStackFromConfig(config, path);
         } catch (ItemLoadException ignored) {
            // Menu validation reports the bad entry; runtime keeps a safe fallback.
         }
      }

      ItemStack fallback = new ItemStack(Material.BARRIER, 1);
      ItemMeta meta = fallback.getItemMeta();
      if (meta != null) {
         meta.setDisplayName(ChatUtils.fixColors(defaultName));
         fallback.setItemMeta(meta);
      }
      return fallback;
   }

   private static SoundAction parseSound(String configured, SoundAction fallback) {
      if (configured == null || configured.trim().isEmpty()) {
         return fallback;
      }

      try {
         return SoundAction.valueOf(configured.trim().toUpperCase(Locale.ROOT).replace('-', '_'));
      } catch (IllegalArgumentException ignored) {
         return fallback;
      }
   }

   /**
    * Checks whether the result has visual feedback configured.
    *
    * @param resultType transaction result
    * @return {@code true} when feedback can be rendered
    */
   public boolean canRender(ShopTransactionResultType resultType) {
      return this.enabled && this.entries.containsKey(resultType);
   }

   /**
    * Returns whether normal transaction messages accompany visual feedback.
    *
    * @return message delivery setting
    */
   public boolean shouldSendMessage() {
      return this.sendMessage;
   }

   /**
    * Returns how long the temporary item remains visible.
    *
    * @return duration in server ticks
    */
   public long getDurationTicks() {
      return this.durationTicks;
   }

   /**
    * Returns the feedback entry for a transaction result.
    *
    * @param resultType transaction result
    * @return entry, or {@code null} when no feedback is configured
    */
   public FeedbackEntry getEntry(ShopTransactionResultType resultType) {
      return this.entries.get(resultType);
   }

   /**
    * Immutable visual and sound definition for one failure type.
    */
   public static final class FeedbackEntry {
      private final ItemStack item;
      private final SoundAction sound;

      private FeedbackEntry(ItemStack item, SoundAction sound) {
         this.item = item;
         this.sound = sound;
      }

      /**
       * Creates an item safe for placement in an inventory.
       *
       * @return cloned feedback item
       */
      public ItemStack createItem() {
         return this.item.clone();
      }

      /**
       * Returns the shared sound action played with this feedback.
       *
       * @return sound action
       */
      public SoundAction getSound() {
         return this.sound;
      }
   }
}
