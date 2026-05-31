package com.zamin.zaminshop.util;

public enum NmsVersion {
   v1_7(7),
   v1_8(8),
   v1_9(9),
   v1_10(10),
   v1_11(11),
   v1_12(12),
   v1_13(13),
   v1_14(14),
   v1_15(15),
   v1_16(16),
   v1_17(17),
   v1_18(18),
   v1_19(19),
   v1_20(20),
   v1_21(21);

   private final int minorVersion;

   NmsVersion(int minorVersion) {
      this.minorVersion = minorVersion;
   }

   public int extractVersionNumber() {
      return this.minorVersion;
   }
}


