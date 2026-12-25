package com.techstore.cartservice.exception;

public class ConflictException extends RuntimeException {
    public ConflictException(String message) { super(message); }
}
