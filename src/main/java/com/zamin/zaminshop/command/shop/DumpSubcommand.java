package com.zamin.zaminshop.command.shop;

import com.zamin.zaminshop.common.support.BSubCommand;
import com.zamin.zaminshop.config.Settings;
import com.zamin.zaminshop.config.menu.MenuValidationDiagnostic;
import com.zamin.zaminshop.feature.shop.ShopPackDefinition;
import com.zamin.zaminshop.feature.shop.loading.ShopConfigSource;
import com.zamin.zaminshop.feature.shop.loading.ShopLoadDiagnostic;
import com.zamin.zaminshop.feature.shop.loading.ShopLoadReport;
import com.zamin.zaminshop.service.notification.NotificationKey;
import com.zamin.zaminshop.service.overwatcher.OverwatcherFinding;
import com.zamin.zaminshop.util.ChatUtils;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;
import org.bukkit.configuration.file.FileConfiguration;

public final class DumpSubcommand extends BSubCommand {
   private static final int MAX_DIAGNOSTICS = 50;

   public DumpSubcommand() {
      this.aliases.add("dump");
      this.correctUsage = "/zaminshop dump [shop <pack>|category <category>]";
      this.permission = "zaminshop.admin.diagnostics";
      this.senderMustBePlayer = false;
   }

   @Override
   public void execute() {
      if (!Settings.pasteEnabled) {
         this.notice(NotificationKey.INVALID_COMMAND, ChatUtils.fixColors("&cPaste support is disabled in config.yml."));
         return;
      }
      if (this.main.getPasteService() == null) {
         this.notice(NotificationKey.INVALID_COMMAND, ChatUtils.fixColors("&cPaste support is not available right now."));
         return;
      }

      DumpContent content = this.resolveContent();
      if (content == null) {
         return;
      }

      this.msg(ChatUtils.fixColors("&7Creating support paste..."));
      this.main.getPasteService().uploadAsync(content.text, (result) -> {
         if (result.isSuccess()) {
            this.msg(ChatUtils.fixColors("&aPaste created: &f" + result.getUrl()));
            if (content.includeRawLink) {
               this.msg(ChatUtils.fixColors("&7Raw: &f" + result.getRawUrl()));
            }
            return;
         }

         this.main.getLogger().log(java.util.logging.Level.WARNING, "HelpChat paste upload failed: " + result.getErrorMessage(), result.getError());
         this.notice(NotificationKey.INVALID_COMMAND, ChatUtils.fixColors("&cCould not create the paste. Check the server log for the error."));
      });
   }

   private DumpContent resolveContent() {
      if (this.args.length == 0) {
         return new DumpContent(this.buildGeneralDump(), true);
      }
      if ("shop".equalsIgnoreCase(this.args[0])) {
         if (this.args.length < 2) {
            this.sendCorrectUsage();
            return null;
         }
         ShopPackDefinition pack = this.findPack(this.args[1]);
         if (pack == null) {
            this.notice(NotificationKey.INVALID_SHOP, ChatUtils.fixColors("&cUnknown shop pack: &f" + this.args[1]));
            return null;
         }
         return new DumpContent(this.buildYamlExport(pack.getMainFile(), "shop pack " + pack.getId()), true);
      }
      if ("category".equalsIgnoreCase(this.args[0])) {
         if (this.args.length < 2) {
            this.sendCorrectUsage();
            return null;
         }
         ShopConfigSource source = this.findCategory(this.args[1]);
         if (source == null) {
            this.notice(NotificationKey.INVALID_SHOP, ChatUtils.fixColors("&cUnknown category: &f" + this.args[1]));
            return null;
         }
         return new DumpContent(this.buildYamlExport(source.getFile(), "category " + source.getShopId()), true);
      }
      this.sendCorrectUsage();
      return null;
   }

   private String buildGeneralDump() {
      StringBuilder dump = new StringBuilder(4096);
      appendLine(dump, "ZaminShop support dump");
      appendLine(dump, "Generated: " + formatTimestamp(System.currentTimeMillis()));
      appendLine(dump, "Plugin version: " + this.main.getDescription().getVersion());
      appendLine(dump, "Server version: " + this.main.getServer().getVersion());
      appendLine(dump, "Bukkit version: " + this.main.getServer().getBukkitVersion());
      appendLine(dump, "Java version: " + System.getProperty("java.version"));
      appendLine(dump, "OS: " + System.getProperty("os.name") + " " + System.getProperty("os.version"));
      appendLine(dump, "");

      appendSection(dump, "Runtime");
      for (String line : this.main.buildDiagnosticsReport()) {
         appendLine(dump, line);
      }
      appendLine(dump, "Paste enabled: " + Settings.pasteEnabled + " | timeout-ms: " + Settings.pasteTimeoutMs + " | max-chars: " + Settings.pasteMaxChars);
      appendLine(dump, "Worth commands: " + Settings.worthCommandLabels);
      appendLine(dump, "Sell commands: " + Settings.sellCommandLabels);
      appendLine(dump, "Disabled hardcoded /zaminshop commands: " + Settings.disabledHardcodedCommands);
      appendLine(dump, "");

      appendSection(dump, "Integrations");
      appendLine(dump, "Economy providers: " + new ArrayList<String>(Settings.currencyProviderTypes.keySet()));
      appendLine(dump, "Permissions: " + (this.main.getPermissions() == null ? "Bukkit" : this.main.getPermissions().getProviderName()));
      appendLine(dump, "");

      appendSection(dump, "Configuration");
      appendLine(dump, "shops.search.enabled: " + Settings.searchEnabled);
      appendLine(dump, "safety.price-protection.enabled: " + Settings.overwatcherEnabled);
      appendLine(dump, "safety.transactions.enabled: " + Settings.transactionSafetyEnabled);
      appendLine(dump, "webhooks.enabled: " + this.main.getShopConfigs().getWebhooks().getConfig().getBoolean("enabled", false));
      appendLine(dump, "");

      appendSection(dump, "Shop load diagnostics");
      ShopLoadReport report = this.main.getShopManager() == null ? null : this.main.getShopManager().getLastLoadReport();
      if (report == null || report.getDiagnostics().isEmpty()) {
         appendLine(dump, "None");
      } else {
         int added = 0;
         for (ShopLoadDiagnostic diagnostic : report.getDiagnostics()) {
            if (diagnostic.getSeverity() == com.zamin.zaminshop.feature.shop.loading.ShopLoadSeverity.INFO) {
               continue;
            }
            appendLine(dump, diagnostic.format());
            if (++added >= MAX_DIAGNOSTICS) {
               break;
            }
         }
      }
      appendLine(dump, "");

      appendSection(dump, "Menu diagnostics");
      if (this.main.getMenuSettingsValidator() == null || this.main.getMenuSettingsValidator().getLastReport().getDiagnostics().isEmpty()) {
         appendLine(dump, "None");
      } else {
         int added = 0;
         for (MenuValidationDiagnostic diagnostic : this.main.getMenuSettingsValidator().getLastReport().getDiagnostics()) {
            appendLine(dump, diagnostic.format());
            if (++added >= MAX_DIAGNOSTICS) {
               break;
            }
         }
      }
      appendLine(dump, "");

      appendSection(dump, "Price safety findings");
      if (this.main.getOverwatcherService() == null || this.main.getOverwatcherService().getFindings().isEmpty()) {
         appendLine(dump, "None");
      } else {
         for (OverwatcherFinding finding : this.main.getOverwatcherService().getFindings()) {
            appendLine(dump, finding.getFindingId() + " | " + finding.getLevel() + " | " + finding.getShopId() + "/" + finding.getItemId() + " | " + finding.getReason());
         }
      }
      appendLine(dump, "");

      appendSection(dump, "Webhooks");
      appendWebhookSummary(dump, this.main.getShopConfigs().getWebhooks().getConfig());
      appendLine(dump, "");

      appendSection(dump, "Recent errors");
      appendLine(dump, "No dedicated recent error buffer is currently stored by the plugin. Check the server log around the time the problem happened.");
      return dump.toString();
   }

   private void appendWebhookSummary(StringBuilder dump, FileConfiguration config) {
      appendLine(dump, "enabled: " + config.getBoolean("enabled", false));
      appendLine(dump, "config-version: " + config.getInt("config-version", 2));
      if (!config.isConfigurationSection("events")) {
         return;
      }
      for (String eventId : config.getConfigurationSection("events").getKeys(false)) {
         appendLine(dump, "event " + eventId + ": enabled=" + config.getBoolean("events." + eventId + ".enabled", false)
            + ", channel=" + config.getString("events." + eventId + ".channel", "default"));
      }
   }

   private String buildYamlExport(File file, String label) {
      StringBuilder dump = new StringBuilder();
      dump.append("# ZaminShop ").append(label).append(" export").append('\n');
      dump.append("# Created by Zamin").append('\n');
      dump.append("# Generated: ").append(formatTimestamp(System.currentTimeMillis())).append('\n');
      dump.append('\n');
      dump.append(readFile(file));
      return dump.toString();
   }

   private ShopPackDefinition findPack(String input) {
      String normalized = normalize(input);
      for (ShopPackDefinition pack : this.main.getShopFileManager().getShopPacks()) {
         if (normalize(pack.getId()).equals(normalized)
            || normalize(pack.getFolderName()).equals(normalized)
            || normalize(pack.getMainFile().getName()).equals(normalized)
            || normalize(pack.getFolderName() + "/" + pack.getMainFileName()).equals(normalized)) {
            return pack;
         }
      }
      return null;
   }

   private ShopConfigSource findCategory(String input) {
      String normalized = normalize(input);
      ShopConfigSource match = null;
      for (ShopConfigSource source : this.main.getShopFileManager().getShopSources()) {
         if (normalize(source.getShopId()).equals(normalized)
            || normalize(source.getLocalShopId()).equals(normalized)
            || normalize(source.getFile().getName()).equals(normalized)) {
            if (match != null && !match.getShopId().equalsIgnoreCase(source.getShopId())) {
               this.notice(NotificationKey.INVALID_COMMAND, ChatUtils.fixColors("&cThat category name is ambiguous. Use the full pack:category id."));
               return null;
            }
            match = source;
         }
      }
      return match;
   }

   private static String normalize(String value) {
      if (value == null) {
         return "";
      }
      String normalized = value.trim().toLowerCase(Locale.ROOT);
      if (normalized.endsWith(".yml")) {
         normalized = normalized.substring(0, normalized.length() - 4);
      }
      return normalized;
   }

   private static String readFile(File file) {
      if (file == null || !file.isFile()) {
         return "# File not found";
      }
      try {
         return new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
      } catch (IOException exception) {
         return "# Could not read file: " + exception.getMessage();
      }
   }

   private static void appendSection(StringBuilder dump, String title) {
      appendLine(dump, "== " + title + " ==");
   }

   private static void appendLine(StringBuilder dump, String line) {
      dump.append(line == null ? "" : line).append('\n');
   }

   private static String formatTimestamp(long timestamp) {
      SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss z", Locale.ROOT);
      format.setTimeZone(TimeZone.getDefault());
      return format.format(new Date(timestamp));
   }

   private static final class DumpContent {
      private final String text;
      private final boolean includeRawLink;

      private DumpContent(String text, boolean includeRawLink) {
         this.text = text;
         this.includeRawLink = includeRawLink;
      }
   }
}

