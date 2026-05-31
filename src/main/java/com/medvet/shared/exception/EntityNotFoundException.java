package com.medvet.shared.exception;

public class EntityNotFoundException extends DomainException {

    public EntityNotFoundException(String message) {
        super(message, 404);
    }
}
