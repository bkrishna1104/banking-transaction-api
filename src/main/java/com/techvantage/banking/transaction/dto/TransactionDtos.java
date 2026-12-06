package com.techvantage.banking.transaction.dto;

import com.techvantage.banking.transaction.model.Transaction;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.Page;

/** HTTP contracts of the Transaction API. */
public final class TransactionDtos {

    private TransactionDtos() {
    }

    public record TransactionResponse(String transactionId, String accountId, String counterpartyAccountId,
                                      String direction, String type, BigDecimal amount, String currency,
                                      String status, String failureReason, String reference, String description,
                                      String channel, Instant createdAt) {

        public static TransactionResponse from(Transaction t) {
            return new TransactionResponse(t.getTransactionId(), t.getAccountId(), t.getCounterpartyAccountId(),
                    t.getDirection().name(), t.getType().name(), t.getAmount(), t.getCurrency(),
                    t.getStatus().name(), t.getFailureReason(), t.getReference(), t.getDescription(),
                    t.getChannel(), t.getCreatedAt());
        }
    }

    public record TransactionStatusResponse(String transactionId, String status, String failureReason) {
    }

    /** Simulated transfer request. Amount limits keep the simulation within sensible bounds. */
    public record TransferRequest(
            @NotBlank @Size(max = 14) String fromAccountId,
            @NotBlank @Size(max = 14) String toAccountId,
            @NotNull @DecimalMin(value = "0.01") @DecimalMax(value = "10000000.00") @Digits(integer = 13, fraction = 2)
            BigDecimal amount,
            @Size(max = 140) String description) {
    }

    public record TransferResponse(String transferId, String status, String reason, String fromAccountId,
                                   String toAccountId, BigDecimal amount, String currency, Instant processedAt,
                                   boolean simulated, String notice) {
    }

    /** Subset of the Account API's account representation. */
    public record AccountSnapshot(String accountId, String customerId, String currency, BigDecimal availableBalance,
                                  String status) {
    }

    public record PageResponse<T>(List<T> content, int page, int size, long totalElements, int totalPages) {

        public static <T> PageResponse<T> from(Page<T> page) {
            return new PageResponse<>(page.getContent(), page.getNumber(), page.getSize(),
                    page.getTotalElements(), page.getTotalPages());
        }
    }

    public record ServiceInfo(String service, String version, String environment, String buildNumber,
                              String gitCommit, Map<String, Long> dataset, Map<String, String> dependencies,
                              String notice) {
    }
}
