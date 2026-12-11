package net.zaminmc.zaminshop.feature.shop;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.config.canonical.CanonicalSoundSpec;
import net.zaminmc.zaminshop.gui.menu.ZMenuActionParser;
import net.zaminmc.zaminshop.gui.menu.model.ZAction;
import net.zaminmc.zaminshop.platform.capability.ServerCapabilityDetector;
import com.tcoded.folialib.impl.PlatformScheduler;
import net.zaminmc.zaminshop.platform.sound.ResolvedSound;
import net.zaminmc.zaminshop.platform.sound.SoundResolver;
import net.zaminmc.zaminshop.util.ChatUtils;
import net.zaminmc.zaminshop.util.PlaceholderUtils;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

final class ShopMenuOpenActionService {
   private final ZaminShopPlugin plugin;
   private final PlatformScheduler scheduler;
   private final SoundResolver soundResolver;

   ShopMenuOpenActionService(ZaminShopPlugin plugin, PlatformScheduler scheduler) {
      this.plugin = plugin;
      this.scheduler = scheduler;
      this.soundResolver = new SoundResolver(new ServerCapabilityDetector().detect());
   }

   void execute(Player player, String menuId) {
      if (this.plugin.getMenuRegistry() == null || this.plugin.getMenuRegistry().get(menuId) == null) {
         return;
      }

      for(String rawAction : this.plugin.getMenuRegistry().get(menuId).getOpenActions()) {
         this.executeAction(player, ZMenuActionParser.parse(rawAction));
      }
   }

   private void executeAction(Player player, ZAction action) {
      switch (action.getType()) {
         case MESSAGE:
            player.sendMessage(ChatUtils.fixColors(PlaceholderUtils.apply(player, action.getArgument())));
            break;
         case BROADCAST:
            Bukkit.broadcastMessage(ChatUtils.fixColors(PlaceholderUtils.apply(player, action.getArgument())));
            break;
         case PLAYER:
            this.scheduler.runAtEntity(player, ignored -> Bukkit.dispatchCommand(player, stripLeadingSlash(PlaceholderUtils.apply(player, action.getArgument()))));
            break;
         case CONSOLE:
            this.scheduler.runNextTick(ignored -> Bukkit.dispatchCommand(Bukkit.getConsoleSender(), stripLeadingSlash(PlaceholderUtils.apply(player, action.getArgument()))));
            break;
         case CHAT:
            this.scheduler.runAtEntity(player, ignored -> player.chat(PlaceholderUtils.apply(player, action.getArgument())));
            break;
         case SOUND:
         case RAWSOUND:
            this.playSound(player, action.getArgument());
            break;
         default:
            break;
      }
   }

   private void playSound(Player player, String soundName) {
      if (soundName == null || soundName.trim().isEmpty()) {
         return;
      }

      String[] parts = soundName.trim().split("\\s+");
      float volume = parseFloatOrDefault(parts, 1, 1.0F);
      float pitch = parseFloatOrDefault(parts, 2, 1.0F);
      ResolvedSound resolvedSound = this.soundResolver.resolve(new CanonicalSoundSpec(parts[0]));
      if (resolvedSound == null) {
         return;
      }

      if (resolvedSound.isModern()) {
         player.playSound(player.getLocation(), resolvedSound.getModernSoundKey(), volume, pitch);
      } else {
         player.playSound(player.getLocation(), resolvedSound.getLegacySound(), volume, pitch);
      }
   }

   private static float parseFloatOrDefault(String[] parts, int index, float defaultValue) {
      if (parts.length <= index) {
         return defaultValue;
      }

      try {
         return Float.parseFloat(parts[index]);
      } catch (NumberFormatException exception) {
         return defaultValue;
      }
   }

   private static String stripLeadingSlash(String command) {
      return command != null && command.startsWith("/") ? command.substring(1) : command;
   }
}
