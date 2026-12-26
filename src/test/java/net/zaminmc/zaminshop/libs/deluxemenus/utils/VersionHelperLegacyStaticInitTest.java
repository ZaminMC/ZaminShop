package net.zaminmc.zaminshop.libs.deluxemenus.utils;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

import java.io.InputStream;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Regression for the Paper 1.8.8 boot failure: the DeluxeMenus engine's
 * {@code VersionHelper} static initializer used to build its chest-like
 * inventory type list by referencing the enum constants directly
 * ({@code InventoryType.BARREL}/{@code LECTERN}/{@code SHULKER_BOX}), so
 * class initialization threw {@code NoSuchFieldError: BARREL} on 1.8.8-era
 * servers and the whole engine failed to start.
 *
 * <p>The legacy-safety guarantee is pinned at the bytecode level so the test
 * never loads a Bukkit class (an API jar always contains every constant, so a
 * reflective test cannot see the legacy failure). Assertions:</p>
 * <ul>
 *   <li>{@code <clinit>} performs no field access on {@code InventoryType} —
 *       a missing constant cannot break class initialization again;</li>
 *   <li>the chest-type list is resolved at runtime through
 *       {@code InventoryType.valueOf(String)} (unknown names are skipped on
 *       legacy servers);</li>
 *   <li>the type names travel as strings, so 1.8.8 resolves the subset it knows.</li>
 * </ul>
 */
class VersionHelperLegacyStaticInitTest {
   private static final String INVENTORY_TYPE_INTERNAL_NAME = "org/bukkit/event/inventory/InventoryType";
   private static final String VERSION_HELPER_CLASS_RESOURCE =
      "/net/zaminmc/zaminshop/libs/deluxemenus/utils/VersionHelper.class";

   @Test
   void staticInitializerMustNotReferenceInventoryTypeEnumConstants() throws Exception {
      AtomicInteger inventoryTypeFieldAccesses = new AtomicInteger();

      acceptVersionHelperClass(new ClassVisitor(Opcodes.ASM9) {
         @Override
         public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
            if (!"<clinit>".equals(name)) {
               return null;
            }
            return new MethodVisitor(Opcodes.ASM9) {
               @Override
               public void visitFieldInsn(int opcode, String owner, String fieldName, String fieldDescriptor) {
                  if (INVENTORY_TYPE_INTERNAL_NAME.equals(owner)) {
                     inventoryTypeFieldAccesses.incrementAndGet();
                  }
               }
            };
         }
      });

      assertEquals(0, inventoryTypeFieldAccesses.get(),
         "VersionHelper.<clinit> must never touch InventoryType constants directly; "
            + "missing constants on legacy servers (1.8.8) would throw NoSuchFieldError "
            + "and disable the DeluxeMenus engine. Resolve chest-like types by name instead.");
   }

   @Test
   void chestInventoryTypesAreResolvedByNameAtRuntime() throws Exception {
      AtomicInteger valueOfCalls = new AtomicInteger();

      acceptVersionHelperClass(new ClassVisitor(Opcodes.ASM9) {
         @Override
         public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
            if (!"chestInventoryTypes".equals(name)) {
               return null;
            }
            return new MethodVisitor(Opcodes.ASM9) {
               @Override
               public void visitMethodInsn(int opcode, String owner, String methodName, String methodDescriptor, boolean isInterface) {
                  if (INVENTORY_TYPE_INTERNAL_NAME.equals(owner) && "valueOf".equals(methodName)) {
                     valueOfCalls.incrementAndGet();
                  }
               }
            };
         }
      });

      assertTrue(valueOfCalls.get() >= 1,
         "chest-like inventory types must be resolved through InventoryType.valueOf(String) "
            + "so unknown constants degrade gracefully on legacy servers instead of crashing");
   }

   @Test
   void chestTypeNamesShipAsStringConstants() throws Exception {
      AtomicInteger stringConstants = new AtomicInteger();
      String[] requiredNames = {"BARREL", "CHEST", "CRAFTING", "CREATIVE", "ENDER_CHEST", "LECTERN", "MERCHANT", "SHULKER_BOX"};

      acceptVersionHelperClass(new ClassVisitor(Opcodes.ASM9) {
         @Override
         public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
            return new MethodVisitor(Opcodes.ASM9) {
               @Override
               public void visitLdcInsn(Object value) {
                  if (value instanceof String && isChestTypeName((String) value, requiredNames)) {
                     stringConstants.incrementAndGet();
                  }
               }
            };
         }
      });

      assertEquals(requiredNames.length, stringConstants.get(),
         "every chest-like inventory type must be carried by name so legacy servers "
            + "resolve only the subset they know");
   }

   private static boolean isChestTypeName(String value, String[] requiredNames) {
      for (String requiredName : requiredNames) {
         if (requiredName.equals(value)) {
            return true;
         }
      }
      return false;
   }

   private static void acceptVersionHelperClass(ClassVisitor visitor) throws Exception {
      InputStream classFile = VersionHelperLegacyStaticInitTest.class.getResourceAsStream(VERSION_HELPER_CLASS_RESOURCE);
      assertTrue(classFile != null, "compiled VersionHelper.class must be on the test classpath");
      try {
         new ClassReader(classFile).accept(visitor, 0);
      } finally {
         classFile.close();
      }
   }
}
