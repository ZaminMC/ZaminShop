package net.zaminmc.zaminshop.platform.reflect;

/**
 * Unchecked exception for runtime access problems that cannot be reported as a
 * {@link ResolutionResult} because they happen after a successful resolution: a field read
 * blocked by the JVM, an invocation whose target rejected the arguments, or a constructor that
 * threw. When the problem is a deliberate access denial the {@link #getStatus()} carries
 * {@link ResolutionStatus#ACCESS_DENIED}; plain invocation failures carry a {@code null} status
 * and keep the original cause (unwrapped from {@link java.lang.reflect.InvocationTargetException}).
 */
public class ReflectionAccessException extends RuntimeException {
   private static final long serialVersionUID = 1L;

   private final ResolutionStatus status;

   public ReflectionAccessException(String message, Throwable cause) {
      super(message, cause);
      this.status = null;
   }

   private ReflectionAccessException(String message, Throwable cause, ResolutionStatus status) {
      super(message, cause);
      this.status = status;
   }

   /** Access was refused by the JVM for a member that exists. */
   public static ReflectionAccessException accessDenied(String message, Throwable cause) {
      return new ReflectionAccessException(message, cause, ResolutionStatus.ACCESS_DENIED);
   }

   /** {@link ResolutionStatus#ACCESS_DENIED} when access was refused, {@code null} for plain invocation failures. */
   public ResolutionStatus getStatus() {
      return this.status;
   }
}
