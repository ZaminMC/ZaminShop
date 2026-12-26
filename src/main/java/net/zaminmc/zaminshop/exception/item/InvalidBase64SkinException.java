package net.zaminmc.zaminshop.exception.item;

public class InvalidBase64SkinException extends ItemLoadException {
   private static final long serialVersionUID = 1L;

   public InvalidBase64SkinException() {
      super("The configured base64 skull texture is invalid.");
   }

   public InvalidBase64SkinException(Throwable cause) {
      super("The configured base64 skull texture is invalid.", cause);
   }
}


