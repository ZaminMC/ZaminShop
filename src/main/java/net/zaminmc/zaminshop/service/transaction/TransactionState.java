package net.zaminmc.zaminshop.service.transaction;

public enum TransactionState {
   CREATED,
   VALIDATING,
   LOCKED,
   SNAPSHOTTING,
   CALCULATING,
   READY_TO_COMMIT,
   COMMITTING,
   COMMITTED,
   ROLLING_BACK,
   ROLLED_BACK,
   FAILED,
   CANCELLED
}
