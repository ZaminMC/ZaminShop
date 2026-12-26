package net.zaminmc.zaminshop.service.input;

import com.tcoded.folialib.FoliaLib;
import de.rapha149.signgui.SignGUI;
import de.rapha149.signgui.SignGUIResult;
import de.rapha149.signgui.exception.SignGUIException;
import de.rapha149.signgui.exception.SignGUIVersionException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.plugin.EventExecutor;

final class SignInputBackend implements InputBackend {
   private static final String PAPER_UNCHECKED_SIGN_CHANGE_EVENT = "io.papermc.paper.event.packet.UncheckedSignChangeEvent";
   private static final String PAPER_POSITION = "io.papermc.paper.math.Position";
   private static final String PAPER_SIGN_SIDE = "org.bukkit.block.sign.Side";
   private final MenuInputService service;
   private final Listener nativePaperListener = new Listener() {
   };
   private boolean nativePaperListenerRegistered;

   SignInputBackend(MenuInputService service) {
      this.service = service;
      this.registerNativePaperListener();
   }

   @Override
   public InputMode mode() {
      return InputMode.SIGN;
   }

   @Override
   public InputBackendAvailability availability(InputSession session) {
      if (this.hasNativePaperSupport()) {
         return InputBackendAvailability.available();
      }
      if (this.isFoliaRuntime()) {
         return InputBackendAvailability.unavailable(
            "sign-folia-native-missing",
            "Sign input is unavailable on this Folia runtime. Falling back to CHAT."
         );
      }

      try {
         SignGUI.builder();
         return InputBackendAvailability.available();
      } catch (SignGUIVersionException exception) {
         return InputBackendAvailability.unavailable(
            "signgui-version-unsupported",
            "Sign input is unavailable on this server version. Falling back to CHAT.",
            exception
         );
      } catch (RuntimeException | LinkageError exception) {
         return InputBackendAvailability.unavailable(
            "signgui-init-failed",
            "Sign input could not be initialized. Falling back to CHAT.",
            exception
         );
      }
   }

   @Override
   public void open(InputSession session) throws Exception {
      Player player = session.getPlayer();
      this.service.detachSourceMenu(session);
      player.closeInventory();
      session.setTimeoutTask(
         this.service.getPlugin().scheduler().runAtEntityLater(
            player,
            ignored -> this.service.handleTimeout(session),
            Math.max(20L, this.service.chatTimeoutSeconds() * 20L)
         )
      );

      if (this.hasNativePaperSupport() && this.openNativePaperSign(session)) {
         this.service.finishBackendTransition(session);
         return;
      }

      this.openSignGui(session);
      this.service.finishBackendTransition(session);
   }

   @Override
   public boolean handleInventoryClick(org.bukkit.event.inventory.InventoryClickEvent event, InputSession session) {
      return false;
   }

   @Override
   public boolean handleInventoryClose(org.bukkit.event.inventory.InventoryCloseEvent event, InputSession session) {
      return false;
   }

   @Override
   public void cancel(InputSession session, InputCancelReason reason) {
      session.cancelTimeout();
      session.setSignLocation(null);
      session.setPaperVirtualSign(false);
      Player player = session.getPlayer();
      if (player != null && player.isOnline()) {
         try {
            player.closeInventory();
         } catch (RuntimeException exception) {
            if (net.zaminmc.zaminshop.config.Settings.debug) {
               this.service.getPlugin().debug("Input sign | close failed during cancel: " + exception.getClass().getSimpleName() + " | " + exception.getMessage());
            }
         }
      }
   }

   @Override
   public void clearPlayer(Player player) {
   }

   @Override
   public void shutdown() {
      if (this.nativePaperListenerRegistered) {
         org.bukkit.event.HandlerList.unregisterAll(this.nativePaperListener);
         this.nativePaperListenerRegistered = false;
      }
   }

   private boolean isFoliaRuntime() {
      FoliaLib foliaLib = net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin.foliaLib();
      return foliaLib != null && foliaLib.isFolia();
   }

   private void openSignGui(InputSession session) throws SignGUIException, SignGUIVersionException {
      List<String> promptLines = this.linesFor(session.getPurpose());
      if (net.zaminmc.zaminshop.config.Settings.debug) {
         this.service.getPlugin().debug("Input sign | opening SignGUI for " + session.getPlayer().getName() + " (" + session.getPurpose().name() + ")");
      }
      SignGUI signGui = SignGUI.builder()
         .setLines(this.fixedLines(promptLines))
         .setHandler((player, result) -> {
            this.handleSignGuiSubmit(player, session, result);
            return Collections.emptyList();
         })
         .callHandlerSynchronously(this.service.getPlugin())
         .build();
      signGui.open(session.getPlayer());
   }

   private void handleSignGuiSubmit(Player player, InputSession session, SignGUIResult result) {
      if (player == null || session == null) {
         return;
      }

      final String submitted = this.extractConfiguredLine(result, session);
      if (net.zaminmc.zaminshop.config.Settings.debug) {
         this.service.getPlugin().debug("Input sign | received '" + submitted + "' from " + player.getName() + " (" + session.getPurpose().name() + ")");
      }
      this.service.getPlugin().scheduler().runAtEntityLater(player, ignored -> this.service.submit(session, submitted, false), 1L);
   }

   private boolean hasNativePaperSupport() {
      return this.nativePaperListenerRegistered && this.findOpenVirtualSignMethod(Player.class) != null;
   }

   private boolean openNativePaperSign(InputSession session) {
      Player player = session.getPlayer();
      if (player == null) {
         return false;
      }

      try {
         Class<?> positionType = Class.forName(PAPER_POSITION);
         Class<?> sideType = Class.forName(PAPER_SIGN_SIDE);
         Method block = positionType.getMethod("block", Integer.TYPE, Integer.TYPE, Integer.TYPE);
         Location location = player.getLocation().getBlock().getLocation();
         Object position = block.invoke(null, Integer.valueOf(location.getBlockX()), Integer.valueOf(location.getBlockY()), Integer.valueOf(location.getBlockZ()));
         Object frontSide = Enum.valueOf((Class<Enum>)sideType.asSubclass(Enum.class), "FRONT");
         Method openVirtualSign = this.findOpenVirtualSignMethod(player.getClass());
         if (openVirtualSign == null) {
            return false;
         }

         session.setSignLocation(location);
         session.setPaperVirtualSign(true);
         openVirtualSign.invoke(player, position, frontSide);
         return true;
      } catch (Throwable exception) {
         if (net.zaminmc.zaminshop.config.Settings.debug) {
            this.service.getPlugin().debug("Input sign | native Paper sign open failed: " + exception.getClass().getSimpleName() + " | " + exception.getMessage());
         }
         session.setSignLocation(null);
         session.setPaperVirtualSign(false);
         return false;
      }
   }

   private Method findOpenVirtualSignMethod(Class<?> playerType) {
      if (playerType == null) {
         return null;
      }

      try {
         Class<?> positionType = Class.forName(PAPER_POSITION);
         Class<?> sideType = Class.forName(PAPER_SIGN_SIDE);
         try {
            return playerType.getMethod("openVirtualSign", positionType, sideType);
         } catch (NoSuchMethodException ignored) {
         }

         for(Method method : playerType.getMethods()) {
            if (!"openVirtualSign".equals(method.getName()) || method.getParameterTypes().length != 2) {
               continue;
            }

            Class<?>[] parameters = method.getParameterTypes();
            if ((parameters[0].isAssignableFrom(positionType) || positionType.isAssignableFrom(parameters[0]))
               && (parameters[1].isAssignableFrom(sideType) || sideType.isAssignableFrom(parameters[1]))) {
               return method;
            }
         }
      } catch (Throwable ignored) {
      }

      return null;
   }

   private void registerNativePaperListener() {
      if (this.nativePaperListenerRegistered) {
         return;
      }

      try {
         Class<?> rawEventClass = Class.forName(PAPER_UNCHECKED_SIGN_CHANGE_EVENT);
         if (!Event.class.isAssignableFrom(rawEventClass)) {
            return;
         }

         @SuppressWarnings("unchecked")
         Class<? extends Event> eventClass = (Class<? extends Event>)rawEventClass;
         Bukkit.getPluginManager().registerEvent(
            eventClass,
            this.nativePaperListener,
            EventPriority.HIGHEST,
            new EventExecutor() {
               @Override
               public void execute(Listener listener, Event event) {
                  SignInputBackend.this.handleNativePaperSignEvent(event);
               }
            },
            this.service.getPlugin(),
            false
         );
         this.nativePaperListenerRegistered = true;
      } catch (Throwable exception) {
         this.nativePaperListenerRegistered = false;
         if (net.zaminmc.zaminshop.config.Settings.debug) {
            this.service.getPlugin().debug("Input sign | native Paper sign listener unavailable: " + exception.getClass().getSimpleName() + " | " + exception.getMessage());
         }
      }
   }

   private void handleNativePaperSignEvent(Event event) {
      if (event == null) {
         return;
      }

      Player player = this.extractPaperEventPlayer(event);
      if (player == null) {
         return;
      }

      InputSession session = this.service.activeSession(player.getUniqueId());
      if (session == null || session.getResolvedMode() != InputMode.SIGN || !session.isPaperVirtualSign()) {
         return;
      }

      if (event instanceof Cancellable) {
         ((Cancellable)event).setCancelled(true);
      }

      final String submitted = this.extractPaperEventInput(event, session);
      this.service.getPlugin().scheduler().runAtEntityLater(player, ignored -> this.service.submit(session, submitted, false), 1L);
   }

   private Player extractPaperEventPlayer(Event event) {
      try {
         Object player = event.getClass().getMethod("getPlayer").invoke(event);
         return player instanceof Player ? (Player)player : null;
      } catch (ReflectiveOperationException ignored) {
         return null;
      }
   }

   private String extractPaperEventInput(Event event, InputSession session) {
      try {
         Method linesMethod;
         try {
            linesMethod = event.getClass().getMethod("lines");
         } catch (NoSuchMethodException ignored) {
            linesMethod = event.getClass().getMethod("getLines");
         }
         Object linesValue = linesMethod.invoke(event);
         if (!(linesValue instanceof List)) {
            return "";
         }

         List<?> rawLines = (List<?>)linesValue;
         String[] lines = new String[rawLines.size()];
         for(int index = 0; index < rawLines.size(); index++) {
            Object value = rawLines.get(index);
            lines[index] = this.extractPlainComponentText(value);
         }
         return this.extractConfiguredLine(lines, session);
      } catch (Throwable exception) {
         if (net.zaminmc.zaminshop.config.Settings.debug) {
            this.service.getPlugin().debug("Input sign | native Paper sign input extraction failed: " + exception.getClass().getSimpleName() + " | " + exception.getMessage());
         }
         return "";
      }
   }

   private String extractConfiguredLine(SignGUIResult result, InputSession session) {
      String[] lines = this.extractResultLines(result);
      return this.extractConfiguredLine(lines, session);
   }

   private String extractConfiguredLine(String[] lines, InputSession session) {
      if (lines == null || lines.length == 0) {
         return "";
      }

      int configuredIndex = Math.max(0, Math.min(3, (int)this.service.guiLong("input.sign.input-line", 0L)));
      String configured = this.normalizeSignLine(configuredIndex < lines.length ? lines[configuredIndex] : lines[0]);
      if (!configured.isEmpty() && !this.matchesPromptLine(configured, session, configuredIndex)) {
         return configured;
      }

      for(int index = 0; index < lines.length; index++) {
         if (this.isIgnoredLine(index)) {
            continue;
         }
         String fallback = this.normalizeSignLine(lines[index]);
         if (!fallback.isEmpty() && !this.matchesPromptLine(fallback, session, index)) {
            return fallback;
         }
      }

      return "";
   }

   private String normalizeSignLine(String value) {
      return this.service.normalizeInput(org.bukkit.ChatColor.stripColor(value == null ? "" : value));
   }

   private String extractPlainComponentText(Object component) {
      if (component == null) {
         return "";
      }
      if (component instanceof String) {
         return (String)component;
      }

      try {
         Class<?> serializerClass = Class.forName("net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer");
         Object serializer = serializerClass.getMethod("plainText").invoke(null);
         Method serialize = serializer.getClass().getMethod("serialize", Class.forName("net.kyori.adventure.text.Component"));
         Object value = serialize.invoke(serializer, component);
         return value == null ? "" : value.toString();
      } catch (Throwable ignored) {
         return String.valueOf(component);
      }
   }

   private boolean matchesPromptLine(String value, InputSession session, int lineIndex) {
      if (value == null || value.isEmpty() || session == null) {
         return false;
      }
      if (this.isIgnoredLine(lineIndex)) {
         return true;
      }

      List<String> prompts = this.linesFor(session.getPurpose());
      if (lineIndex < 0 || lineIndex >= prompts.size()) {
         return false;
      }

      String prompt = this.service.normalizeInput(org.bukkit.ChatColor.stripColor(org.bukkit.ChatColor.translateAlternateColorCodes('&', prompts.get(lineIndex))));
      return value.equals(prompt);
   }

   private List<String> linesFor(InputPurpose purpose) {
      if (this.service.getPlugin().getConfigGuiSettings() == null || this.service.getPlugin().getConfigGuiSettings().getConfig() == null) {
         return Collections.emptyList();
      }
      return this.service
         .getPlugin()
         .getConfigGuiSettings()
         .getConfig()
         .getStringList(purpose == InputPurpose.SEARCH ? "input.sign.lines.search" : "input.sign.lines.amount");
   }

   private String[] fixedLines(List<String> lines) {
      String[] fixed = new String[]{"", "", "", ""};
      if (lines == null) {
         return fixed;
      }

      for(int index = 0; index < fixed.length && index < lines.size(); index++) {
         fixed[index] = lines.get(index) == null ? "" : org.bukkit.ChatColor.translateAlternateColorCodes('&', lines.get(index));
      }
      return fixed;
   }

   private String[] extractResultLines(SignGUIResult result) {
      if (result == null) {
         return null;
      }

      List<String> resolved = new ArrayList<String>(4);
      for (int index = 0; index < 4; index++) {
         String line = this.extractResultLine(result, index);
         resolved.add(line == null ? "" : line);
      }
      return resolved.toArray(new String[0]);
   }

   private String extractResultLine(SignGUIResult result, int index) {
      if (result == null || index < 0) {
         return "";
      }

      try {
         return result.getLineWithoutColor(index);
      } catch (RuntimeException ignored) {
      }

      try {
         String[] lines = result.getLinesWithoutColor();
         return lines != null && index < lines.length ? lines[index] : "";
      } catch (RuntimeException ignored) {
      }

      try {
         return org.bukkit.ChatColor.stripColor(result.getLine(index));
      } catch (RuntimeException ignored) {
      }

      return "";
   }

   private boolean isIgnoredLine(int lineIndex) {
      if (lineIndex < 0) {
         return false;
      }

      List<String> configured = this.service.guiStringList("input.sign.ignored-lines");
      if (configured.isEmpty()) {
         return false;
      }

      String expected = String.valueOf(lineIndex);
      return configured.contains(expected);
   }
}
