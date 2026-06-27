package com.zamin.zaminshop.service.input;

import com.zamin.zaminshop.service.notification.NotificationKey;
import com.zamin.zaminshop.util.NmsUtils;
import com.zamin.zaminshop.util.NmsVersion;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.Repairable;

final class AnvilInputBackend implements InputBackend {
   private final MenuInputService service;

   AnvilInputBackend(MenuInputService service) {
      this.service = service;
   }

   @Override
   public InputMode mode() {
      return InputMode.ANVIL;
   }

   @Override
   public InputBackendAvailability availability(InputSession session) {
      try {
         InventoryType.valueOf("ANVIL");
      } catch (IllegalArgumentException exception) {
         return InputBackendAvailability.unavailable("anvil-unsupported", "Anvil input is unavailable on this server version. Falling back to CHAT.");
      }
      if (!NmsUtils.isNmsVersionAtLeast(NmsVersion.v1_9)) {
         return InputBackendAvailability.unavailable("anvil-legacy-unsupported", "Anvil input is unavailable on this server version. Falling back to CHAT.");
      }
      return InputBackendAvailability.available();
   }

   @Override
   public void open(InputSession session) {
      Player player = session.getPlayer();
      this.service.detachSourceMenu(session);
      player.closeInventory();
      Inventory inventory = Bukkit.createInventory(player, InventoryType.ANVIL, this.service.inputTitle(session));
      ItemStack promptItem = this.createPromptItem(session);
      inventory.setItem(0, promptItem);
      session.setBackendInventory(inventory);
      session.setLatestText("");
      session.setTimeoutTask(
         this.service.getPlugin().scheduler().runAtEntityLater(
            player,
            ignored -> this.service.handleTimeout(session),
            Math.max(20L, this.service.chatTimeoutSeconds() * 20L)
         )
      );
      player.openInventory(inventory);
      this.service.finishBackendTransition(session);
   }

   @Override
   public boolean handleInventoryClick(InventoryClickEvent event, InputSession session) {
      if (event == null || session == null || event.getView() == null || session.getBackendInventory() == null) {
         return false;
      }
      if (!this.matchesBackendInventory(session, event.getView().getTopInventory())) {
         return false;
      }

      event.setCancelled(true);
      if (event.getRawSlot() != 2) {
         return true;
      }

      this.service.submit(session, this.extractText(session), false);
      return true;
   }

   @Override
   public boolean handleInventoryClose(InventoryCloseEvent event, InputSession session) {
      if (event == null || session == null || session.getBackendInventory() == null || !this.matchesBackendInventory(session, event.getInventory())) {
         return false;
      }

      if (this.service.submitOnAnvilCloseWithText() && !this.extractText(session).isEmpty()) {
         this.service.submit(session, this.extractText(session), false);
         return true;
      }

      this.service.cancelAndRestore(session, InputCancelReason.CANCELLED, false);
      return true;
   }

   @Override
   public void handlePrepareInventory(Object event, InputSession session) {
      if (event == null || session == null || session.getBackendInventory() == null) {
         return;
      }

      Inventory inventory = this.extractEventInventory(event);
      if (!this.matchesBackendInventory(session, inventory)) {
         return;
      }

      String renameText = this.extractRenameText(inventory);
      if (renameText.isEmpty()) {
         ItemStack result = this.extractEventResult(event);
         if (result != null && result.hasItemMeta() && result.getItemMeta().hasDisplayName()) {
            renameText = this.service.normalizeInput(org.bukkit.ChatColor.stripColor(result.getItemMeta().getDisplayName()));
         }
      }

      session.setLatestText(renameText);
      this.setEventResult(event, this.createResultItem(session, renameText));
      this.resetRepairCost(event);
   }

   @Override
   public void cancel(InputSession session, InputCancelReason reason) {
      session.cancelTimeout();
      session.setBackendInventory(null);
   }

   @Override
   public void clearPlayer(Player player) {
   }

   @Override
   public void shutdown() {
   }

   private ItemStack createPromptItem(InputSession session) {
      Material material = Material.PAPER;
      if (session.getPurpose() == InputPurpose.SEARCH) {
         material = this.service.matchMaterial("NAME_TAG", material);
      }

      ItemStack item = new ItemStack(material, 1);
      ItemMeta meta = item.getItemMeta();
      if (meta != null) {
         meta.setDisplayName(org.bukkit.ChatColor.translateAlternateColorCodes('&', this.service.defaultAnvilText(session)));
         item.setItemMeta(meta);
      }
      return item;
   }

   private ItemStack createResultItem(InputSession session, String text) {
      ItemStack result = this.createPromptItem(session);
      ItemMeta meta = result.getItemMeta();
      if (meta != null) {
         meta.setDisplayName(org.bukkit.ChatColor.translateAlternateColorCodes('&', text == null || text.isEmpty() ? this.service.defaultAnvilText(session) : text));
         if (meta instanceof Repairable) {
            ((Repairable)meta).setRepairCost(0);
         }
         result.setItemMeta(meta);
      }
      return result;
   }

   private String extractText(InputSession session) {
      Inventory inventory = session.getBackendInventory();
      if (inventory == null) {
         return this.service.normalizeInput(session.getLatestText());
      }

      String liveText = this.extractRenameText(inventory);
      if (!liveText.isEmpty()) {
         return liveText;
      }

      ItemStack result = inventory.getItem(2);
      if (result != null && result.hasItemMeta() && result.getItemMeta().hasDisplayName()) {
         return this.service.normalizeInput(org.bukkit.ChatColor.stripColor(result.getItemMeta().getDisplayName()));
      }
      return this.service.normalizeInput(session.getLatestText());
   }

   private String extractRenameText(Inventory inventory) {
      if (inventory == null) {
         return "";
      }

      try {
         java.lang.reflect.Method method = inventory.getClass().getMethod("getRenameText");
         Object value = method.invoke(inventory);
         if (value instanceof String) {
            return this.service.normalizeInput((String)value);
         }
      } catch (ReflectiveOperationException ignored) {
      }

      return "";
   }

   private void resetRepairCost(Object event) {
      if (event == null) {
         return;
      }

      Inventory inventory = this.extractEventInventory(event);
      Object view = this.invokeAccessor(event, "getView");
      this.invokeIfPresent(inventory, "setRepairCost", Integer.TYPE, Integer.valueOf(0));
      this.invokeIfPresent(view, "setRepairCost", Integer.TYPE, Integer.valueOf(0));
      this.invokeIfPresent(inventory, "setMaximumRepairCost", Integer.TYPE, Integer.valueOf(0));
      this.invokeIfPresent(view, "setMaximumRepairCost", Integer.TYPE, Integer.valueOf(0));
   }

   private Inventory extractEventInventory(Object event) {
      Object inventory = this.invokeAccessor(event, "getInventory");
      return inventory instanceof Inventory ? (Inventory)inventory : null;
   }

   private ItemStack extractEventResult(Object event) {
      Object result = this.invokeAccessor(event, "getResult");
      return result instanceof ItemStack ? (ItemStack)result : null;
   }

   private void setEventResult(Object event, ItemStack result) {
      if (event == null) {
         return;
      }

      try {
         event.getClass().getMethod("setResult", ItemStack.class).invoke(event, result);
      } catch (ReflectiveOperationException ignored) {
      }
   }

   private Object invokeAccessor(Object target, String methodName) {
      if (target == null) {
         return null;
      }

      try {
         return target.getClass().getMethod(methodName).invoke(target);
      } catch (ReflectiveOperationException ignored) {
         return null;
      }
   }

   private void invokeIfPresent(Object target, String methodName, Class<?> parameterType, Object value) {
      if (target == null) {
         return;
      }

      try {
         target.getClass().getMethod(methodName, parameterType).invoke(target, value);
      } catch (ReflectiveOperationException ignored) {
      }
   }

   private boolean matchesBackendInventory(InputSession session, Inventory inventory) {
      if (session == null || inventory == null || session.getBackendInventory() == null) {
         return false;
      }
      if (inventory == session.getBackendInventory()) {
         return true;
      }
      return inventory.getType() == session.getBackendInventory().getType() && inventory.getHolder() == session.getBackendInventory().getHolder();
   }
}
