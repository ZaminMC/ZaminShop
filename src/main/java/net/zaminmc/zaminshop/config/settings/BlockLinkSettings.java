package net.zaminmc.zaminshop.config.settings;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class BlockLinkSettings {
   private final boolean enabled;
   private final boolean cancelVanillaInteraction;
   private final boolean requirePermissionToUse;
   private final boolean allowLeftClickInfo;
   private final boolean preventBreakingLinkedBlocks;
   private final boolean removeLinkIfBlockBreaks;
   private final List<String> openActions;
   private final String permission;
   private final long linkToolTimeoutSeconds;

   public BlockLinkSettings(
      boolean enabled,
      boolean cancelVanillaInteraction,
      boolean requirePermissionToUse,
      boolean allowLeftClickInfo,
      boolean preventBreakingLinkedBlocks,
      boolean removeLinkIfBlockBreaks,
      List<String> openActions,
      String permission,
      long linkToolTimeoutSeconds
   ) {
      this.enabled = enabled;
      this.cancelVanillaInteraction = cancelVanillaInteraction;
      this.requirePermissionToUse = requirePermissionToUse;
      this.allowLeftClickInfo = allowLeftClickInfo;
      this.preventBreakingLinkedBlocks = preventBreakingLinkedBlocks;
      this.removeLinkIfBlockBreaks = removeLinkIfBlockBreaks;
      this.openActions = Collections.unmodifiableList(openActions == null ? Collections.<String>emptyList() : new ArrayList<String>(openActions));
      this.permission = permission == null || permission.trim().isEmpty() ? "zaminshop.player.block-links" : permission.trim();
      this.linkToolTimeoutSeconds = linkToolTimeoutSeconds;
   }

   public boolean isEnabled() {
      return this.enabled;
   }

   public boolean isCancelVanillaInteraction() {
      return this.cancelVanillaInteraction;
   }

   public boolean isRequirePermissionToUse() {
      return this.requirePermissionToUse;
   }

   public boolean isAllowLeftClickInfo() {
      return this.allowLeftClickInfo;
   }

   public boolean isPreventBreakingLinkedBlocks() {
      return this.preventBreakingLinkedBlocks;
   }

   public boolean isRemoveLinkIfBlockBreaks() {
      return this.removeLinkIfBlockBreaks;
   }

   public List<String> getOpenActions() {
      return this.openActions;
   }

   public String getPermission() {
      return this.permission;
   }

   public long getLinkToolTimeoutSeconds() {
      return this.linkToolTimeoutSeconds;
   }
}
