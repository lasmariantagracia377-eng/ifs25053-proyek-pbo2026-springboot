package org.delcom.ifs25053proyekpbo2026springboot.domain.exception;

/**
 * Dilempar ketika layanan AI eksternal tidak tersedia atau mengembalikan respons tidak valid.
 */
public class AiUnavailableException extends DomainException {

    public AiUnavailableException(String message) {
        super(message);
    }

    public AiUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
