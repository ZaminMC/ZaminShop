package com.zamin.zaminshop.feature.shop;

import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.gui.menu.ZMenuActionParser;
import com.zamin.zaminshop.gui.menu.model.ZAction;
import com.zamin.zaminshop.platform.capability.ServerCapabilityDetector;
import com.tcoded.folialib.impl.PlatformScheduler;
import com.zamin.zaminshop.service.sound.ConfiguredSoundSupport;
import com.zamin.zaminshop.util.ChatUtils;
import com.zamin.zaminshop.util.PlaceholderUtils;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

final class ShopMenuOpenActionService {
   private final ZaminShopPlugin plugin;
   private final PlatformScheduler scheduler;
   private final ConfiguredSoundSupport configuredSoundSupport;

   ShopMenuOpenActionService(ZaminShopPlugin plugin, PlatformScheduler scheduler) {
      this.plugin = plugin;
      this.scheduler = scheduler;
      this.configuredSoundSupport = new ConfiguredSoundSupport(new ServerCapabilityDetector().detect());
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
      this.configuredSoundSupport.play(player, soundName, 1.0F, 1.0F);
   }

   private static String stripLeadingSlash(String command) {
      return command != null && command.startsWith("/") ? command.substring(1) : command;
   }
}
