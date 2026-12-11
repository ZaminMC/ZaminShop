package net.zaminmc.zaminshop.hook.language;

import net.zaminmc.zaminshop.util.HookReflection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public class LanguageLanguageUtilsProvider extends LanguageProvider {
   private static final String LANGUAGE_HELPER_CLASS = "com.meowj.langutils.lang.LanguageHelper";

   public LanguageLanguageUtilsProvider() {
      if (!HookReflection.isClassAvailable(LANGUAGE_HELPER_CLASS)) {
         throw new IllegalStateException("LangUtils API is not available");
      }
   }

   public String getProviderId() {
      return "LangUtils";
   }

   @Override
   public String getItemName(ItemStack itemStack, Player viewer) {
      if (!this.canResolveName(itemStack, viewer)) {
         return null;
      }

      Object translatedName = HookReflection.invokeStatic(LANGUAGE_HELPER_CLASS, "getItemDisplayName", new Class[]{ItemStack.class, Player.class}, itemStack, viewer);
      if (!(translatedName instanceof String) || ((String)translatedName).isEmpty()) {
         return null;
      }
      return (String)translatedName;
   }

   private boolean canResolveName(ItemStack itemStack, Player viewer) {
      return itemStack != null && this.canTranslateFor(viewer);
   }
}


