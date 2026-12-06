package com.techvantage.banking.transaction.client;

import com.techvantage.banking.transaction.dto.TransactionDtos.AccountSnapshot;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Calls the Account API through Kubernetes service DNS (http://account-api:8082 inside namespace banking-dev).
 */
@Component
public class AccountClient {

    private static final Logger LOG = LoggerFactory.getLogger(AccountClient.class);

    private final RestClient restClient;

    public AccountClient(@Qualifier("accountApiRestClient") RestClient restClient) {
        this.restClient = restClient;
    }

    /**
     * @return the account, or empty on HTTP 404
     * @throws AccountServiceUnavailableException if the Account API cannot be reached
     */
    public Optional<AccountSnapshot> findAccount(String accountId) {
        try {
            return Optional.ofNullable(restClient.get()
                    .uri("/api/v1/accounts/{id}", accountId)
                    .retrieve()
                    .body(AccountSnapshot.class));
        } catch (HttpClientErrorException ex) {
            if (ex.getStatusCode().value() == 404) {
                return Optional.empty();
            }
            throw new AccountServiceUnavailableException("Account API rejected request: " + ex.getStatusCode(), ex);
        } catch (RestClientException ex) {
            LOG.warn("Account API call failed for {}: {}", accountId, ex.getMessage());
            throw new AccountServiceUnavailableException("Account API unavailable", ex);
        }
    }

    public String ping() {
        try {
            restClient.get().uri("/actuator/health/readiness").retrieve().toBodilessEntity();
            return "UP";
        } catch (RestClientException ex) {
            return "DOWN";
        }
    }
}
