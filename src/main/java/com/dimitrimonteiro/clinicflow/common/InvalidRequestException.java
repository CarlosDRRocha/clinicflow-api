package com.dimitrimonteiro.clinicflow.common;

/** Semantically invalid request that bean validation cannot express (HTTP 400). */
public class InvalidRequestException extends DomainException {
    public InvalidRequestException(String message) {
        super(message);
    }
}
