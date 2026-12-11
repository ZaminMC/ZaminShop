package net.zaminmc.zaminshop.service.render;

import java.lang.reflect.Method;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.Chest;
import org.bukkit.entity.Player;
import org.bukkit.inventory.DoubleChestInventory;
import org.bukkit.inventory.Inventory;

public final class ChestTargetResolver {
   private static final int DEFAULT_TARGET_DISTANCE = 6;

   public Resolution resolve(Player player) {
      if (player == null) {
         return Resolution.noTarget();
      }

      Block block = this.findTargetBlock(player);
      if (block == null || block.getType() == null || block.getType() == Material.AIR) {
         return Resolution.noTarget();
      }

      if (block.getType() != Material.CHEST && block.getType() != Material.TRAPPED_CHEST) {
         return Resolution.unsupported(block.getType().name());
      }

      BlockState state = block.getState();
      if (!(state instanceof Chest)) {
         return Resolution.unsupported(block.getType().name());
      }

      Chest chest = (Chest)state;
      Inventory inventory = chest.getInventory();
      if (inventory == null) {
         return Resolution.unsupported(block.getType().name());
      }

      int size = inventory.getSize();
      if (inventory instanceof DoubleChestInventory) {
         size = 54;
      }

      return Resolution.success(inventory, size, this.resolveTitle(chest, inventory));
   }

   private Block findTargetBlock(Player player) {
      try {
         Method exactMethod = Player.class.getMethod("getTargetBlockExact", Integer.TYPE);
         Object block = exactMethod.invoke(player, Integer.valueOf(DEFAULT_TARGET_DISTANCE));
         return block instanceof Block ? (Block)block : null;
      } catch (ReflectiveOperationException ignored) {
      }

      try {
         Method legacyMethod = Player.class.getMethod("getTargetBlock", Set.class, Integer.TYPE);
         Object block = legacyMethod.invoke(player, null, Integer.valueOf(DEFAULT_TARGET_DISTANCE));
         return block instanceof Block ? (Block)block : null;
      } catch (ReflectiveOperationException ignored) {
         return null;
      }
   }

   private String resolveTitle(Chest chest, Inventory inventory) {
      String title = readChestName(chest);
      if (!title.trim().isEmpty()) {
         return title;
      }

      title = readInventoryTitle(inventory);
      if (!title.trim().isEmpty() && !"container.chest".equalsIgnoreCase(title) && !"Chest".equalsIgnoreCase(title)
         && !"Large Chest".equalsIgnoreCase(title) && !"Trapped Chest".equalsIgnoreCase(title)) {
         return title;
      }

      return "Rendered Menu";
   }

   private String readChestName(Chest chest) {
      if (chest == null) {
         return "";
      }

      try {
         Method method = chest.getClass().getMethod("getCustomName");
         Object value = method.invoke(chest);
         return value instanceof String ? (String)value : "";
      } catch (ReflectiveOperationException ignored) {
         return "";
      }
   }

   private String readInventoryTitle(Inventory inventory) {
      if (inventory == null) {
         return "";
      }

      for (String methodName : new String[] {"getTitle", "getName"}) {
         try {
            Method method = inventory.getClass().getMethod(methodName);
            Object value = method.invoke(inventory);
            if (value instanceof String) {
               return (String)value;
            }
         } catch (ReflectiveOperationException ignored) {
         }
      }
      return "";
   }

   public static final class Resolution {
      public enum State {
         SUCCESS,
         NO_TARGET,
         UNSUPPORTED
      }

      private final State state;
      private final Inventory inventory;
      private final int size;
      private final String title;
      private final String blockType;

      private Resolution(State state, Inventory inventory, int size, String title, String blockType) {
         this.state = state;
         this.inventory = inventory;
         this.size = size;
         this.title = title == null ? "" : title;
         this.blockType = blockType == null ? "" : blockType;
      }

      public static Resolution success(Inventory inventory, int size, String title) {
         return new Resolution(State.SUCCESS, inventory, size, title, "");
      }

      public static Resolution noTarget() {
         return new Resolution(State.NO_TARGET, null, 0, "", "");
      }

      public static Resolution unsupported(String blockType) {
         return new Resolution(State.UNSUPPORTED, null, 0, "", blockType);
      }

      public State getState() {
         return this.state;
      }

      public Inventory getInventory() {
         return this.inventory;
      }

      public int getSize() {
         return this.size;
      }

      public String getTitle() {
         return this.title;
      }

      public String getBlockType() {
         return this.blockType;
      }
   }
}
