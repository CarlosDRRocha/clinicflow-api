package com.dimitrimonteiro.clinicflow.common;

/** Thrown when a request conflicts with current state (e.g. double-booking). Maps to HTTP 409. */
public class ConflictException extends DomainException {
    public ConflictException(String message) {
        super(message);
    }
}
