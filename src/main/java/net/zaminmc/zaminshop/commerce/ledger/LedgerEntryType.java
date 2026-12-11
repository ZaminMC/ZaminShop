package net.zaminmc.zaminshop.commerce.ledger;

/**
 * Describes why money entered or left an internal account.
 */
public enum LedgerEntryType {
   ADMIN_ADJUSTMENT,
   DEPOSIT,
   WITHDRAWAL,
   TRANSFER_IN,
   TRANSFER_OUT
}
