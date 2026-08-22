package com.example.inventorymngt.exception;

// Thrown when a requested record does not exist, or has been soft deleted. Mapped to 404.
public class NotFoundException extends RuntimeException {

    public NotFoundException(String message) {
        super(message);
    }

    public static NotFoundException product(Long id) {
        return new NotFoundException("Product " + id + " was not found");
    }

    public static NotFoundException order(Long id) {
        return new NotFoundException("Order " + id + " was not found");
    }
}
