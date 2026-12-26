package net.zaminmc.zaminshop.platform.capability;

public class ServerCapabilities {
   private final String serverVersion;
   private final boolean liveServer;
   private final boolean supportsFlattening;
   private final boolean supportsLegacyDurabilityData;
   private final boolean supportsCustomModelData;
   private final boolean supportsHexColors;
   private final boolean supportsModernSounds;
   private final boolean supportsOffhand;
   private final boolean supportsAdventureComponents;
   private final boolean supportsLongInventoryTitles;

   public ServerCapabilities(String serverVersion, boolean liveServer, boolean supportsFlattening, boolean supportsLegacyDurabilityData, boolean supportsCustomModelData, boolean supportsHexColors, boolean supportsModernSounds, boolean supportsOffhand, boolean supportsAdventureComponents, boolean supportsLongInventoryTitles) {
      this.serverVersion = serverVersion;
      this.liveServer = liveServer;
      this.supportsFlattening = supportsFlattening;
      this.supportsLegacyDurabilityData = supportsLegacyDurabilityData;
      this.supportsCustomModelData = supportsCustomModelData;
      this.supportsHexColors = supportsHexColors;
      this.supportsModernSounds = supportsModernSounds;
      this.supportsOffhand = supportsOffhand;
      this.supportsAdventureComponents = supportsAdventureComponents;
      this.supportsLongInventoryTitles = supportsLongInventoryTitles;
   }

   public ServerCapabilities(String serverVersion, boolean supportsFlattening, boolean supportsLegacyDurabilityData, boolean supportsCustomModelData, boolean supportsHexColors, boolean supportsModernSounds, boolean supportsOffhand, boolean supportsAdventureComponents, boolean supportsLongInventoryTitles) {
      this(serverVersion, true, supportsFlattening, supportsLegacyDurabilityData, supportsCustomModelData, supportsHexColors, supportsModernSounds, supportsOffhand, supportsAdventureComponents, supportsLongInventoryTitles);
   }

   public String getServerVersion() {
      return this.serverVersion;
   }

   public boolean hasLiveServer() {
      return this.liveServer;
   }

   public boolean supportsFlattening() {
      return this.supportsFlattening;
   }

   public boolean supportsLegacyDurabilityData() {
      return this.supportsLegacyDurabilityData;
   }

   public boolean supportsCustomModelData() {
      return this.supportsCustomModelData;
   }

   public boolean supportsHexColors() {
      return this.supportsHexColors;
   }

   public boolean supportsModernSounds() {
      return this.supportsModernSounds;
   }

   public boolean supportsOffhand() {
      return this.supportsOffhand;
   }

   public boolean supportsAdventureComponents() {
      return this.supportsAdventureComponents;
   }

   public boolean supportsLongInventoryTitles() {
      return this.supportsLongInventoryTitles;
   }
}
