package com.techvantage.banking.transaction.web;

import com.techvantage.banking.transaction.dto.TransactionDtos.PageResponse;
import com.techvantage.banking.transaction.dto.TransactionDtos.TransactionResponse;
import com.techvantage.banking.transaction.dto.TransactionDtos.TransactionStatusResponse;
import com.techvantage.banking.transaction.dto.TransactionDtos.TransferRequest;
import com.techvantage.banking.transaction.dto.TransactionDtos.TransferResponse;
import com.techvantage.banking.transaction.service.TransactionService;
import com.techvantage.banking.transaction.service.TransferService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "Transactions", description = "Synthetic history and SIMULATED transfers")
public class TransactionController {

    private final TransactionService transactions;
    private final TransferService transfers;

    public TransactionController(TransactionService transactions, TransferService transfers) {
        this.transactions = transactions;
        this.transfers = transfers;
    }

    @GetMapping("/api/v1/transactions")
    @Operation(summary = "Transaction history, filterable by accountId and status (SUCCESS, PENDING, FAILED)")
    public PageResponse<TransactionResponse> search(
            @RequestParam(name = "accountId", required = false) String accountId,
            @RequestParam(name = "status", required = false) String status,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size) {
        return transactions.search(accountId, status, page, size);
    }

    @GetMapping("/api/v1/transactions/{transactionId}")
    @Operation(summary = "Retrieve one transaction")
    public TransactionResponse get(@PathVariable("transactionId") String transactionId) {
        return transactions.get(transactionId);
    }

    @GetMapping("/api/v1/transactions/{transactionId}/status")
    @Operation(summary = "Retrieve transaction status")
    public TransactionStatusResponse status(@PathVariable("transactionId") String transactionId) {
        return transactions.status(transactionId);
    }

    @PostMapping("/api/v1/transfers")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "SIMULATE a fund transfer (validates accounts via the Account API; no money moves)")
    public TransferResponse transfer(@Valid @RequestBody TransferRequest request) {
        return transfers.transfer(request);
    }
}
