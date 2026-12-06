package com.techvantage.banking.transaction.repository;

import com.techvantage.banking.transaction.model.Transaction;
import com.techvantage.banking.transaction.model.TransactionStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface TransactionRepository extends JpaRepository<Transaction, String> {

    Page<Transaction> findByAccountId(String accountId, Pageable pageable);

    Page<Transaction> findByAccountIdAndStatus(String accountId, TransactionStatus status, Pageable pageable);

    Page<Transaction> findByStatus(TransactionStatus status, Pageable pageable);

    long countByStatus(TransactionStatus status);

    @Query("select max(t.transactionId) from Transaction t")
    String findMaxTransactionId();
}
