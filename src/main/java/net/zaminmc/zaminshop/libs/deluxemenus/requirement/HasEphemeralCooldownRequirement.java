package net.zaminmc.zaminshop.libs.deluxemenus.requirement;

import net.zaminmc.zaminshop.libs.deluxemenus.DeluxeMenusEngine;
import net.zaminmc.zaminshop.libs.deluxemenus.menu.MenuHolder;

public class HasEphemeralCooldownRequirement extends Requirement {

  private final DeluxeMenusEngine plugin;
  private final String id;
  private final boolean invert;

  public HasEphemeralCooldownRequirement(DeluxeMenusEngine plugin, String id, boolean invert) {
    this.plugin = plugin;
    this.id = id;
    this.invert = invert;
  }

  @Override
  public boolean evaluate(MenuHolder holder) {
    String check = holder.setPlaceholdersAndArguments(id);
    boolean onCooldown = plugin.getEphemeralCooldownManager()
        .isOnCooldown(holder.getViewer().getUniqueId(), check);
    return invert != onCooldown;
  }

}
