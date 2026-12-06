package com.techvantage.banking.transaction.config;

import java.net.http.HttpClient;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
public class AppConfig {

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

    /** HTTP client for the Account API with explicit connect/read timeouts. */
    @Bean
    public RestClient accountApiRestClient(RestClient.Builder builder, BankingProperties properties) {
        BankingProperties.Downstream cfg = properties.accountApi();
        HttpClient httpClient = HttpClient.newBuilder().connectTimeout(cfg.connectTimeout()).build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(httpClient);
        factory.setReadTimeout(cfg.readTimeout());
        return builder.baseUrl(cfg.baseUrl()).requestFactory(factory).build();
    }
}
