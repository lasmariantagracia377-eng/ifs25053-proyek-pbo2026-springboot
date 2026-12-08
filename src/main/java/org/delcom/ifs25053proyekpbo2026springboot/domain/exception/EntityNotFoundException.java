package org.delcom.ifs25053proyekpbo2026springboot.domain.exception;

/**
 * Dilempar ketika entitas yang diminta tidak ditemukan.
 */
public class EntityNotFoundException extends DomainException {

    public EntityNotFoundException(String message) {
        super(message);
    }
}
