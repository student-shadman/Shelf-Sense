package com.shelfsense.exception;

public class ExpiredBatchException extends BusinessRuleException {
    public ExpiredBatchException(String message) {
        super(message);
    }
}
