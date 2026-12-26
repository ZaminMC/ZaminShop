package net.zaminmc.zaminshop.libs.deluxemenus.utils;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Version number encoding for the embedded engine's feature gates. Deliberately free
 * of Bukkit references so the mapping can be unit tested without a server.
 *
 * <p>The upstream Triumph-GUI style scheme encoded "1.16.5" as {@code 1165} and
 * compared it against constants such as {@code 1_16} ({@code 116}). That encoding is
 * not monotonic across the 1.8/1.9 boundary: "1.8.8" became {@code 188}, which as an
 * integer is greater than {@code 116}, so on 1.8.8 every gate up to 1.19 was wrongly
 * true (PDC meta, EntityPickupItemEvent, Damageable, main-hand accessors, ...) and the
 * engine classloaded modern Bukkit classes that do not exist on legacy servers.</p>
 *
 * <p>The scheme is now {@code major * 10000 + minor * 100 + patch}, monotonic across
 * 1.8.8 (10808), 1.9 (10900), 1.9.4 (10904), 1.10.2 (11002), 1.16.5 (11605),
 * 1.21.10 (12110) and the 26.x era (26.4 → 260400).</p>
 */
final class ServerVersionNumber {

    /** Matches the leading {@code major.minor[.patch]} of a Bukkit version string. */
    private static final Pattern VERSION_PATTERN = Pattern.compile("\\d+\\.\\d+(?:\\.\\d+)?");

    private ServerVersionNumber() {
    }

    /**
     * Parses the leading version components of a Bukkit version string (for example
     * "1.8.8-R0.1-SNAPSHOT") into the monotonic encoding above.
     *
     * @return the encoded version, or {@code -1} when the string has no parseable version
     */
    static int parse(String bukkitVersion) {
        if (bukkitVersion == null) {
            return -1;
        }

        final Matcher matcher = VERSION_PATTERN.matcher(bukkitVersion);
        if (!matcher.find()) {
            return -1;
        }

        final String[] parts = matcher.group().split("\\.");
        final int major = Integer.parseInt(parts[0]);
        final int minor = Integer.parseInt(parts[1]);
        final int patch = parts.length > 2 ? Integer.parseInt(parts[2]) : 0;
        return major * 10000 + minor * 100 + patch;
    }
}
