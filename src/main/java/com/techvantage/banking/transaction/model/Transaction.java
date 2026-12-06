package com.techvantage.banking.transaction.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

/** A synthetic or simulated transaction posting against one account. */
@Entity
@Table(name = "transactions", indexes = {
    @Index(name = "idx_txn_account", columnList = "account_id"),
    @Index(name = "idx_txn_status", columnList = "status")
})
public class Transaction {

    @Id
    @Column(name = "transaction_id", length = 16)
    private String transactionId;

    @Column(name = "account_id", nullable = false, length = 14)
    private String accountId;

    @Column(name = "counterparty_account_id", length = 14)
    private String counterpartyAccountId;

    @Enumerated(EnumType.STRING)
    @Column(name = "direction", length = 6)
    private TransactionDirection direction;

    @Enumerated(EnumType.STRING)
    @Column(name = "txn_type", length = 20)
    private TransactionType type;

    @Column(name = "amount", precision = 15, scale = 2)
    private BigDecimal amount;

    @Column(name = "currency", length = 3)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 10)
    private TransactionStatus status;

    @Column(name = "failure_reason", length = 120)
    private String failureReason;

    @Column(name = "reference", length = 24)
    private String reference;

    @Column(name = "description", length = 140)
    private String description;

    @Column(name = "channel", length = 10)
    private String channel;

    @Column(name = "created_at")
    private Instant createdAt;

    public Transaction() {
        // JPA
    }

    public String getTransactionId() { return transactionId; }
    public void setTransactionId(String transactionId) { this.transactionId = transactionId; }
    public String getAccountId() { return accountId; }
    public void setAccountId(String accountId) { this.accountId = accountId; }
    public String getCounterpartyAccountId() { return counterpartyAccountId; }
    public void setCounterpartyAccountId(String counterpartyAccountId) { this.counterpartyAccountId = counterpartyAccountId; }
    public TransactionDirection getDirection() { return direction; }
    public void setDirection(TransactionDirection direction) { this.direction = direction; }
    public TransactionType getType() { return type; }
    public void setType(TransactionType type) { this.type = type; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }
    public TransactionStatus getStatus() { return status; }
    public void setStatus(TransactionStatus status) { this.status = status; }
    public String getFailureReason() { return failureReason; }
    public void setFailureReason(String failureReason) { this.failureReason = failureReason; }
    public String getReference() { return reference; }
    public void setReference(String reference) { this.reference = reference; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getChannel() { return channel; }
    public void setChannel(String channel) { this.channel = channel; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
