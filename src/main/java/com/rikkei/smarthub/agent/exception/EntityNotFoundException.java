package com.rikkei.smarthub.agent.exception;

public class EntityNotFoundException extends RuntimeException {
    public EntityNotFoundException(String message) {
        super(message);
    }

    public EntityNotFoundException(String entityType, String identifier) {
        super(entityType + " not found: " + identifier);
    }
}