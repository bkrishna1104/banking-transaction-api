package com.techvantage.banking.transaction.service;

import com.techvantage.banking.transaction.dto.TransactionDtos.PageResponse;
import com.techvantage.banking.transaction.dto.TransactionDtos.TransactionResponse;
import com.techvantage.banking.transaction.dto.TransactionDtos.TransactionStatusResponse;
import com.techvantage.banking.transaction.model.Transaction;
import com.techvantage.banking.transaction.model.TransactionStatus;
import com.techvantage.banking.transaction.repository.TransactionRepository;
import java.util.Locale;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Read-side queries over transaction history. */
@Service
@Transactional(readOnly = true)
public class TransactionService {

    static final int MAX_PAGE_SIZE = 100;

    private final TransactionRepository transactions;

    public TransactionService(TransactionRepository transactions) {
        this.transactions = transactions;
    }

    public PageResponse<TransactionResponse> search(String accountId, String status, int page, int size) {
        PageRequest request = PageRequest.of(Math.max(page, 0), clampSize(size),
                Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("transactionId")));
        TransactionStatus statusFilter = parseStatus(status);
        boolean hasAccount = accountId != null && !accountId.isBlank();

        Page<Transaction> result;
        if (hasAccount && statusFilter != null) {
            result = transactions.findByAccountIdAndStatus(accountId.trim(), statusFilter, request);
        } else if (hasAccount) {
            result = transactions.findByAccountId(accountId.trim(), request);
        } else if (statusFilter != null) {
            result = transactions.findByStatus(statusFilter, request);
        } else {
            result = transactions.findAll(request);
        }
        return PageResponse.from(result.map(TransactionResponse::from));
    }

    public TransactionResponse get(String transactionId) {
        return TransactionResponse.from(find(transactionId));
    }

    public TransactionStatusResponse status(String transactionId) {
        Transaction t = find(transactionId);
        return new TransactionStatusResponse(t.getTransactionId(), t.getStatus().name(), t.getFailureReason());
    }

    public long count() {
        return transactions.count();
    }

    public long countByStatus(TransactionStatus status) {
        return transactions.countByStatus(status);
    }

    private Transaction find(String id) {
        return transactions.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Transaction " + id + " not found"));
    }

    static TransactionStatus parseStatus(String status) {
        if (status == null || status.isBlank()) {
            return null;
        }
        try {
            return TransactionStatus.valueOf(status.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("status must be one of SUCCESS, PENDING, FAILED");
        }
    }

    static int clampSize(int size) {
        if (size <= 0) {
            return 20;
        }
        return Math.min(size, MAX_PAGE_SIZE);
    }
}
