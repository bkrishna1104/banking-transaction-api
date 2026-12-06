package com.techvantage.banking.transaction.data;

import com.techvantage.banking.transaction.model.Transaction;
import com.techvantage.banking.transaction.model.TransactionStatus;
import com.techvantage.banking.transaction.model.TransactionType;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.Random;

/**
 * Deterministic generator of FICTIONAL transactions.
 *
 * <p>Shared rule: transaction N is posted to account ((N - 1) % accounts) + 1, so every account in the
 * Account API has history here (10,000 / 2,500 = 4 transactions per account by default).
 * Status mix: ~88% SUCCESS, ~7% PENDING, ~5% FAILED.</p>
 */
public final class SyntheticTransactionGenerator {

    private static final Instant END = Instant.parse("2025-01-01T00:00:00Z");
    private static final String[] CHANNELS = {"BRANCH", "ONLINE", "MOBILE", "ATM"};
    private static final String[] FAILURE_REASONS = {
        "Insufficient available balance", "Beneficiary account frozen", "Daily limit exceeded",
        "Suspected fraud - blocked by rules engine"
    };
    private static final TransactionType[] TYPES = TransactionType.values();

    private SyntheticTransactionGenerator() {
    }

    /** TXN0000000001 style identifier. */
    public static String transactionId(int sequence) {
        return "TXN%010d".formatted(sequence);
    }

    public static String accountId(int sequence) {
        return "ACC%09d".formatted(sequence);
    }

    public static int owningAccountSequence(int transactionSequence, int accounts) {
        return ((transactionSequence - 1) % accounts) + 1;
    }

    public static Transaction transaction(long seed, int sequence, int accounts) {
        Random r = new Random(seed * 31 + sequence * 1_000_003L + 21);
        int accountSeq = owningAccountSequence(sequence, accounts);
        TransactionType type = TYPES[r.nextInt(TYPES.length)];

        Transaction t = new Transaction();
        t.setTransactionId(transactionId(sequence));
        t.setAccountId(accountId(accountSeq));
        if (type == TransactionType.TRANSFER || type == TransactionType.INCOMING_TRANSFER) {
            int counterparty = ((accountSeq - 1 + 1 + r.nextInt(accounts - 1)) % accounts) + 1; // never itself
            t.setCounterpartyAccountId(accountId(counterparty));
        }
        t.setType(type);
        t.setDirection(type.direction());
        BigDecimal amount = switch (type) {
            case SALARY_CREDIT -> BigDecimal.valueOf(25_000 + r.nextInt(175_000));
            case INTEREST_CREDIT -> BigDecimal.valueOf(10 + r.nextInt(4_000));
            case ATM_WITHDRAWAL -> BigDecimal.valueOf(500L * (1 + r.nextInt(40)));
            default -> BigDecimal.valueOf(100 + r.nextInt(150_000));
        };
        t.setAmount(amount.add(BigDecimal.valueOf(r.nextInt(100), 2)).setScale(2, RoundingMode.HALF_UP));
        t.setCurrency("INR");

        int statusRoll = r.nextInt(100);
        TransactionStatus status = statusRoll < 88 ? TransactionStatus.SUCCESS
                : statusRoll < 95 ? TransactionStatus.PENDING : TransactionStatus.FAILED;
        t.setStatus(status);
        if (status == TransactionStatus.FAILED) {
            t.setFailureReason(FAILURE_REASONS[r.nextInt(FAILURE_REASONS.length)]);
        }
        t.setReference("REF%010d".formatted(sequence));
        t.setDescription(type.name().replace('_', ' ').toLowerCase() + " (synthetic)");
        t.setChannel(type == TransactionType.ATM_WITHDRAWAL ? "ATM" : CHANNELS[r.nextInt(3)]);
        t.setCreatedAt(END.minusSeconds(r.nextInt(180 * 24 * 3600)));
        return t;
    }
}
