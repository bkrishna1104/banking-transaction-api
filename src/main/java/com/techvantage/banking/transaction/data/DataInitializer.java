package com.techvantage.banking.transaction.data;

import com.techvantage.banking.transaction.config.BankingProperties;
import com.techvantage.banking.transaction.model.Transaction;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Seeds synthetic transactions into in-memory H2 before readiness is reported.
 * H2 data is NOT durable across Pod restarts - training compromise only.
 */
@Component
public class DataInitializer implements ApplicationRunner {

    private static final Logger LOG = LoggerFactory.getLogger(DataInitializer.class);
    private static final int BATCH_SIZE = 1000;

    private final JdbcTemplate jdbc;
    private final BankingProperties properties;

    public DataInitializer(JdbcTemplate jdbc, BankingProperties properties) {
        this.jdbc = jdbc;
        this.properties = properties;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        BankingProperties.Data data = properties.data();
        if (!data.enabled()) {
            LOG.info("Synthetic data initialisation disabled");
            return;
        }
        Integer existing = jdbc.queryForObject("select count(*) from transactions", Integer.class);
        if (existing != null && existing > 0) {
            return;
        }
        long start = System.currentTimeMillis();
        List<Transaction> batch = new ArrayList<>(BATCH_SIZE);
        for (int i = 1; i <= data.transactions(); i++) {
            batch.add(SyntheticTransactionGenerator.transaction(data.seed(), i, data.accounts()));
            if (batch.size() == BATCH_SIZE || i == data.transactions()) {
                insert(batch);
                batch.clear();
            }
        }
        LOG.info("Seeded {} synthetic transactions across {} accounts in {} ms",
                data.transactions(), data.accounts(), System.currentTimeMillis() - start);
    }

    private void insert(List<Transaction> batch) {
        jdbc.batchUpdate("""
                insert into transactions (transaction_id, account_id, counterparty_account_id, direction, txn_type,
                                          amount, currency, status, failure_reason, reference, description,
                                          channel, created_at)
                values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """, batch, batch.size(), (ps, t) -> {
                    ps.setString(1, t.getTransactionId());
                    ps.setString(2, t.getAccountId());
                    ps.setString(3, t.getCounterpartyAccountId());
                    ps.setString(4, t.getDirection().name());
                    ps.setString(5, t.getType().name());
                    ps.setBigDecimal(6, t.getAmount());
                    ps.setString(7, t.getCurrency());
                    ps.setString(8, t.getStatus().name());
                    ps.setString(9, t.getFailureReason());
                    ps.setString(10, t.getReference());
                    ps.setString(11, t.getDescription());
                    ps.setString(12, t.getChannel());
                    ps.setTimestamp(13, Timestamp.from(t.getCreatedAt()));
                });
    }
}
