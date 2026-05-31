package com.zamin.zaminshop.gui.menu.model;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public class ZRequirementRule {
   private final String id;
   private final String type;
   private final Map<String, String> options;

   public ZRequirementRule(String id, String type, Map<String, String> options) {
      this.id = id == null ? "" : id;
      this.type = type == null ? "" : type;
      this.options = options == null ? Collections.emptyMap() : Collections.unmodifiableMap(new LinkedHashMap<>(options));
   }

   public String getId() {
      return this.id;
   }

   public String getType() {
      return this.type;
   }

   public Map<String, String> getOptions() {
      return this.options;
   }

   public String getOption(String key) {
      return this.options.get(key);
   }
}
