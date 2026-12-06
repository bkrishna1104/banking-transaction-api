package com.techvantage.banking.transaction.client;

/** The Account API could not be reached (DNS failure, timeout, connection refused, 5xx). */
public class AccountServiceUnavailableException extends RuntimeException {

    public AccountServiceUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
