package com.example.inventorymngt.exception;

// Thrown when a request is well formed but conflicts with the state of the system, such as
// ordering more units than are in stock or cancelling an order that is already cancelled.
// Mapped to 409.
public class BusinessRuleException extends RuntimeException {

    public BusinessRuleException(String message) {
        super(message);
    }
}
