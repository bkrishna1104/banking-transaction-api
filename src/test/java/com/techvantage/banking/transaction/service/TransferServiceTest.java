package com.techvantage.banking.transaction.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.techvantage.banking.transaction.dto.TransactionDtos.AccountSnapshot;
import com.techvantage.banking.transaction.model.TransactionStatus;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** Unit tests for the pure transfer decision rules. */
class TransferServiceTest {

    private static final BigDecimal THRESHOLD = new BigDecimal("200000");

    private static Optional<AccountSnapshot> account(String id, String status, String available) {
        return Optional.of(new AccountSnapshot(id, "CUST000001", "INR", new BigDecimal(available), status));
    }

    @Test
    void successWhenAccountsActiveAndFundsAvailable() {
        var d = TransferService.decide(account("A", "ACTIVE", "5000"), account("B", "ACTIVE", "0"),
                new BigDecimal("1000"), THRESHOLD);
        assertThat(d.status()).isEqualTo(TransactionStatus.SUCCESS);
    }

    @Test
    void failedWhenInsufficientFunds() {
        var d = TransferService.decide(account("A", "ACTIVE", "500"), account("B", "ACTIVE", "0"),
                new BigDecimal("1000"), THRESHOLD);
        assertThat(d.status()).isEqualTo(TransactionStatus.FAILED);
        assertThat(d.reason()).contains("Insufficient");
    }

    @Test
    void pendingWhenAboveReviewThreshold() {
        var d = TransferService.decide(account("A", "ACTIVE", "900000"), account("B", "ACTIVE", "0"),
                new BigDecimal("250000"), THRESHOLD);
        assertThat(d.status()).isEqualTo(TransactionStatus.PENDING);
    }

    @Test
    void failedWhenSourceNotActiveOrDestinationFrozen() {
        assertThat(TransferService.decide(account("A", "DORMANT", "9000"), account("B", "ACTIVE", "0"),
                BigDecimal.TEN, THRESHOLD).status()).isEqualTo(TransactionStatus.FAILED);
        assertThat(TransferService.decide(account("A", "ACTIVE", "9000"), account("B", "FROZEN", "0"),
                BigDecimal.TEN, THRESHOLD).status()).isEqualTo(TransactionStatus.FAILED);
    }

    @Test
    void failedWhenAccountMissing() {
        assertThat(TransferService.decide(Optional.empty(), account("B", "ACTIVE", "0"), BigDecimal.TEN, THRESHOLD)
                .reason()).isEqualTo("Source account not found");
        assertThat(TransferService.decide(account("A", "ACTIVE", "10"), Optional.empty(), BigDecimal.TEN, THRESHOLD)
                .reason()).isEqualTo("Destination account not found");
    }
}
