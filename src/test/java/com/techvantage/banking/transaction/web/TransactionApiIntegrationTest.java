package com.techvantage.banking.transaction.web;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.techvantage.banking.transaction.client.AccountClient;
import com.techvantage.banking.transaction.client.AccountServiceUnavailableException;
import com.techvantage.banking.transaction.dto.TransactionDtos.AccountSnapshot;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** Full application with 400 transactions; the Account API is replaced by a Mockito bean. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class TransactionApiIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private AccountClient accountClient;

    private static Optional<AccountSnapshot> active(String id, String available) {
        return Optional.of(new AccountSnapshot(id, "CUST000001", "INR", new BigDecimal(available), "ACTIVE"));
    }

    @Test
    void historyByAccount() throws Exception {
        // 120 accounts, 400 transactions: ACC1 has transactions 1, 121, 241, 361
        mvc.perform(get("/api/v1/transactions").param("accountId", "ACC000000001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].accountId").value("ACC000000001"));
    }

    @Test
    void transactionAndStatusLookup() throws Exception {
        mvc.perform(get("/api/v1/transactions/TXN0000000001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.transactionId").value("TXN0000000001"));
        mvc.perform(get("/api/v1/transactions/TXN0000000001/status"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").isNotEmpty());
    }

    @Test
    void invalidStatusFilterIs400() throws Exception {
        mvc.perform(get("/api/v1/transactions").param("status", "MAYBE"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void successfulSimulatedTransfer() throws Exception {
        when(accountClient.findAccount("ACC000000001")).thenReturn(active("ACC000000001", "50000"));
        when(accountClient.findAccount("ACC000000002")).thenReturn(active("ACC000000002", "10"));

        mvc.perform(post("/api/v1/transfers").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fromAccountId\":\"ACC000000001\",\"toAccountId\":\"ACC000000002\","
                                + "\"amount\":1500.00,\"description\":\"rent\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("SUCCESS"))
                .andExpect(jsonPath("$.simulated").value(true));
    }

    @Test
    void failedTransferForInsufficientFunds() throws Exception {
        when(accountClient.findAccount("ACC000000003")).thenReturn(active("ACC000000003", "100"));
        when(accountClient.findAccount("ACC000000004")).thenReturn(active("ACC000000004", "10"));

        mvc.perform(post("/api/v1/transfers").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fromAccountId\":\"ACC000000003\",\"toAccountId\":\"ACC000000004\","
                                + "\"amount\":999.00}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("FAILED"));
    }

    @Test
    void transferValidationAndDependencyFailure() throws Exception {
        mvc.perform(post("/api/v1/transfers").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fromAccountId\":\"ACC000000001\",\"toAccountId\":\"ACC000000002\","
                                + "\"amount\":-5}"))
                .andExpect(status().isBadRequest());

        when(accountClient.findAccount(anyString()))
                .thenThrow(new AccountServiceUnavailableException("down", new RuntimeException()));
        mvc.perform(post("/api/v1/transfers").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fromAccountId\":\"ACC000000005\",\"toAccountId\":\"ACC000000006\","
                                + "\"amount\":5}"))
                .andExpect(status().isServiceUnavailable());
    }

    @Test
    void probesAndInfo() throws Exception {
        when(accountClient.ping()).thenReturn("UP");
        mvc.perform(get("/actuator/health/readiness")).andExpect(status().isOk());
        mvc.perform(get("/api/v1/info"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.service").value("transaction-api"))
                .andExpect(jsonPath("$.dataset.transactions").isNumber());
    }
}
