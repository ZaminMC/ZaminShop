package net.zaminmc.zaminshop.libs.deluxemenus.action;

import net.zaminmc.zaminshop.libs.deluxemenus.menu.MenuHolder;
import org.jetbrains.annotations.NotNull;

public interface ClickHandler {

  void onClick(@NotNull final MenuHolder menuHolder);
}
