package com.zamin.zaminshop.feature.shop.loading;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;

public class ShopLoadReport {
   private final List<ShopLoadDiagnostic> diagnostics = new ArrayList<>();
   private int loadedShops;
   private int skippedShops;
   private int loadedItems;
   private int skippedItems;

   public void info(String location, String message) {
      this.diagnostics.add(new ShopLoadDiagnostic(ShopLoadSeverity.INFO, location, message));
   }

   public void warn(String location, String message) {
      this.diagnostics.add(new ShopLoadDiagnostic(ShopLoadSeverity.WARNING, location, message));
   }

   public void error(String location, String message) {
      this.diagnostics.add(new ShopLoadDiagnostic(ShopLoadSeverity.ERROR, location, message));
   }

   public List<ShopLoadDiagnostic> getDiagnostics() {
      return Collections.unmodifiableList(this.diagnostics);
   }

   public int getLoadedShops() {
      return this.loadedShops;
   }

   public void incrementLoadedShops() {
      ++this.loadedShops;
   }

   public int getSkippedShops() {
      return this.skippedShops;
   }

   public void incrementSkippedShops() {
      ++this.skippedShops;
   }

   public int getLoadedItems() {
      return this.loadedItems;
   }

   public void addLoadedItems(int amount) {
      this.loadedItems += amount;
   }

   public int getSkippedItems() {
      return this.skippedItems;
   }

   public void addSkippedItems(int amount) {
      this.skippedItems += amount;
   }

   public boolean hasErrors() {
      return this.getErrorsCount() > 0;
   }

   public boolean hasWarnings() {
      return this.getWarningsCount() > 0;
   }

   public int getWarningsCount() {
      int count = 0;

      for(ShopLoadDiagnostic diagnostic : this.diagnostics) {
         if (diagnostic.getSeverity() == ShopLoadSeverity.WARNING) {
            ++count;
         }
      }

      return count;
   }

   public int getErrorsCount() {
      int count = 0;

      for(ShopLoadDiagnostic diagnostic : this.diagnostics) {
         if (diagnostic.getSeverity() == ShopLoadSeverity.ERROR) {
            ++count;
         }
      }

      return count;
   }

   public String buildSummary() {
      return "Loaded " + this.loadedShops + " shops and " + this.loadedItems + " items. Skipped " + this.skippedShops + " shops and " + this.skippedItems + " items. Reported " + this.getWarningsCount() + " warnings and " + this.getErrorsCount() + " errors.";
   }

   public void logToConsole(ZaminShopPlugin plugin) {
      this.logToConsole(plugin, true);
   }

   public void logToConsole(ZaminShopPlugin plugin, boolean includeSummary) {
      for(ShopLoadDiagnostic diagnostic : this.diagnostics) {
         switch (diagnostic.getSeverity()) {
            case ERROR:
               plugin.severe("Shop load error: " + diagnostic.format());
               break;
            case WARNING:
               plugin.warning("Shop load warning: " + diagnostic.format());
               break;
            case INFO:
               plugin.info("Shop load info: " + diagnostic.format());
         }
      }

      if (includeSummary) {
         plugin.info(this.buildSummary());
      }
   }
}
