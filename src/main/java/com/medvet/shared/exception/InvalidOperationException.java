package com.medvet.shared.exception;

public class InvalidOperationException extends DomainException {

    public InvalidOperationException(String message) {
        super(message, 400);
    }
}
