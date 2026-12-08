package org.delcom.ifs25053proyekpbo2026springboot.domain.exception;

/**
 * Dilempar ketika pengguna tidak memiliki hak akses atas aksi atau data.
 */
public class ForbiddenException extends DomainException {

    public ForbiddenException(String message) {
        super(message);
    }
}
