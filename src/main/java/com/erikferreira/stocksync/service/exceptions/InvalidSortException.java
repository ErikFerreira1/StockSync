package com.erikferreira.stocksync.service.exceptions;

public class InvalidSortException extends RuntimeException {
    public InvalidSortException() {
        super("Unsupported sort field");
    }
}
