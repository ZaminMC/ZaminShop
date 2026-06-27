package com.zamin.zaminshop.config.settings;

public final class DebugSettings {
   private final boolean debug;
   private final boolean startupLogBanner;
   private final boolean startupLogShowShopBreakdown;
   private final boolean hideShopLoadingSupportMessage;
   private final boolean pasteEnabled;
   private final int pasteTimeoutMs;
   private final int pasteMaxChars;

   public DebugSettings(
      boolean debug,
      boolean startupLogBanner,
      boolean startupLogShowShopBreakdown,
      boolean hideShopLoadingSupportMessage,
      boolean pasteEnabled,
      int pasteTimeoutMs,
      int pasteMaxChars
   ) {
      this.debug = debug;
      this.startupLogBanner = startupLogBanner;
      this.startupLogShowShopBreakdown = startupLogShowShopBreakdown;
      this.hideShopLoadingSupportMessage = hideShopLoadingSupportMessage;
      this.pasteEnabled = pasteEnabled;
      this.pasteTimeoutMs = pasteTimeoutMs;
      this.pasteMaxChars = pasteMaxChars;
   }

   public boolean isStartupLogBanner() {
      return this.startupLogBanner;
   }

   public boolean isDebug() {
      return this.debug;
   }

   public boolean isStartupLogShowShopBreakdown() {
      return this.startupLogShowShopBreakdown;
   }

   public boolean isHideShopLoadingSupportMessage() {
      return this.hideShopLoadingSupportMessage;
   }

   public boolean isPasteEnabled() {
      return this.pasteEnabled;
   }

   public int getPasteTimeoutMs() {
      return this.pasteTimeoutMs;
   }

   public int getPasteMaxChars() {
      return this.pasteMaxChars;
   }
}
