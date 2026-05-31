package com.medvet.shared.exception;

public class ValidationException extends DomainException {

    public ValidationException(String message) {
        super(message, 422);
    }
}
