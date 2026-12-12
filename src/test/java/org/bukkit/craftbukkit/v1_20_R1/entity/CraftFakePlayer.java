package org.bukkit.craftbukkit.v1_20_R1.entity;

/** Test fixture simulating a legacy versioned CraftBukkit entity class. */
public class CraftFakePlayer {
   private final String fakeName;

   public CraftFakePlayer(String fakeName) {
      this.fakeName = fakeName;
   }

   public String getFakeName() {
      return this.fakeName;
   }
}
