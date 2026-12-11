package net.zaminmc.zaminshop.service.render;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class RenderResult {
   private final String yaml;
   private final int sourceRows;
   private final int renderedRows;
   private final int renderedItems;
   private final List<RenderWarning> warnings;

   public RenderResult(String yaml, int sourceRows, int renderedRows, int renderedItems, List<RenderWarning> warnings) {
      this.yaml = yaml == null ? "" : yaml;
      this.sourceRows = Math.max(0, sourceRows);
      this.renderedRows = Math.max(1, renderedRows);
      this.renderedItems = Math.max(0, renderedItems);
      this.warnings = warnings == null ? Collections.<RenderWarning>emptyList() : Collections.unmodifiableList(new ArrayList<RenderWarning>(warnings));
   }

   public String getYaml() {
      return this.yaml;
   }

   public int getSourceRows() {
      return this.sourceRows;
   }

   public int getRenderedRows() {
      return this.renderedRows;
   }

   public int getRenderedItems() {
      return this.renderedItems;
   }

   public List<RenderWarning> getWarnings() {
      return this.warnings;
   }
}
