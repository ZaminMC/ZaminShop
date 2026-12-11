package net.zaminmc.zaminshop.config.settings;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class SettingsLoadResult {
   private final SettingsSnapshot snapshot;
   private final List<String> warnings;

   public SettingsLoadResult(SettingsSnapshot snapshot, List<String> warnings) {
      this.snapshot = snapshot;
      this.warnings = Collections.unmodifiableList(warnings == null ? Collections.<String>emptyList() : new ArrayList<String>(warnings));
   }

   public SettingsSnapshot getSnapshot() {
      return this.snapshot;
   }

   public List<String> getWarnings() {
      return this.warnings;
   }
}
