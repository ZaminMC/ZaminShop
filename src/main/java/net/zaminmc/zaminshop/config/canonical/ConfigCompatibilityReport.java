package net.zaminmc.zaminshop.config.canonical;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ConfigCompatibilityReport {
   private final int configVersion;
   private final List<CompatibilityWarning> warnings = new ArrayList<>();
   private final List<CompatibilityWarning> errors = new ArrayList<>();

   public ConfigCompatibilityReport(int configVersion) {
      this.configVersion = configVersion;
   }

   public int getConfigVersion() {
      return this.configVersion;
   }

   public void warn(String path, String message) {
      this.warnings.add(new CompatibilityWarning(path, message));
   }

   public void error(String path, String message) {
      this.errors.add(new CompatibilityWarning(path, message));
   }

   public List<CompatibilityWarning> getWarnings() {
      return Collections.unmodifiableList(this.warnings);
   }

   public List<CompatibilityWarning> getErrors() {
      return Collections.unmodifiableList(this.errors);
   }
}
