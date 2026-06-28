package org.com.paycore.account;

public enum AccountType {
    USER_WALLET(false),
    EXTERNAL_CLEARING(true),
    PLATFORM_REVENUE(false);

    private final boolean allowsNegativeBalance;

    AccountType(boolean allowsNegativeBalance) {
        this.allowsNegativeBalance = allowsNegativeBalance;
    }

    public boolean allowsNegativeBalance() {
        return allowsNegativeBalance;
    }
}
