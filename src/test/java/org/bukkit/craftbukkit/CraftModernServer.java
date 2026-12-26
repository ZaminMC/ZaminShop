package org.bukkit.craftbukkit;

import net.minecraft.server.level.ModernServerPlayer;

/** Test fixture simulating a modern unversioned CraftBukkit server implementation class. */
public class CraftModernServer {
   public final ModernServerPlayer activePlayer = new ModernServerPlayer();

   public ModernServerPlayer getActivePlayer() {
      return this.activePlayer;
   }
}
