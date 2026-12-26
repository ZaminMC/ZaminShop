package net.zaminmc.zaminshop.config.yaml;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class YamlLoadFailure extends IllegalStateException {
   private final String fileName;
   private final String summary;
   private final List<String> detailLines;

   public YamlLoadFailure(String fileName, YamlLoader.Result result) {
      super(buildMessage(fileName, result));
      this.fileName = fileName == null ? "" : fileName;
      this.summary = result == null ? "Failed to load YAML." : result.getError();
      this.detailLines = result == null ? Collections.<String>emptyList() : Collections.unmodifiableList(new ArrayList<String>(result.getErrorLines()));
   }

   public String getFileName() {
      return this.fileName;
   }

   public String getSummary() {
      return this.summary;
   }

   public List<String> formatLines(String actionLine) {
      List<String> lines = new ArrayList<String>();
      lines.add("─────────────────────────────────────────");
      lines.add("Could not load configuration file");
      lines.add("");
      lines.add("File: " + this.fileName);
      lines.addAll(this.detailLines);
      if (actionLine != null && !actionLine.trim().isEmpty()) {
         lines.add("");
         lines.add("Action:");
         lines.add("  " + actionLine);
      }
      lines.add("─────────────────────────────────────────");
      return lines;
   }

   public static YamlLoadFailure find(Throwable throwable) {
      Throwable current = throwable;
      while (current != null) {
         if (current instanceof YamlLoadFailure) {
            return (YamlLoadFailure)current;
         }
         current = current.getCause();
      }
      return null;
   }

   private static String buildMessage(String fileName, YamlLoader.Result result) {
      String summary = result == null ? "Failed to load YAML." : result.getError();
      return "Failed to load configuration file '" + (fileName == null ? "" : fileName) + "'. " + summary;
   }
}
