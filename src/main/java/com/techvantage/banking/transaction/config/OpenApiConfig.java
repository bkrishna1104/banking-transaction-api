package com.techvantage.banking.transaction.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI transactionApiOpenApi() {
        return new OpenAPI().info(new Info()
                .title("TechVantageSolutions Banking - Transaction API")
                .version("v1")
                .description("Synthetic transaction history and SIMULATED fund transfers. "
                        + "TRAINING SYSTEM - not a banking transaction engine; no money moves.")
                .license(new License().name("Training use only")));
    }
}
