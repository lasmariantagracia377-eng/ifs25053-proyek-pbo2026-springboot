package org.delcom.ifs25053proyekpbo2026springboot.domain.exception;

/**
 * Dilempar ketika input atau state melanggar aturan validasi bisnis.
 */
public class ValidationException extends DomainException {

    public ValidationException(String message) {
        super(message);
    }
}
