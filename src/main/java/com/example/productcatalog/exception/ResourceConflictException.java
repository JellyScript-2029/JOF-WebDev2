package com.example.productcatalog.exception;

/** Thrown when an operation is not allowed because of the current state (e.g. deleting a category that still has products). */
public class ResourceConflictException extends RuntimeException {

    public ResourceConflictException(String message) {
        super(message);
    }
}
