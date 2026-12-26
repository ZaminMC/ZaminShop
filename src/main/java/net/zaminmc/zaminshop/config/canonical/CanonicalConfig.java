package net.zaminmc.zaminshop.config.canonical;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class CanonicalConfig {
   private final int configVersion;
   private final List<CanonicalMenuConfig> menus;

   public CanonicalConfig(int configVersion, List<CanonicalMenuConfig> menus) {
      this.configVersion = configVersion;
      this.menus = menus == null ? Collections.emptyList() : Collections.unmodifiableList(new ArrayList<>(menus));
   }

   public int getConfigVersion() {
      return this.configVersion;
   }

   public List<CanonicalMenuConfig> getMenus() {
      return this.menus;
   }
}
