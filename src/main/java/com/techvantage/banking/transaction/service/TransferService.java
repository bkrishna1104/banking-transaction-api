package com.techvantage.banking.transaction.service;

import com.techvantage.banking.transaction.client.AccountClient;
import com.techvantage.banking.transaction.config.BankingProperties;
import com.techvantage.banking.transaction.data.SyntheticTransactionGenerator;
import com.techvantage.banking.transaction.dto.TransactionDtos.AccountSnapshot;
import com.techvantage.banking.transaction.dto.TransactionDtos.TransferRequest;
import com.techvantage.banking.transaction.dto.TransactionDtos.TransferResponse;
import com.techvantage.banking.transaction.model.Transaction;
import com.techvantage.banking.transaction.model.TransactionStatus;
import com.techvantage.banking.transaction.model.TransactionType;
import com.techvantage.banking.transaction.repository.TransactionRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * SIMULATED fund transfers.
 *
 * <p>Both accounts are validated through the Account API, a decision is made (SUCCESS / PENDING / FAILED) and
 * the outcome is recorded in transaction history. Account balances are NEVER changed - this service only
 * demonstrates the request flow and the three outcome states for the training portal.</p>
 */
@Service
public class TransferService {

    static final String NOTICE = "SIMULATED transfer for training. No funds were moved and balances are unchanged.";

    private final AccountClient accountClient;
    private final TransactionRepository transactions;
    private final BankingProperties properties;
    private final Clock clock;

    public TransferService(AccountClient accountClient, TransactionRepository transactions,
                           BankingProperties properties, Clock clock) {
        this.accountClient = accountClient;
        this.transactions = transactions;
        this.properties = properties;
        this.clock = clock;
    }

    /** Result of applying the simulation rules. */
    public record Decision(TransactionStatus status, String reason) {
    }

    /**
     * Pure decision rules (unit-tested in isolation).
     * Order matters: existence, account states, funds, then high-value review.
     */
    public static Decision decide(Optional<AccountSnapshot> from, Optional<AccountSnapshot> to, BigDecimal amount,
                                  BigDecimal reviewThreshold) {
        if (from.isEmpty()) {
            return new Decision(TransactionStatus.FAILED, "Source account not found");
        }
        if (to.isEmpty()) {
            return new Decision(TransactionStatus.FAILED, "Destination account not found");
        }
        if (!"ACTIVE".equals(from.get().status())) {
            return new Decision(TransactionStatus.FAILED, "Source account is " + from.get().status());
        }
        if ("CLOSED".equals(to.get().status()) || "FROZEN".equals(to.get().status())) {
            return new Decision(TransactionStatus.FAILED, "Destination account is " + to.get().status());
        }
        if (!from.get().currency().equals(to.get().currency())) {
            return new Decision(TransactionStatus.FAILED, "Cross-currency transfers are not supported");
        }
        if (amount.compareTo(from.get().availableBalance()) > 0) {
            return new Decision(TransactionStatus.FAILED, "Insufficient available balance");
        }
        if (amount.compareTo(reviewThreshold) > 0) {
            return new Decision(TransactionStatus.PENDING, "High-value transfer held for manual review");
        }
        return new Decision(TransactionStatus.SUCCESS, "Transfer completed (simulated)");
    }

    /** synchronized: ID allocation uses max(id)+1, which is safe only within one Pod (training compromise). */
    @Transactional
    public synchronized TransferResponse transfer(TransferRequest request) {
        if (request.fromAccountId().equalsIgnoreCase(request.toAccountId())) {
            throw new IllegalArgumentException("fromAccountId and toAccountId must differ");
        }
        // AccountServiceUnavailableException propagates -> HTTP 503 (we cannot decide without account data)
        Optional<AccountSnapshot> from = accountClient.findAccount(request.fromAccountId());
        Optional<AccountSnapshot> to = accountClient.findAccount(request.toAccountId());
        Decision decision = decide(from, to, request.amount(), properties.transfer().reviewThreshold());

        Instant now = Instant.now(clock);
        int next = nextSequence();
        String transferId = SyntheticTransactionGenerator.transactionId(next);
        String currency = from.map(AccountSnapshot::currency).orElse("INR");
        String description = request.description() == null || request.description().isBlank()
                ? "Simulated transfer" : request.description().trim();
        String failure = decision.status() == TransactionStatus.FAILED ? decision.reason() : null;

        // Debit leg on the source account (recorded even when FAILED so the attempt is auditable).
        if (from.isPresent()) {
            transactions.save(leg(transferId, request.fromAccountId(), request.toAccountId(),
                    TransactionType.TRANSFER, request.amount(), currency, decision.status(), failure,
                    transferId, description, now));
        }
        // Credit leg on the destination account only when the transfer did not fail.
        if (decision.status() != TransactionStatus.FAILED) {
            transactions.save(leg(SyntheticTransactionGenerator.transactionId(next + 1), request.toAccountId(),
                    request.fromAccountId(), TransactionType.INCOMING_TRANSFER, request.amount(), currency,
                    decision.status(), null, transferId, description, now));
        }

        return new TransferResponse(transferId, decision.status().name(), decision.reason(),
                request.fromAccountId(), request.toAccountId(), request.amount(), currency, now, true, NOTICE);
    }

    private static Transaction leg(String id, String accountId, String counterparty, TransactionType type,
                                   BigDecimal amount, String currency, TransactionStatus status, String failure,
                                   String reference, String description, Instant at) {
        Transaction t = new Transaction();
        t.setTransactionId(id);
        t.setAccountId(accountId);
        t.setCounterpartyAccountId(counterparty);
        t.setType(type);
        t.setDirection(type.direction());
        t.setAmount(amount);
        t.setCurrency(currency);
        t.setStatus(status);
        t.setFailureReason(failure);
        t.setReference(reference);
        t.setDescription(description);
        t.setChannel("PORTAL");
        t.setCreatedAt(at);
        return t;
    }

    private int nextSequence() {
        String max = transactions.findMaxTransactionId();
        return max == null ? 1 : Integer.parseInt(max.substring(3)) + 1;
    }
}
