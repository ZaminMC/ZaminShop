package net.zaminmc.zaminshop.gui.menu.model;

import net.zaminmc.zaminshop.gui.pagination.PaginationLayout;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ZMenuDefinition {
   private final String id;
   private final String title;
   private final int size;
   private final boolean dynamicSize;
   private final int updateInterval;
   private final boolean registerCommand;
   private final List<String> openCommands;
   private final List<String> openActions;
   private final List<String> closeActions;
   private final ZRequirement openRequirement;
   private final Map<String, ZMenuItemDefinition> items;
   private final PaginationLayout paginationLayout;

   public ZMenuDefinition(String id, String title, int size, int updateInterval, List<String> openCommands, List<String> openActions, List<String> closeActions, ZRequirement openRequirement, Map<String, ZMenuItemDefinition> items) {
      this(id, title, size, false, updateInterval, false, openCommands, openActions, closeActions, openRequirement, items, PaginationLayout.empty());
   }

   public ZMenuDefinition(String id, String title, int size, int updateInterval, List<String> openCommands, List<String> openActions, List<String> closeActions, ZRequirement openRequirement, Map<String, ZMenuItemDefinition> items, PaginationLayout paginationLayout) {
      this(id, title, size, false, updateInterval, false, openCommands, openActions, closeActions, openRequirement, items, paginationLayout);
   }

   public ZMenuDefinition(String id, String title, int size, int updateInterval, boolean registerCommand, List<String> openCommands, List<String> openActions, List<String> closeActions, ZRequirement openRequirement, Map<String, ZMenuItemDefinition> items, PaginationLayout paginationLayout) {
      this(id, title, size, false, updateInterval, registerCommand, openCommands, openActions, closeActions, openRequirement, items, paginationLayout);
   }

   public ZMenuDefinition(String id, String title, int size, boolean dynamicSize, int updateInterval, boolean registerCommand, List<String> openCommands, List<String> openActions, List<String> closeActions, ZRequirement openRequirement, Map<String, ZMenuItemDefinition> items, PaginationLayout paginationLayout) {
      this.id = id == null ? "" : id;
      this.title = title == null ? "" : title;
      this.size = size;
      this.dynamicSize = dynamicSize;
      this.updateInterval = updateInterval;
      this.registerCommand = registerCommand;
      this.openCommands = openCommands == null ? Collections.emptyList() : Collections.unmodifiableList(openCommands);
      this.openActions = openActions == null ? Collections.emptyList() : Collections.unmodifiableList(openActions);
      this.closeActions = closeActions == null ? Collections.emptyList() : Collections.unmodifiableList(closeActions);
      this.openRequirement = openRequirement == null ? new ZRequirement(null, 0, false, null, null) : openRequirement;
      this.items = items == null ? Collections.emptyMap() : Collections.unmodifiableMap(new LinkedHashMap<>(items));
      this.paginationLayout = paginationLayout == null ? PaginationLayout.empty() : paginationLayout;
   }

   public String getId() {
      return this.id;
   }

   public String getTitle() {
      return this.title;
   }

   public int getSize() {
      return this.size;
   }

   public boolean isDynamicSize() {
      return this.dynamicSize;
   }

   public int getUpdateInterval() {
      return this.updateInterval;
   }

   public boolean isRegisterCommand() {
      return this.registerCommand;
   }

   public List<String> getOpenCommands() {
      return this.openCommands;
   }

   public List<String> getOpenActions() {
      return this.openActions;
   }

   public List<String> getCloseActions() {
      return this.closeActions;
   }

   public ZRequirement getOpenRequirement() {
      return this.openRequirement;
   }

   public Map<String, ZMenuItemDefinition> getItems() {
      return this.items;
   }

   public PaginationLayout getPaginationLayout() {
      return this.paginationLayout;
   }
}
