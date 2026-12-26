package net.zaminmc.zaminshop.platform.reflect;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ResolutionResultTest {
   @Test
   void resolvedCarriesValueAndStatus() {
      ResolutionResult<String> result = ResolutionResult.resolved("player");

      assertTrue(result.isResolved());
      assertEquals(ResolutionStatus.RESOLVED, result.getStatus());
      assertEquals("player", result.getValue());
   }

   @Test
   void nonResolvedResultsCarryDiagnosticAndNullValue() {
      ResolutionResult<String> result = ResolutionResult.notFound("no such class");

      assertFalse(result.isResolved());
      assertNull(result.getValue());
      assertEquals(ResolutionStatus.NOT_FOUND, result.getStatus());
      assertEquals("no such class", result.getDiagnostic());
      assertTrue(result.getCandidates().isEmpty());
   }

   @Test
   void ambiguousCarriesCandidateNames() {
      List<String> candidates = Arrays.asList("net.minecraft.A", "net.minecraft.B");
      ResolutionResult<Class<?>> result = ResolutionResult.ambiguous("two candidates", candidates);

      assertEquals(ResolutionStatus.AMBIGUOUS, result.getStatus());
      assertEquals(candidates, result.getCandidates());
   }

   @Test
   void candidatesListIsImmutable() {
      ResolutionResult<Class<?>> result = ResolutionResult.ambiguous("two candidates", Arrays.asList("A", "B"));

      assertThrows(UnsupportedOperationException.class, () -> result.getCandidates().add("C"));
   }

   @Test
   void orElseReturnsValueOnlyWhenResolved() {
      assertEquals("value", ResolutionResult.resolved("value").orElse("fallback"));
      assertEquals("fallback", ResolutionResult.<String>notFound("absent").orElse("fallback"));
   }

   @Test
   void orKeepsResolvedResultAndFallsBackOnFailure() {
      ResolutionResult<String> resolved = ResolutionResult.resolved("first");
      ResolutionResult<String> failed = ResolutionResult.notFound("absent");

      assertSame(resolved, resolved.or(ResolutionResult.resolved("second")));
      assertEquals("second", failed.or(ResolutionResult.resolved("second")).getValue());
   }

   @Test
   void mapTransformsResolvedValueOnly() {
      assertEquals(Integer.valueOf(3), ResolutionResult.resolved("abc").map(String::length).getValue());

      ResolutionResult<Integer> mapped = ResolutionResult.<String>notFound("absent").map(String::length);
      assertEquals(ResolutionStatus.NOT_FOUND, mapped.getStatus());
      assertNull(mapped.getValue());
      assertEquals("absent", mapped.getDiagnostic());
   }

   @Test
   void linkageFailureKeepsCauseInformation() {
      LinkageError failure = new NoClassDefFoundError("com/example/Missing");
      ResolutionResult<Class<?>> result = ResolutionResult.linkageFailure("class failed to load", failure);

      assertEquals(ResolutionStatus.LINKAGE_FAILURE, result.getStatus());
      assertFalse(result.getCandidates().isEmpty());
      assertTrue(result.getCandidates().get(0).contains("NoClassDefFoundError"));
   }

   @Test
   void resolvedRejectsNullValue() {
      assertThrows(NullPointerException.class, () -> ResolutionResult.resolved(null));
   }

   @Test
   void equalityIsValueBased() {
      assertEquals(ResolutionResult.resolved("x"), ResolutionResult.resolved("x"));
      assertEquals(ResolutionResult.notFound("same"), ResolutionResult.notFound("same"));
      assertTrue(ResolutionResult.resolved("x").equals(ResolutionResult.resolved("x")));
   }
}
