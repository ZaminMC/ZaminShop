package org.bukkit.craftbukkit.v1_20_R1;

import net.minecraft.server.v1_20_R1.NmsFakeServer;

/**
 * Test fixture simulating a legacy versioned CraftBukkit server implementation class.
 */
public class CraftFakeServer {
   public final NmsFakeServer connectedServer = new NmsFakeServer();

   public NmsFakeServer getNmsServer() {
      return this.connectedServer;
   }
}
