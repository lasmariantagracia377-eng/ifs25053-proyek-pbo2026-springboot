package org.delcom.ifs25053proyekpbo2026springboot.domain.exception;

/**
 * Kelas dasar seluruh exception domain JajanKu.
 */
public class DomainException extends RuntimeException {

    public DomainException(String message) {
        super(message);
    }

    public DomainException(String message, Throwable cause) {
        super(message, cause);
    }
}
