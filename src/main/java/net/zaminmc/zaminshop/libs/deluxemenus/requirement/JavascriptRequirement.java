package net.zaminmc.zaminshop.libs.deluxemenus.requirement;

import net.zaminmc.zaminshop.libs.deluxemenus.DeluxeMenusEngine;
import net.zaminmc.zaminshop.libs.deluxemenus.menu.MenuHolder;
import net.zaminmc.zaminshop.libs.deluxemenus.utils.DebugLevel;
import java.util.logging.Level;
import javax.script.ScriptEngine;
import javax.script.ScriptEngineManager;
import javax.script.ScriptException;
import org.bukkit.Bukkit;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.ServicesManager;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Javascript requirement resolved purely through {@code javax.script}. Upstream shaded
 * its own Nashorn ({@code org.openjdk.nashorn}); the embedded engine does not carry that
 * dependency, so the engine is looked up by name instead: on Java 8 servers (including
 * Spigot 1.8.8) the built-in Nashorn provides a "JavaScript" engine, and on modern servers
 * a bundled "nashorn"/"JavaScript" engine (or another provider registering the engine)
 * is picked up. When no JS engine is available the requirement logs once and evaluates
 * to {@code false}.
 */
public class JavascriptRequirement extends Requirement {

  private final ServicesManager manager = Bukkit.getServer().getServicesManager();
  private static ScriptEngineManager engine;
  private static volatile ScriptEngine scriptEngine;
  private static boolean engineUnavailableLogged = false;
  private final DeluxeMenusEngine plugin;
  private final String expression;

  public JavascriptRequirement(final @NotNull DeluxeMenusEngine plugin, String expression) {
    this.plugin = plugin;
    this.expression = expression;
    if (engine == null) {
      synchronized (JavascriptRequirement.class) {
        if (engine == null) {
          if (manager.isProvidedFor(ScriptEngineManager.class)) {
            final RegisteredServiceProvider provider = manager.getRegistration(ScriptEngineManager.class);
            engine = (ScriptEngineManager) provider.getProvider();
          } else {
            engine = new ScriptEngineManager();
            manager.register(ScriptEngineManager.class, engine, plugin.getHostPlugin(), ServicePriority.Highest);
          }
          engine.put("BukkitServer", Bukkit.getServer());
          scriptEngine = resolveScriptEngine(engine);
        }
      }
    }
  }

  @Nullable
  private static ScriptEngine resolveScriptEngine(@NotNull final ScriptEngineManager manager) {
    ScriptEngine resolved = manager.getEngineByName("JavaScript");
    if (resolved == null) {
      resolved = manager.getEngineByName("javascript");
    }
    if (resolved == null) {
      resolved = manager.getEngineByName("nashorn");
    }
    return resolved;
  }

  @Override
  public boolean evaluate(MenuHolder holder) {

    if (scriptEngine == null) {
      if (!engineUnavailableLogged) {
        engineUnavailableLogged = true;
        plugin.debug(
            DebugLevel.HIGHEST,
            Level.WARNING,
            "No JavaScript script engine is available on this server (Nashorn is not bundled on Java 15+).",
            "The 'javascript' requirement will always evaluate to false unless a JS engine provider is installed."
        );
      }
      return false;
    }

    String exp = holder.setPlaceholdersAndArguments(expression);
    try {

      scriptEngine.put("BukkitPlayer", holder.getViewer());
      Object result = scriptEngine.eval(exp);

      if (!(result instanceof Boolean)) {
        plugin.debug(
            DebugLevel.HIGHEST,
            Level.WARNING,
            "Requirement javascript <" + this.expression + "> is invalid and does not return a boolean!"
        );
        return false;
      }

      return (boolean) result;

    } catch (final ScriptException | NullPointerException exception) {
      plugin.debug(
          DebugLevel.HIGHEST,
          Level.WARNING,
          "Error in requirement javascript syntax - " + this.expression
      );

      plugin.printStacktrace(
          "Error in requirement javascript syntax - " + this.expression,
          exception
      );
      return false;
    }
  }

}
