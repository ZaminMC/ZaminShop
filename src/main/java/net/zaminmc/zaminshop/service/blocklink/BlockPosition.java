package net.zaminmc.zaminshop.service.blocklink;

import java.util.Locale;
import java.util.Objects;
import org.bukkit.Location;
import org.bukkit.block.Block;

/**
 * Immutable block coordinate used as a stable block-link cache key.
 */
public final class BlockPosition {
   private final String worldName;
   private final int x;
   private final int y;
   private final int z;

   public BlockPosition(String worldName, int x, int y, int z) {
      if (worldName == null || worldName.trim().isEmpty()) {
         throw new IllegalArgumentException("World name is required");
      }
      this.worldName = worldName.trim();
      this.x = x;
      this.y = y;
      this.z = z;
   }

   public static BlockPosition from(Block block) {
      Location location = block.getLocation();
      return new BlockPosition(location.getWorld().getName(), location.getBlockX(), location.getBlockY(), location.getBlockZ());
   }

   public static BlockPosition parse(String value) {
      String[] parts = value == null ? new String[0] : value.split(",", -1);
      if (parts.length != 4) {
         throw new IllegalArgumentException("Expected world,x,y,z");
      }
      return new BlockPosition(parts[0], Integer.parseInt(parts[1].trim()), Integer.parseInt(parts[2].trim()), Integer.parseInt(parts[3].trim()));
   }

   public String serialize() {
      return this.worldName + "," + this.x + "," + this.y + "," + this.z;
   }

   public String getWorldName() {
      return this.worldName;
   }

   public int getX() {
      return this.x;
   }

   public int getY() {
      return this.y;
   }

   public int getZ() {
      return this.z;
   }

   @Override
   public boolean equals(Object other) {
      if (!(other instanceof BlockPosition)) {
         return false;
      }
      BlockPosition position = (BlockPosition)other;
      return this.x == position.x && this.y == position.y && this.z == position.z
         && this.worldName.equalsIgnoreCase(position.worldName);
   }

   @Override
   public int hashCode() {
      return Objects.hash(this.worldName.toLowerCase(Locale.ROOT), this.x, this.y, this.z);
   }
}
