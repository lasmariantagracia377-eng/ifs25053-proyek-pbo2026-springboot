package org.delcom.ifs25053proyekpbo2026springboot.domain.port;

import org.delcom.ifs25053proyekpbo2026springboot.domain.model.PlaceDraft;

import java.util.List;

/**
 * Port generator data contoh tempat makan (AI atau template lokal).
 */
public interface ISamplePlaceGenerator {

    List<PlaceDraft> generateSamples(int count);
}
