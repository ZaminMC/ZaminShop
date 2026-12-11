package net.zaminmc.zaminshop.gui.menu.model;

import net.zaminmc.zaminshop.config.canonical.CanonicalItemSpec;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.configuration.ConfigurationSection;

public class ZMenuItemDefinition {
   private final String id;
   private final String type;
   private final CanonicalItemSpec itemSpec;
   private final List<Integer> slots;
   private final int priority;
   private final int displayPage;
   private final PageVisibility pageVisibility;
   private final boolean update;
   private final boolean showWhenEmpty;
   private final ZRequirement viewRequirement;
   private final Map<String, List<String>> clickActions;
   private final Map<String, ZRequirement> clickRequirements;
   private final Map<String, Object> metadata;
   private final ConfigurationSection sourceSection;

   public ZMenuItemDefinition(String id, String type, CanonicalItemSpec itemSpec, List<Integer> slots, int priority, PageVisibility pageVisibility, boolean update, boolean showWhenEmpty, ZRequirement viewRequirement, Map<String, List<String>> clickActions, Map<String, ZRequirement> clickRequirements, Map<String, Object> metadata, ConfigurationSection sourceSection) {
      this.id = id == null ? "" : id;
      this.type = type == null ? "CUSTOM" : type;
      this.itemSpec = itemSpec;
      this.slots = slots == null ? Collections.emptyList() : Collections.unmodifiableList(slots);
      this.priority = priority;
      this.pageVisibility = pageVisibility == null ? PageVisibility.allPages() : pageVisibility;
      this.displayPage = this.pageVisibility.getSingleExactPage();
      this.update = update;
      this.showWhenEmpty = showWhenEmpty;
      this.viewRequirement = viewRequirement == null ? new ZRequirement(null, 0, false, null, null) : viewRequirement;
      this.clickActions = clickActions == null ? Collections.emptyMap() : Collections.unmodifiableMap(new LinkedHashMap<>(clickActions));
      this.clickRequirements = clickRequirements == null ? Collections.emptyMap() : Collections.unmodifiableMap(new LinkedHashMap<>(clickRequirements));
      this.metadata = metadata == null ? Collections.emptyMap() : Collections.unmodifiableMap(new LinkedHashMap<>(metadata));
      this.sourceSection = sourceSection;
   }

   public String getId() {
      return this.id;
   }

   public String getType() {
      return this.type;
   }

   public CanonicalItemSpec getItemSpec() {
      return this.itemSpec;
   }

   public List<Integer> getSlots() {
      return this.slots;
   }

   public int getPriority() {
      return this.priority;
   }

   public int getDisplayPage() {
      return this.displayPage;
   }

   public boolean isVisibleOnPage(int page) {
      return this.pageVisibility.isVisibleOnPage(page);
   }

   public boolean isUpdate() {
      return this.update;
   }

   public boolean isShowWhenEmpty() {
      return this.showWhenEmpty;
   }

   public ZRequirement getViewRequirement() {
      return this.viewRequirement;
   }

   public Map<String, List<String>> getClickActions() {
      return this.clickActions;
   }

   public List<String> getClickActions(String clickKey) {
      List<String> actions = this.clickActions.get(clickKey);
      if (actions != null && !actions.isEmpty()) {
         return actions;
      }

      return this.clickActions.getOrDefault("click", Collections.emptyList());
   }

   public Map<String, ZRequirement> getClickRequirements() {
      return this.clickRequirements;
   }

   public ZRequirement getClickRequirement(String clickKey) {
      ZRequirement exact = this.clickRequirements.get(clickKey);
      if (exact != null && !exact.isEmpty()) {
         return exact;
      }

      return this.clickRequirements.get("click");
   }

   public Map<String, Object> getMetadata() {
      return this.metadata;
   }

   public ConfigurationSection getSourceSection() {
      return this.sourceSection;
   }

   public String getStringMetadata(String key) {
      Object value = this.metadata.get(key);
      return value == null ? null : String.valueOf(value);
   }
}
