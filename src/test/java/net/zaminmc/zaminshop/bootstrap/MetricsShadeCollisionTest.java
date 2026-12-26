package net.zaminmc.zaminshop.bootstrap;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * Guards against a shade-relocation collision on the bStats metrics package.
 *
 * <p>The build relocates {@code org.bstats} to {@code net.zaminmc.zaminshop.libs.metrics}
 * with the maven-shade-plugin. When a source file is vendored into that same package
 * (a copy of {@code org.bstats.bukkit.Metrics} under {@code src/main/java/.../libs/metrics/}),
 * two different classes with different constructor signatures end up at the same relocated
 * path: call sites compiled against the artifact expect
 * {@code Metrics.<init>(Lorg/bukkit/plugin/java/JavaPlugin;I)V} while the vendored copy
 * declares {@code Metrics(org.bukkit.plugin.Plugin, int)}. The shaded jar then enables
 * with {@code java.lang.NoSuchMethodError: Metrics.<init>} on every server version and
 * the plugin self-disables. This exact failure was reproduced live on Paper 1.16.5
 * (java 8) with the full third-party integration stack.</p>
 *
 * <p>The plugin sources must therefore never reference the shaded package name directly:
 * they use {@code org.bstats.*}, which the shade plugin rewrites. A vendored copy of
 * bStats under {@code src/main/java} is not allowed.</p>
 */
class MetricsShadeCollisionTest {

   /** The shade-plugin relocation target for org.bstats; forbidden in compiled sources. */
   private static final String SHADED_METRICS_PACKAGE = "net/zaminmc/zaminshop/libs/metrics";

   @Test
   void noCompiledMainClassReferencesTheShadedMetricsPackage() throws IOException, URISyntaxException {
      Path classesRoot = compiledClassesRoot();
      assertNotNull(classesRoot, "target/classes must be readable from the test classpath");

      List<Path> offenders = new ArrayList<Path>();
      try (Stream<Path> files = Files.walk(classesRoot)) {
         files.filter(path -> path.toString().endsWith(".class")).forEach(path -> {
            try {
               byte[] bytecode = Files.readAllBytes(path);
               String constantPool = new String(bytecode, java.nio.charset.StandardCharsets.ISO_8859_1);
               if (constantPool.contains(SHADED_METRICS_PACKAGE)) {
                  offenders.add(path);
               }
            } catch (IOException ignored) {
               // unreadable class file: not a shade collision signal
            }
         });
      }

      assertTrue(offenders.isEmpty(),
         "main classes must not reference the shaded package " + SHADED_METRICS_PACKAGE
            + " (a vendored bStats copy under libs/metrics collides with the shade relocation"
            + " and crashes plugin enable with NoSuchMethodError on Metrics.<init>): "
            + offenders);
   }

   @Test
   void noVendoredMetricsSourceUnderTheShadedPackage() {
      Path classesRoot = compiledClassesRoot();
      assertNotNull(classesRoot, "target/classes must be readable from the test classpath");

      // .../target/classes -> project root -> src/main/java/.../libs/metrics
      Path vendoredMetrics = classesRoot.resolve("..").resolve("..")
         .resolve("src").resolve("main").resolve("java")
         .resolve("net").resolve("zaminmc").resolve("zaminshop")
         .resolve("libs").resolve("metrics").toAbsolutePath().normalize();

      assertFalse(Files.exists(vendoredMetrics),
         "a vendored bStats source at " + vendoredMetrics
            + " duplicates the shade-relocated org.bstats package (different constructor"
            + " signatures at the same class path = NoSuchMethodError at enable); delete it"
            + " and depend on org.bstats.* instead");
   }

   private static Path compiledClassesRoot() {
      java.net.URL self = ZaminShopPlugin.class.getResource("ZaminShopPlugin.class");
      if (self == null) {
         return null;
      }
      try {
         URI uri = self.toURI();
         if (!"file".equals(uri.getScheme())) {
            return null;
         }
         // ZaminShopPlugin.class lives at the root of the compiled output directory
         Path classFile = java.nio.file.Paths.get(uri).toAbsolutePath().normalize();
         return classFile.getParent();
      } catch (URISyntaxException | IllegalArgumentException error) {
         return null;
      }
   }
}
