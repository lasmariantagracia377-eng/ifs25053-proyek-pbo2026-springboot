package org.delcom.ifs25053proyekpbo2026springboot.domain.exception;

/**
 * Dilempar ketika kuota permintaan AI harian pengguna telah habis.
 */
public class QuotaExceededException extends DomainException {

    public QuotaExceededException(String message) {
        super(message);
    }
}
