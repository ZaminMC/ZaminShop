package net.zaminmc.zaminshop.exception;

public class UnsupportedMinecraftVersionException extends RuntimeException {
   private static final long serialVersionUID = 1L;

   public UnsupportedMinecraftVersionException() {
      super("This Minecraft version is not supported by the current ZaminShop build.");
   }

   public UnsupportedMinecraftVersionException(String detectedVersion) {
      super("This Minecraft version is not supported by the current ZaminShop build: " + detectedVersion);
   }
}


