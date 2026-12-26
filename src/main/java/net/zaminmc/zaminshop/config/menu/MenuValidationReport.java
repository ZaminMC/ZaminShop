package net.zaminmc.zaminshop.config.menu;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class MenuValidationReport {
   private final List<MenuValidationDiagnostic> diagnostics = new ArrayList<>();

   public void add(MenuValidationDiagnostic.Severity severity, String file, String location, String message) {
      this.diagnostics.add(new MenuValidationDiagnostic(severity, file, location, message));
   }

   public void addError(String file, String location, String message) {
      this.add(MenuValidationDiagnostic.Severity.ERROR, file, location, message);
   }

   public void addWarning(String file, String location, String message) {
      this.add(MenuValidationDiagnostic.Severity.WARNING, file, location, message);
   }

   public List<MenuValidationDiagnostic> getDiagnostics() {
      return Collections.unmodifiableList(this.diagnostics);
   }

   public boolean hasErrors() {
      for(MenuValidationDiagnostic diagnostic : this.diagnostics) {
         if (diagnostic.getSeverity() == MenuValidationDiagnostic.Severity.ERROR) {
            return true;
         }
      }

      return false;
   }

   public boolean hasWarnings() {
      for(MenuValidationDiagnostic diagnostic : this.diagnostics) {
         if (diagnostic.getSeverity() == MenuValidationDiagnostic.Severity.WARNING) {
            return true;
         }
      }

      return false;
   }

   public int getErrorCount() {
      int count = 0;
      for(MenuValidationDiagnostic diagnostic : this.diagnostics) {
         if (diagnostic.getSeverity() == MenuValidationDiagnostic.Severity.ERROR) {
            ++count;
         }
      }

      return count;
   }

   public int getWarningCount() {
      int count = 0;
      for(MenuValidationDiagnostic diagnostic : this.diagnostics) {
         if (diagnostic.getSeverity() == MenuValidationDiagnostic.Severity.WARNING) {
            ++count;
         }
      }

      return count;
   }
}
