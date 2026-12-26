package net.zaminmc.zaminshop.platform.reflect;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Immutable snapshot of the server class layout, discovered at runtime from a server
 * implementation anchor. Describes the CraftBukkit package root, the optional version token of a
 * legacy versioned layout, and the ordered NMS root packages to probe. Nothing here is read from
 * hardcoded per-version tables; the version token is supporting metadata for diagnostics, never
 * the primary truth of what exists on the server.
 */
public final class ServerLayout {
   private final String craftbukkitPackage;
   private final String versionToken;
   private final List<String> nmsRoots;

   ServerLayout(String craftbukkitPackage, String versionToken, List<String> nmsRoots) {
      this.craftbukkitPackage = craftbukkitPackage;
      this.versionToken = versionToken;
      this.nmsRoots = Collections.unmodifiableList(new ArrayList<String>(nmsRoots));
   }

   /** Root package of the server implementation classes, for example {@code org.bukkit.craftbukkit.v1_20_R1}. */
   public String getCraftbukkitPackage() {
      return this.craftbukkitPackage;
   }

   /** Version token such as {@code v1_20_R1}, or {@code null} on modern unversioned layouts. */
   public String getVersionToken() {
      return this.versionToken;
   }

   /** {@code true} for legacy {@code org.bukkit.craftbukkit.vX_Y_RZ} layouts, {@code false} for modern ones. */
   public boolean isVersioned() {
      return this.versionToken != null;
   }

   /** Ordered NMS root packages to probe, most likely first. */
   public List<String> getNmsRoots() {
      return this.nmsRoots;
   }

   public String describe() {
      return "ServerLayout[craftbukkit=" + this.craftbukkitPackage
            + ", version=" + (this.versionToken == null ? "unversioned" : this.versionToken)
            + ", nmsRoots=" + this.nmsRoots + "]";
   }
}
