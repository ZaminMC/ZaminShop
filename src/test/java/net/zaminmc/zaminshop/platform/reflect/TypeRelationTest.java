package net.zaminmc.zaminshop.platform.reflect;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TypeRelationTest {
   @Test
   void exactMatchesIdenticalTypes() {
      assertTrue(TypeRelation.EXACT.satisfiedBy(String.class, String.class));
      assertFalse(TypeRelation.EXACT.satisfiedBy(String.class, Integer.class));
   }

   @Test
   void exactTreatsPrimitiveAndBoxedAsEqual() {
      assertTrue(TypeRelation.EXACT.satisfiedBy(int.class, Integer.class));
      assertTrue(TypeRelation.EXACT.satisfiedBy(Integer.class, int.class));
      assertTrue(TypeRelation.EXACT.satisfiedBy(long.class, long.class));
      assertFalse(TypeRelation.EXACT.satisfiedBy(int.class, long.class));
   }

   @Test
   void exactNormalizesVoid() {
      assertTrue(TypeRelation.EXACT.satisfiedBy(void.class, void.class));
      assertTrue(TypeRelation.EXACT.satisfiedBy(void.class, Void.class));
   }

   @Test
   void subtypeOfAcceptsSubtypesOnly() {
      assertTrue(TypeRelation.SUBTYPE_OF.satisfiedBy(Number.class, Integer.class));
      assertTrue(TypeRelation.SUBTYPE_OF.satisfiedBy(Number.class, Number.class));
      assertFalse(TypeRelation.SUBTYPE_OF.satisfiedBy(Integer.class, Number.class));
      assertFalse(TypeRelation.SUBTYPE_OF.satisfiedBy(CharSequence.class, int.class));
   }

   @Test
   void subtypeOfBoxesPrimitiveActuals() {
      assertTrue(TypeRelation.SUBTYPE_OF.satisfiedBy(Number.class, int.class));
      assertFalse(TypeRelation.SUBTYPE_OF.satisfiedBy(Long.class, int.class));
   }

   @Test
   void supertypeOfAcceptsSupertypesOnly() {
      assertTrue(TypeRelation.SUPERTYPE_OF.satisfiedBy(Integer.class, Number.class));
      assertTrue(TypeRelation.SUPERTYPE_OF.satisfiedBy(Number.class, Number.class));
      assertFalse(TypeRelation.SUPERTYPE_OF.satisfiedBy(Number.class, Integer.class));
   }

   @Test
   void anyAcceptsEverything() {
      assertTrue(TypeRelation.ANY.satisfiedBy(String.class, Integer.class));
      assertTrue(TypeRelation.ANY.satisfiedBy(int.class, String.class));
   }
}
