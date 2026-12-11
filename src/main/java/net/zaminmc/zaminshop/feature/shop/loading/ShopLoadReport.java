package net.zaminmc.zaminshop.feature.shop.loading;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;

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

   /** Merges diagnostics and counters from another report into this one. */
   public void merge(ShopLoadReport other) {
      if (other == null) {
         return;
      }

      this.diagnostics.addAll(other.diagnostics);
      this.loadedShops += other.loadedShops;
      this.skippedShops += other.skippedShops;
      this.loadedItems += other.loadedItems;
      this.skippedItems += other.skippedItems;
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

   /**
    * Builds the one-line load summary. Zero-value sections are left out so a
    * clean load prints nothing but the loaded counts.
    */
   public String buildSummary() {
      StringBuilder summary = new StringBuilder();
      summary.append("Loaded ").append(net.zaminmc.zaminshop.util.StringUtils.pluralize(this.loadedShops, "shop")).append(" and ").append(net.zaminmc.zaminshop.util.StringUtils.pluralize(this.loadedItems, "item")).append('.');

      if (this.skippedShops > 0 || this.skippedItems > 0) {
         summary.append(" Skipped");
         boolean needsAnd = false;
         if (this.skippedShops > 0) {
            summary.append(' ').append(net.zaminmc.zaminshop.util.StringUtils.pluralize(this.skippedShops, "shop"));
            needsAnd = this.skippedItems > 0;
         }

         if (this.skippedItems > 0) {
            if (needsAnd) {
               summary.append(" and");
            }
            summary.append(' ').append(net.zaminmc.zaminshop.util.StringUtils.pluralize(this.skippedItems, "item"));
         }
         summary.append('.');
      }

      int warnings = this.getWarningsCount();
      int errors = this.getErrorsCount();
      if (warnings > 0 || errors > 0) {
         summary.append(" Reported");
         boolean needsAnd = false;
         if (warnings > 0) {
            summary.append(' ').append(net.zaminmc.zaminshop.util.StringUtils.pluralize(warnings, "warning"));
            needsAnd = errors > 0;
         }

         if (errors > 0) {
            if (needsAnd) {
               summary.append(" and");
            }
            summary.append(' ').append(net.zaminmc.zaminshop.util.StringUtils.pluralize(errors, "error"));
         }
         summary.append('.');
      }

      return summary.toString();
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
