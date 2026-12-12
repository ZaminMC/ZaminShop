package net.zaminmc.zaminshop.platform.reflect;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Immutable, explicit outcome of a structural reflection lookup.
 * <p>
 * Expected failure modes never surface as exceptions; they surface as a result with a
 * {@link ResolutionStatus} other than {@link ResolutionStatus#RESOLVED}, a diagnostic message
 * explaining why the lookup failed and, for {@link ResolutionStatus#AMBIGUOUS}, the list of
 * candidates that were considered. Ambiguous lookups never fall back to a first-match winner.
 * <p>
 * Results are immutable and thread-safe, which makes them safe to cache (including negative
 * outcomes) in {@link ReflectionCache}. Diagnostics intentionally store only member and class
 * <em>names</em>, never {@link Class} objects, so a cached failed result cannot pin the class
 * loader of an unloaded provider plugin.
 *
 * @param <T> the type of the resolved value
 */
public final class ResolutionResult<T> {
   private final ResolutionStatus status;
   private final T value;
   private final String diagnostic;
   private final List<String> candidates;

   ResolutionResult(ResolutionStatus status, T value, String diagnostic, List<String> candidates) {
      this.status = Objects.requireNonNull(status, "status");
      this.value = value;
      this.diagnostic = Objects.requireNonNull(diagnostic, "diagnostic");
      this.candidates = Collections.unmodifiableList(new ArrayList<String>(candidates));
   }

   public static <T> ResolutionResult<T> resolved(T value) {
      return new ResolutionResult<T>(ResolutionStatus.RESOLVED, Objects.requireNonNull(value, "value"), "resolved", Collections.<String>emptyList());
   }

   public static <T> ResolutionResult<T> notFound(String diagnostic) {
      return new ResolutionResult<T>(ResolutionStatus.NOT_FOUND, null, diagnostic, Collections.<String>emptyList());
   }

   public static <T> ResolutionResult<T> notFound(String diagnostic, List<String> candidates) {
      return new ResolutionResult<T>(ResolutionStatus.NOT_FOUND, null, diagnostic, candidates);
   }

   public static <T> ResolutionResult<T> ambiguous(String diagnostic, List<String> candidates) {
      return new ResolutionResult<T>(ResolutionStatus.AMBIGUOUS, null, diagnostic, candidates);
   }

   public static <T> ResolutionResult<T> unsupported(String diagnostic) {
      return new ResolutionResult<T>(ResolutionStatus.UNSUPPORTED, null, diagnostic, Collections.<String>emptyList());
   }

   public static <T> ResolutionResult<T> accessDenied(String diagnostic) {
      return new ResolutionResult<T>(ResolutionStatus.ACCESS_DENIED, null, diagnostic, Collections.<String>emptyList());
   }

   public static <T> ResolutionResult<T> linkageFailure(String diagnostic, Throwable cause) {
      List<String> candidates = new ArrayList<String>();
      if (cause != null) {
         candidates.add(cause.getClass().getName() + ": " + String.valueOf(cause.getMessage()));
      }
      return new ResolutionResult<T>(ResolutionStatus.LINKAGE_FAILURE, null, diagnostic, candidates);
   }

   /** Returns {@code true} only for {@link ResolutionStatus#RESOLVED}; the value is then non-null. */
   public boolean isResolved() {
      return this.status == ResolutionStatus.RESOLVED;
   }

   public ResolutionStatus getStatus() {
      return this.status;
   }

   /** The resolved value, or {@code null} for any non-resolved status. */
   public T getValue() {
      return this.value;
   }

   /** Human-readable explanation of the outcome: what was requested, what failed, why. */
   public String getDiagnostic() {
      return this.diagnostic;
   }

   /**
    * Names of the candidates that were considered (for {@code AMBIGUOUS}) or of the failure cause
    * (for {@code LINKAGE_FAILURE}). Empty for other statuses. Names only, never {@link Class}
    * objects, so diagnostics stay class-loader friendly.
    */
   public List<String> getCandidates() {
      return this.candidates;
   }

   /** Returns the resolved value, or {@code fallback} when this result is not resolved. */
   public T orElse(T fallback) {
      return this.isResolved() ? this.value : fallback;
   }

   /** Returns this result if it is resolved, otherwise {@code other}. Useful to chain probes. */
   public ResolutionResult<T> or(ResolutionResult<T> other) {
      return this.isResolved() ? this : Objects.requireNonNull(other, "other");
   }

   public <R> ResolutionResult<R> map(java.util.function.Function<T, R> mapper) {
      if (!this.isResolved()) {
         return new ResolutionResult<R>(this.status, null, this.diagnostic, this.candidates);
      }
      return ResolutionResult.resolved(mapper.apply(this.value));
   }

   @Override
   public boolean equals(Object other) {
      if (this == other) {
         return true;
      }
      if (!(other instanceof ResolutionResult)) {
         return false;
      }
      ResolutionResult<?> result = (ResolutionResult<?>)other;
      return this.status == result.status
            && Objects.equals(this.value, result.value)
            && this.diagnostic.equals(result.diagnostic);
   }

   @Override
   public int hashCode() {
      return Objects.hash(this.status, this.value, this.diagnostic);
   }

   @Override
   public String toString() {
      StringBuilder builder = new StringBuilder("ResolutionResult[").append(this.status);
      if (this.value != null) {
         builder.append(" value=").append(this.value);
      }
      builder.append(" diagnostic=").append(this.diagnostic);
      if (!this.candidates.isEmpty()) {
         builder.append(" candidates=").append(this.candidates);
      }
      return builder.append(']').toString();
   }
}
