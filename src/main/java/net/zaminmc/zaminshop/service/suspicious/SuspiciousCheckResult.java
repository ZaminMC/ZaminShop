package net.zaminmc.zaminshop.service.suspicious;

public class SuspiciousCheckResult {
   private final boolean blocked;
   private final String reason;

   private SuspiciousCheckResult(boolean blocked, String reason) {
      this.blocked = blocked;
      this.reason = reason;
   }

   public static SuspiciousCheckResult allowed() {
      return new SuspiciousCheckResult(false, "");
   }

   public static SuspiciousCheckResult blocked(String reason) {
      return new SuspiciousCheckResult(true, reason);
   }

   public boolean isBlocked() {
      return this.blocked;
   }

   public String getReason() {
      return this.reason;
   }
}
