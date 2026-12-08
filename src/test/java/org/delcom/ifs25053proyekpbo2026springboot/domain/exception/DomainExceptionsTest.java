package org.delcom.ifs25053proyekpbo2026springboot.domain.exception;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class DomainExceptionsTest {

    @Test
    void exceptionsPreserveMessageAndCause() {
        RuntimeException cause = new RuntimeException("akar");
        assertThat(new DomainException("umum").getMessage()).isEqualTo("umum");
        assertThat(new DomainException("sebab", cause).getCause()).isSameAs(cause);
        assertThat(new EntityNotFoundException("hilang").getMessage()).isEqualTo("hilang");
        assertThat(new ValidationException("tidak valid").getMessage()).isEqualTo("tidak valid");
        assertThat(new ForbiddenException("ditolak").getMessage()).isEqualTo("ditolak");
        assertThat(new AiUnavailableException("ai mati").getMessage()).isEqualTo("ai mati");
        assertThat(new AiUnavailableException("ai error", cause).getCause()).isSameAs(cause);
        assertThat(new QuotaExceededException("habis").getMessage()).isEqualTo("habis");
    }
}
