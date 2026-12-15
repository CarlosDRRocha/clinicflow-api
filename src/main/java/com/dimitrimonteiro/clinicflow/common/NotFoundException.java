package com.dimitrimonteiro.clinicflow.common;

/**
 * Thrown when a resource does not exist <em>within the caller's tenant</em>. Cross-tenant access
 * deliberately returns 404 rather than 403 so the API does not leak the existence of another
 * clinic's records.
 */
public class NotFoundException extends DomainException {
    public NotFoundException(String resource) {
        super(resource + " not found");
    }
}
