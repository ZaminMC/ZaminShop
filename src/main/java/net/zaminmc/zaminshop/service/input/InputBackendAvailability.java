package net.zaminmc.zaminshop.service.input;

final class InputBackendAvailability {
   private final boolean available;
   private final String reasonKey;
   private final String message;
   private final Throwable cause;

   private InputBackendAvailability(boolean available, String reasonKey, String message, Throwable cause) {
      this.available = available;
      this.reasonKey = reasonKey == null ? "" : reasonKey;
      this.message = message == null ? "" : message;
      this.cause = cause;
   }

   static InputBackendAvailability available() {
      return new InputBackendAvailability(true, "", "", null);
   }

   static InputBackendAvailability unavailable(String reasonKey, String message) {
      return new InputBackendAvailability(false, reasonKey, message, null);
   }

   static InputBackendAvailability unavailable(String reasonKey, String message, Throwable cause) {
      return new InputBackendAvailability(false, reasonKey, message, cause);
   }

   boolean isAvailable() {
      return this.available;
   }

   String getReasonKey() {
      return this.reasonKey;
   }

   String getMessage() {
      return this.message;
   }

   Throwable getCause() {
      return this.cause;
   }
}
