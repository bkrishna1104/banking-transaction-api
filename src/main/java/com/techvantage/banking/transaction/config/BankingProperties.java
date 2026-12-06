package com.techvantage.banking.transaction.config;

import java.math.BigDecimal;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Externalised configuration.
 *
 * @param accountApi downstream Account API settings (Kubernetes service DNS)
 * @param transfer   simulated transfer rules
 */
@ConfigurationProperties(prefix = "banking")
public record BankingProperties(String environment, String buildNumber, String gitCommit, Data data,
                                Downstream accountApi, Transfer transfer) {

    public record Data(boolean enabled, int customers, int accounts, int transactions, long seed) {
    }

    public record Downstream(String baseUrl, Duration connectTimeout, Duration readTimeout) {
        public Downstream {
            if (baseUrl == null || baseUrl.isBlank()) {
                baseUrl = "http://account-api:8082";
            }
            if (connectTimeout == null) {
                connectTimeout = Duration.ofSeconds(2);
            }
            if (readTimeout == null) {
                readTimeout = Duration.ofSeconds(3);
            }
        }
    }

    /** @param reviewThreshold simulated transfers above this amount become PENDING */
    public record Transfer(BigDecimal reviewThreshold) {
        public Transfer {
            if (reviewThreshold == null) {
                reviewThreshold = new BigDecimal("200000");
            }
        }
    }

    public BankingProperties {
        if (environment == null || environment.isBlank()) {
            environment = "DEV";
        }
        if (buildNumber == null || buildNumber.isBlank()) {
            buildNumber = "local";
        }
        if (gitCommit == null || gitCommit.isBlank()) {
            gitCommit = "unknown";
        }
        if (data == null) {
            data = new Data(true, 1000, 2500, 10000, 20240601L);
        }
        if (accountApi == null) {
            accountApi = new Downstream(null, null, null);
        }
        if (transfer == null) {
            transfer = new Transfer(null);
        }
    }
}
