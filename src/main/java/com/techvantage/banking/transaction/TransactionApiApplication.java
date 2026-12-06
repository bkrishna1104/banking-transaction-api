package com.techvantage.banking.transaction;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * TechVantageSolutions Internal Banking Operations Portal - Transaction API.
 *
 * <p>SIMULATION ONLY. Provides synthetic transaction history and a simulated fund-transfer workflow that
 * validates accounts through the Account API (http://account-api:8082). No money moves anywhere and
 * balances are never modified. This is NOT a banking transaction engine.</p>
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class TransactionApiApplication {

    public static void main(String[] args) {
        SpringApplication.run(TransactionApiApplication.class, args);
    }
}
