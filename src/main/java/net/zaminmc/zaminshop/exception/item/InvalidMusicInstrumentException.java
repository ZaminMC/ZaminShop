package net.zaminmc.zaminshop.exception.item;

public class InvalidMusicInstrumentException extends ItemLoadException {
   private static final long serialVersionUID = 1L;

   public InvalidMusicInstrumentException() {
      super("The configured music instrument is not valid for this server version.");
   }

   public InvalidMusicInstrumentException(String instrumentName) {
      super("The configured music instrument is not valid for this server version: " + instrumentName);
   }
}


