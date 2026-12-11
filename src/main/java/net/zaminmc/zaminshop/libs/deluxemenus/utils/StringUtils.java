package net.zaminmc.zaminshop.libs.deluxemenus.utils;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import me.clip.placeholderapi.PlaceholderAPI;
import net.zaminmc.zaminshop.libs.deluxemenus.placeholder.EnginePlaceholderResolver;
import org.bukkit.Color;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Legacy (&-code) text handling. The upstream engine parsed text into Adventure
 * {@code Component}s; the embedded engine treats all menu config text as legacy
 * '&'-coded strings so it runs on Spigot 1.8.8 without any kyori classes on the
 * classpath.
 */
public class StringUtils {

    private static final char SECTION_CHAR = '§';
    private static final String COLOR_CODES = "0123456789AaBbCcDdEeFfKkLlMmNnOoRrXx";

    private final static Pattern HEX_PATTERN = Pattern
            .compile("&(#[a-f0-9]{6})", Pattern.CASE_INSENSITIVE);

    /**
     * Translates the ampersand color codes like '&7' to their section symbol counterparts like '§7'.
     * <br>
     * It also translates hex colors like '&#aaFF00' to their section symbol counterparts like '§x§a§a§F§F§0§0'.
     *
     * @param input The string in which to translate the color codes.
     * @return The string with the translated colors.
     */
    @NotNull
    public static String legacyColor(@NotNull String input) {
        final Matcher matcher = HEX_PATTERN.matcher(input);
        // StringBuffer: Matcher#appendReplacement(StringBuilder) is a Java 9+ overload.
        final StringBuffer builder = new StringBuffer();

        while (matcher.find()) {
            final StringBuffer replacement = new StringBuffer().append(SECTION_CHAR).append('x');
            for (final char character : matcher.group(1).substring(1).toCharArray()) {
                replacement.append(SECTION_CHAR).append(character);
            }
            matcher.appendReplacement(builder, Matcher.quoteReplacement(replacement.toString()));
        }
        matcher.appendTail(builder);

        final char[] characters = builder.toString().toCharArray();
        for (int i = 0; i < characters.length - 1; i++) {
            if (characters[i] != '&' || COLOR_CODES.indexOf(characters[i + 1]) == -1) continue;
            characters[i] = SECTION_CHAR;
            characters[i + 1] = Character.toLowerCase(characters[i + 1]);
        }

        return new String(characters);
    }

    /**
     * Legacy replacement for the upstream {@code Component}-returning {@code color(String)}.
     * Returns the input with all '&'-codes translated to section codes; already-present
     * section symbols (for example from PlaceholderAPI output) are honoured as-is.
     */
    @NotNull
    public static String color(@NotNull final String input) {
        return legacyColor(input);
    }

    /**
     * Parses item display name / lore text.
     * <p>
     * The {@code suppressDefaultItalics} parameter is kept for source compatibility with the
     * upstream API, but on legacy servers {@code ItemMeta#setDisplayName(String)} text is
     * rendered non-italic by default, so the flag has no effect here and the text is simply
     * color-translated.
     */
    @NotNull
    public static String colorItemText(@NotNull final String input, final boolean suppressDefaultItalics) {
        return color(input);
    }

    @NotNull
    public static String replacePlaceholdersAndArguments(@NotNull String input, final @Nullable Map<String, String> arguments,
                                                         final @Nullable Player player,
                                                         final boolean parsePlaceholdersInsideArguments,
                                                         final boolean parsePlaceholdersAfterArguments) {
        if (player == null) {
            return replaceArguments(input, arguments, null, parsePlaceholdersInsideArguments);
        }

        if (parsePlaceholdersAfterArguments) {
            return replacePlaceholders(replaceArguments(input, arguments, player, parsePlaceholdersInsideArguments), player);
        }

        return replaceArguments(replacePlaceholders(input, player), arguments, player, parsePlaceholdersInsideArguments);
    }

    /**
     * Whether PlaceholderAPI is installed on this server. Checked lazily through a
     * holder class so the PlaceholderAPI type itself is never loaded (and no
     * NoClassDefFoundError is thrown) when the plugin is absent — upstream shipped
     * as a standalone plugin with a hard PAPI dependency, the embedded engine runs
     * inside ZaminShop where PAPI is optional.
     */
    private static final class PlaceholderApiHolder {
        private static final boolean PRESENT = detect();

        private static boolean detect() {
            try {
                Class.forName("me.clip.placeholderapi.PlaceholderAPI");
                return true;
            } catch (Throwable throwable) {
                return false;
            }
        }
    }

    @NotNull
    public static String replacePlaceholders(final @NotNull String input, final @NotNull Player player) {
        // Host-provided resolver (installed by ZaminShop for its internal and
        // %zshop_*% placeholders). It handles the full placeholder pipeline
        // including PlaceholderAPI; returning null falls through to the plain
        // PlaceholderAPI pass so hosts without a resolver keep upstream behavior.
        final EnginePlaceholderResolver hostResolver = HostResolverHolder.RESOLVER;
        if (hostResolver != null) {
            final String resolved = hostResolver.resolve(player, input);
            if (resolved != null) {
                return resolved;
            }
        }

        if (!PlaceholderApiHolder.PRESENT) {
            // PAPI is not installed: placeholder strings are passed through untouched.
            return input;
        }
        return PlaceholderAPI.setPlaceholders(player, input);
    }

    /**
     * Holder for the optional host resolver. Kept in a holder class so the
     * resolver can be swapped at engine start/stop without touching every call
     * site.
     */
    private static final class HostResolverHolder {
        private static volatile EnginePlaceholderResolver RESOLVER;
    }

    /**
     * Installs (or replaces) the host placeholder resolver.
     *
     * @param resolver the resolver, or {@code null} to remove it again
     */
    public static void setHostPlaceholderResolver(@Nullable final EnginePlaceholderResolver resolver) {
        HostResolverHolder.RESOLVER = resolver;
    }

    @NotNull
    public static String replaceArguments(@NotNull String input, final @Nullable Map<String, String> arguments,
                                          final @Nullable Player player, boolean parsePlaceholdersInsideArguments) {
        if (arguments == null || arguments.isEmpty()) {
            return input;
        }

        for (final Map.Entry<String, String> entry : arguments.entrySet()) {
            final String value = player != null && parsePlaceholdersInsideArguments
                    ? replacePlaceholders(entry.getValue(), player)
                    : entry.getValue();
            input = input.replace("{" + entry.getKey() + "}", value);
        }

        return input;
    }

    @Nullable
    public static Color parseRGBColor(@NotNull final String input) {
        final String[] parts = input.split(",");
        try {
            return Color.fromRGB(
                    Integer.parseInt(parts[0].trim()),
                    Integer.parseInt(parts[1].trim()),
                    Integer.parseInt(parts[2].trim())
            );
        } catch (final Exception exception) {
            return null;
        }
    }
}
