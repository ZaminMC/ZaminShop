package net.zaminmc.zaminshop.platform.reflect;

/**
 * Explicit outcome of a structural reflection lookup. Every lookup in this subsystem returns a
 * {@link ResolutionResult} carrying one of these statuses instead of throwing for expected
 * failure modes, so callers can branch deliberately and diagnostics are always available.
 */
public enum ResolutionStatus {
   /** The member or class was found and is usable. */
   RESOLVED,
   /** Nothing matched the request. The diagnostic lists what was scanned or probed. */
   NOT_FOUND,
   /** More than one candidate satisfied the request and no tie-breaking rule could separate them. */
   AMBIGUOUS,
   /** The request cannot be served on this runtime (for example no server implementation anchor, or a non-enum type). */
   UNSUPPORTED,
   /** The member exists but the JVM refuses access to it (setAccessible rejected, module denial, final static write). */
   ACCESS_DENIED,
   /** Loading the class failed with a {@link LinkageError} (missing dependency, bad bytecode, circularity). */
   LINKAGE_FAILURE
}
