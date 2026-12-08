package org.delcom.ifs25053proyekpbo2026springboot.domain.model;

import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.User;

/**
 * Ringkasan pengguna beserta jumlah tempat makan miliknya untuk tampilan admin.
 */
public record UserSummary(User user, long placeCount) {
}
