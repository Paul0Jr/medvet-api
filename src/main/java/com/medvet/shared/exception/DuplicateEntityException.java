package com.medvet.shared.exception;

public class DuplicateEntityException extends DomainException {

    public DuplicateEntityException(String message) {
        super(message, 409);
    }
}
