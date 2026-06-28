package org.com.paycore.transaction;

public enum TransactionType {
        TOPUP,     // external money -> user wallet
        TRANSFER,  // user wallet -> user wallet
        PAYMENT,   // user wallet -> merchant wallet (+ platform commission)
        REVERSAL   // undo of a prior transaction (refund)

}
