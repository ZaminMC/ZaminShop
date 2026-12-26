package net.zaminmc.zaminshop.libs.deluxemenus.requirement;

import net.zaminmc.zaminshop.libs.deluxemenus.DeluxeMenusEngine;
import net.zaminmc.zaminshop.libs.deluxemenus.menu.MenuHolder;
import org.jetbrains.annotations.NotNull;

public class HasMoneyRequirement extends Requirement {

  private final DeluxeMenusEngine plugin;
  private final boolean invert;
  private final String placeholder;
  private double amount;

  public HasMoneyRequirement(@NotNull final DeluxeMenusEngine plugin, double amount, boolean invert, String placeholder) {
    this.plugin = plugin;
    this.amount = amount;
    this.invert = invert;
    this.placeholder = placeholder;
  }

  @Override
  public boolean evaluate(MenuHolder holder) {
    if (plugin.getVault() == null) {
      return false;
    }

    if (placeholder != null) {
      try {
        String expected = holder.setPlaceholdersAndArguments(placeholder);
        amount = Double.parseDouble(expected);
      } catch (final NumberFormatException exception) {
        plugin.printStacktrace(
            "Invalid amount found for has money requirement: " + holder.setPlaceholdersAndArguments(placeholder),
            exception
        );
      }
    }
    if (invert) {
      return !plugin.getVault().hasEnough(holder.getViewer(), amount);
    } else {
      return plugin.getVault().hasEnough(holder.getViewer(), amount);
    }
  }
}
