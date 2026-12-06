package com.techvantage.banking.transaction.data;

import static org.assertj.core.api.Assertions.assertThat;

import com.techvantage.banking.transaction.model.Transaction;
import com.techvantage.banking.transaction.model.TransactionStatus;
import java.math.BigDecimal;
import java.util.EnumMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class SyntheticTransactionGeneratorTest {

    private static final long SEED = 20240601L;
    private static final int ACCOUNTS = 2500;

    @Test
    void transactionsMapToAccountsWithSharedFormula() {
        assertThat(SyntheticTransactionGenerator.owningAccountSequence(1, ACCOUNTS)).isEqualTo(1);
        assertThat(SyntheticTransactionGenerator.owningAccountSequence(2501, ACCOUNTS)).isEqualTo(1);
        assertThat(SyntheticTransactionGenerator.transaction(SEED, 2501, ACCOUNTS).getAccountId())
                .isEqualTo("ACC000000001");
    }

    @Test
    void allThreeStatusesArePresentAndFailedHasReason() {
        Map<TransactionStatus, Integer> counts = new EnumMap<>(TransactionStatus.class);
        for (int i = 1; i <= 10_000; i++) {
            Transaction t = SyntheticTransactionGenerator.transaction(SEED, i, ACCOUNTS);
            counts.merge(t.getStatus(), 1, Integer::sum);
            assertThat(t.getAmount()).isGreaterThan(BigDecimal.ZERO);
            assertThat(t.getCounterpartyAccountId()).isNotEqualTo(t.getAccountId());
            if (t.getStatus() == TransactionStatus.FAILED) {
                assertThat(t.getFailureReason()).isNotBlank();
            }
        }
        assertThat(counts).containsKeys(TransactionStatus.SUCCESS, TransactionStatus.PENDING, TransactionStatus.FAILED);
        assertThat(counts.get(TransactionStatus.SUCCESS)).isGreaterThan(counts.get(TransactionStatus.PENDING));
    }

    @Test
    void idsAreFormatted() {
        assertThat(SyntheticTransactionGenerator.transactionId(42)).isEqualTo("TXN0000000042");
    }
}
