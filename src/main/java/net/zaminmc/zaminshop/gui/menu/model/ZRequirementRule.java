package net.zaminmc.zaminshop.gui.menu.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ZRequirementRule {
   private final String id;
   private final String type;
   private final Map<String, Object> options;
   private final boolean optional;
   private final List<String> successActions;
   private final List<String> denyActions;

   public ZRequirementRule(String id, String type, Map<String, Object> options, boolean optional, List<String> successActions, List<String> denyActions) {
      this.id = id == null ? "" : id;
      this.type = type == null ? "" : type;
      this.options = options == null ? Collections.emptyMap() : Collections.unmodifiableMap(new LinkedHashMap<>(options));
      this.optional = optional;
      this.successActions = successActions == null ? Collections.emptyList() : Collections.unmodifiableList(new ArrayList<>(successActions));
      this.denyActions = denyActions == null ? Collections.emptyList() : Collections.unmodifiableList(new ArrayList<>(denyActions));
   }

   public String getId() {
      return this.id;
   }

   public String getType() {
      return this.type;
   }

   public Map<String, Object> getOptions() {
      return this.options;
   }

   public String getOption(String key) {
      Object value = this.findOption(key);
      return value == null ? null : String.valueOf(value);
   }

   public Object getRawOption(String key) {
      return this.findOption(key);
   }

   public List<String> getStringListOption(String key) {
      Object value = this.findOption(key);
      if (value instanceof List) {
         List<String> result = new ArrayList<>();
         for(Object entry : (List)value) {
            if (entry != null) {
               result.add(String.valueOf(entry));
            }
         }

         return Collections.unmodifiableList(result);
      }

      if (value == null) {
         return Collections.emptyList();
      }

      return Collections.singletonList(String.valueOf(value));
   }

   private Object findOption(String key) {
      Object value = this.options.get(key);
      if (value != null || key == null) {
         return value;
      }

      String alternate = key.indexOf('-') >= 0 ? key.replace('-', '_') : key.replace('_', '-');
      return this.options.get(alternate);
   }

   public boolean isOptional() {
      return this.optional;
   }

   public List<String> getSuccessActions() {
      return this.successActions;
   }

   public List<String> getDenyActions() {
      return this.denyActions;
   }
}
