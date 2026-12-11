package net.zaminmc.zaminshop.service.migration;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.zaminmc.zaminshop.util.StringUtils;

/**
 * Collects what a migration converted, skipped, and could not map, so the
 * admin sees one honest report instead of guessing what happened to their shop.
 */
public class MigrationReport {
   private final List<String> notes = new ArrayList<>();
   private final List<String> warnings = new ArrayList<>();
   private int loadedShops;
   private int skippedShops;
   private int loadedItems;
   private int skippedItems;

   public void note(String message) {
      this.notes.add(message);
   }

   public void warn(String message) {
      this.warnings.add(message);
   }

   public void incrementLoadedShops() {
      ++this.loadedShops;
   }

   public void incrementSkippedShops() {
      ++this.skippedShops;
   }

   public void addLoadedItems(int amount) {
      this.loadedItems += amount;
   }

   public void incrementSkippedItems() {
      ++this.skippedItems;
   }

   public int getLoadedShops() {
      return this.loadedShops;
   }

   public int getSkippedShops() {
      return this.skippedShops;
   }

   public int getLoadedItems() {
      return this.loadedItems;
   }

   public int getSkippedItems() {
      return this.skippedItems;
   }

   public List<String> getNotes() {
      return Collections.unmodifiableList(this.notes);
   }

   public List<String> getWarnings() {
      return Collections.unmodifiableList(this.warnings);
   }

   public boolean hasWarnings() {
      return !this.warnings.isEmpty();
   }

   /**
    * One-line result: loaded counts always, skipped and warning sections only
    * when they contain something.
    */
   public String buildSummary() {
      StringBuilder summary = new StringBuilder();
      summary.append("Migrated ")
         .append(StringUtils.pluralize(this.loadedShops, "shop"))
         .append(" and ")
         .append(StringUtils.pluralize(this.loadedItems, "item"));

      if (this.skippedShops > 0 || this.skippedItems > 0) {
         summary.append(", skipped ")
            .append(StringUtils.pluralize(this.skippedShops + this.skippedItems, "entry"));
      }

      if (!this.warnings.isEmpty()) {
         summary.append(", ").append(StringUtils.pluralize(this.warnings.size(), "warning"));
      }

      return summary.append('.').toString();
   }
}
