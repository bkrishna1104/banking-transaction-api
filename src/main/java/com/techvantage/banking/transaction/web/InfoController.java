package com.techvantage.banking.transaction.web;

import com.techvantage.banking.transaction.client.AccountClient;
import com.techvantage.banking.transaction.config.BankingProperties;
import com.techvantage.banking.transaction.dto.TransactionDtos.ServiceInfo;
import com.techvantage.banking.transaction.model.TransactionStatus;
import com.techvantage.banking.transaction.service.TransactionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.info.BuildProperties;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "Service info")
public class InfoController {

    private final BankingProperties properties;
    private final TransactionService service;
    private final AccountClient accountClient;
    private final String version;

    public InfoController(BankingProperties properties, TransactionService service, AccountClient accountClient,
                          ObjectProvider<BuildProperties> buildProperties) {
        this.properties = properties;
        this.service = service;
        this.accountClient = accountClient;
        BuildProperties build = buildProperties.getIfAvailable();
        this.version = build != null ? build.getVersion() : "dev";
    }

    @GetMapping("/api/v1/info")
    @Operation(summary = "Service version, build, dataset and dependency status")
    public ServiceInfo info() {
        Map<String, Long> dataset = new LinkedHashMap<>();
        dataset.put("transactions", service.count());
        for (TransactionStatus s : TransactionStatus.values()) {
            dataset.put(s.name().toLowerCase(), service.countByStatus(s));
        }
        return new ServiceInfo("transaction-api", version, properties.environment(), properties.buildNumber(),
                properties.gitCommit(), dataset, Map.of("account-api", accountClient.ping()),
                "Training system. Transfers are SIMULATED. Synthetic data in in-memory H2 - lost on restart.");
    }
}
