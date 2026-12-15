package com.dimitrimonteiro.clinicflow.common;

/** Base type for expected business-rule failures; mapped to RFC 7807 responses. */
public abstract class DomainException extends RuntimeException {
    protected DomainException(String message) {
        super(message);
    }
}
