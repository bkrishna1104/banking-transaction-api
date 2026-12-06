package com.techvantage.banking.transaction.model;

/** Synthetic transaction categories. */
public enum TransactionType {
    TRANSFER(TransactionDirection.DEBIT),
    CARD_PAYMENT(TransactionDirection.DEBIT),
    ATM_WITHDRAWAL(TransactionDirection.DEBIT),
    BILL_PAYMENT(TransactionDirection.DEBIT),
    SALARY_CREDIT(TransactionDirection.CREDIT),
    INTEREST_CREDIT(TransactionDirection.CREDIT),
    INCOMING_TRANSFER(TransactionDirection.CREDIT);

    private final TransactionDirection direction;

    TransactionType(TransactionDirection direction) {
        this.direction = direction;
    }

    public TransactionDirection direction() {
        return direction;
    }
}
