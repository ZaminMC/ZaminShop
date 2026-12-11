package net.zaminmc.zaminshop.command.shop;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.common.support.ZaminSubCommand;
import net.zaminmc.zaminshop.service.notification.NotificationKey;
import net.zaminmc.zaminshop.service.paste.HelpChatPasteService;
import net.zaminmc.zaminshop.service.render.ChestMenuRenderService;
import net.zaminmc.zaminshop.service.render.ChestTargetResolver;
import net.zaminmc.zaminshop.service.render.RenderResult;
import net.zaminmc.zaminshop.service.render.RenderWarning;
import net.zaminmc.zaminshop.util.ChatUtils;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import org.bukkit.entity.Player;

public final class RenderSubcommand extends ZaminSubCommand {
   private final ChestTargetResolver targetResolver;
   private final ChestMenuRenderService renderService;

   public RenderSubcommand() {
      this(new ChestTargetResolver(), new ChestMenuRenderService(ZaminShopPlugin.getInstance() == null ? null : ZaminShopPlugin.getInstance().getItemManager()));
   }

   RenderSubcommand(ChestTargetResolver targetResolver, ChestMenuRenderService renderService) {
      this.aliases.add("render");
      this.aliases.add("render_menu");
      this.correctUsage = "/zaminshop render";
      this.permission = "zaminshop.admin.render";
      this.senderMustBePlayer = false;
      this.targetResolver = targetResolver;
      this.renderService = renderService;
   }

   @Override
   public void execute() {
      if (!(this.sender instanceof Player)) {
         this.msgConfig("messages.cmd.zaminshop.render.player-only");
         return;
      }

      Player player = (Player)this.sender;
      ChestTargetResolver.Resolution resolution = this.targetResolver.resolve(player);
      if (resolution.getState() == ChestTargetResolver.Resolution.State.NO_TARGET) {
         this.notice(NotificationKey.INVALID_COMMAND, ChatUtils.fixColors(this.main.getLanguageManager().get("messages.cmd.zaminshop.render.no-target")));
         return;
      }
      if (resolution.getState() == ChestTargetResolver.Resolution.State.UNSUPPORTED) {
         this.notice(NotificationKey.INVALID_COMMAND, ChatUtils.fixColors(this.main.getLanguageManager().get("messages.cmd.zaminshop.render.unsupported")));
         return;
      }

      RenderResult result = this.renderService.render(resolution.getTitle(), resolution.getInventory().getContents(), resolution.getSize(), true);
      if (this.main.getPasteService() == null) {
         this.saveAndReportFallback(result, "Paste support is not available right now.");
         return;
      }

      this.msgConfig("messages.cmd.zaminshop.render.creating");
      this.main.getPasteService().uploadAsync(result.getYaml(), pasteResult -> {
         if (pasteResult.isSuccess()) {
            this.msg(ChatUtils.fixColors(
               this.main.getLanguageManager().get(
                  "messages.cmd.zaminshop.render.success",
                  "%count%", String.valueOf(result.getRenderedItems()),
                  "%rows%", String.valueOf(result.getRenderedRows()),
                  "%source_rows%", String.valueOf(result.getSourceRows()),
                  "%url%", pasteResult.getUrl()
               )
            ));
            this.sendWarnings(result.getWarnings());
            return;
         }

         this.main.getLogger().warning("Could not upload rendered menu paste: " + pasteResult.getErrorMessage());
         if (pasteResult.getError() != null) {
            this.main.debug("Render paste upload failed: " + pasteResult.getError().getClass().getSimpleName());
         }
         this.saveAndReportFallback(result, pasteResult.getErrorMessage());
      });
   }

   private void saveAndReportFallback(RenderResult result, String reason) {
      File file = this.writeFallbackFile(result.getYaml(), result.getRenderedRows());
      if (file != null) {
         this.msg(ChatUtils.fixColors(
            this.main.getLanguageManager().get(
               "messages.cmd.zaminshop.render.saved-local",
               "%count%", String.valueOf(result.getRenderedItems()),
               "%rows%", String.valueOf(result.getRenderedRows()),
               "%reason%", reason == null ? "unknown error" : reason,
               "%file%", file.getAbsolutePath()
            )
         ));
      } else {
         this.notice(NotificationKey.INVALID_COMMAND, ChatUtils.fixColors(this.main.getLanguageManager().get("messages.cmd.zaminshop.render.failed")));
      }
      this.sendWarnings(result.getWarnings());
   }

   private File writeFallbackFile(String yaml, int rows) {
      File folder = new File(this.main.getDataFolder(), "rendered-menus");
      if (!folder.exists() && !folder.mkdirs()) {
         return null;
      }

      String timestamp = new SimpleDateFormat("yyyyMMdd-HHmmss", Locale.ROOT).format(new Date());
      File file = new File(folder, "rendered-menu-" + rows + "rows-" + timestamp + ".yml");
      try {
         Files.write(file.toPath(), yaml.getBytes(StandardCharsets.UTF_8));
         return file;
      } catch (IOException exception) {
         this.main.debug("Could not save rendered menu locally: " + exception.getClass().getSimpleName());
         return null;
      }
   }

   private void sendWarnings(List<RenderWarning> warnings) {
      if (warnings == null || warnings.isEmpty()) {
         return;
      }

      List<String> lines = new ArrayList<String>();
      for (RenderWarning warning : warnings) {
         lines.add(ChatUtils.fixColors("&eRender warning &8(slot " + warning.getSourceSlot() + "): &f" + warning.getMessage()));
      }
      this.msgLines(lines);
   }
}
