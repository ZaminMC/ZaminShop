package net.zaminmc.zaminshop.util;

import org.bukkit.entity.EntityType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class EntityTypeNameResolverTest {
   @Test
   void resolvesModernAndLegacyPigZombieNames() {
      EntityType modern = EntityTypeNameResolver.resolve("zombified_piglin");
      EntityType legacy = EntityTypeNameResolver.resolve("pig_zombie");

      assertNotNull(modern);
      assertNotNull(legacy);
      assertEquals(modern, legacy);
   }

   @Test
   void resolvesMooshroomAndSnowGolemAliasesWhenRuntimeUsesLegacyNames() {
      assertEquals("MUSHROOM_COW", EntityTypeNameResolver.resolve("mooshroom").name());
      assertEquals("SNOWMAN", EntityTypeNameResolver.resolve("snow_golem").name());
   }

   @Test
   void returnsNullForUnknownEntityType() {
      assertNull(EntityTypeNameResolver.resolve("not_a_real_mob"));
   }
}
