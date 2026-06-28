package org.com.paycore.transaction;

    public enum TransactionStatus {
        PENDING,
        COMPLETED,
        FAILED,
        REVERSED   // a COMPLETED transaction that has since been refunded}
        // }
    }


