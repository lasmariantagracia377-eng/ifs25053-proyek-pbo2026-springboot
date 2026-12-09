package org.delcom.ifs25053proyekpbo2026springboot.adapter.ai;

import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.PlaceCategory;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.PlaceStatus;
import org.delcom.ifs25053proyekpbo2026springboot.domain.exception.AiUnavailableException;
import org.delcom.ifs25053proyekpbo2026springboot.domain.model.PlaceDraft;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AiSamplePlaceGeneratorTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-09T03:00:00Z"), ZoneId.of("Asia/Jakarta"));

    @Test
    void generatesAndNormalizesSamplePlacesFromOpenAiEnvelope() {
        ObjectMapper mapper = new ObjectMapper();
        AiHttpTransport transport = (url, headers, body, ct, rt) -> {
            assertThat(url).isEqualTo("https://delcom.org/api/v1/chat/completions");
            return new AiHttpTransport.HttpResult(200, """
                    {"choices":[{"message":{"content":"{\\"places\\":[{\\"name\\":\\"   \\"},{\\"name\\":\\"Bakso Malang\\",\\"category\\":\\"UNKNOWN_CAT\\",\\"area\\":\\" \\",\\"avgPrice\\":0,\\"signatureDish\\":\\"\\",\\"notes\\":\\"Mantap\\",\\"status\\":\\"VISITED\\",\\"rating\\":9,\\"favorite\\":true},{\\"name\\":\\"Kopi Tuku\\",\\"category\\":\\"KAFE\\",\\"area\\":\\"Cipete\\",\\"avgPrice\\":\\"mahal\\",\\"signatureDish\\":\\"Kopi Susu\\",\\"notes\\":\\"Enak\\",\\"status\\":\\"WISHLIST\\",\\"rating\\":5,\\"favorite\\":false},{\\"name\\":\\"Sate Taichan\\",\\"category\\":\\"KAKI_LIMA\\",\\"area\\":\\"Senayan\\",\\"avgPrice\\":35000,\\"signatureDish\\":\\"Sate Dada\\",\\"notes\\":\\"Pedas\\",\\"status\\":\\"VISITED\\",\\"rating\\":4,\\"favorite\\":false},{\\"name\\":\\"Extra\\",\\"category\\":\\"WARUNG\\",\\"status\\":\\"WISHLIST\\"}]}"}}]}
                    """);
        };

        AiSamplePlaceGenerator generator = new AiSamplePlaceGenerator(
                transport, mapper, CLOCK, "https://delcom.org/api/v1", "llm-test", "deepseek-v4-flash");
        List<PlaceDraft> drafts = generator.generateSamples(3);

        assertThat(drafts).hasSize(3);

        PlaceDraft first = drafts.get(0);
        assertThat(first.name()).isEqualTo("Bakso Malang");
        assertThat(first.category()).isEqualTo(PlaceCategory.WARUNG);
        assertThat(first.area()).isNull();
        assertThat(first.avgPrice()).isNull();
        assertThat(first.signatureDish()).isNull();
        assertThat(first.status()).isEqualTo(PlaceStatus.VISITED);
        assertThat(first.rating()).isEqualTo(5);
        assertThat(first.visitedAt()).isEqualTo(LocalDate.of(2026, 12, 9));
        assertThat(first.favorite()).isTrue();

        PlaceDraft second = drafts.get(1);
        assertThat(second.category()).isEqualTo(PlaceCategory.KAFE);
        assertThat(second.area()).isEqualTo("Cipete");
        assertThat(second.avgPrice()).isNull();
        assertThat(second.status()).isEqualTo(PlaceStatus.WISHLIST);
        assertThat(second.rating()).isNull();
        assertThat(second.visitedAt()).isNull();

        PlaceDraft third = drafts.get(2);
        assertThat(third.avgPrice()).isEqualTo(35_000L);
        assertThat(third.rating()).isEqualTo(4);
    }

    @Test
    void rejectsEmptyInvalidOrEmptyPlacesResponses() {
        ObjectMapper mapper = new ObjectMapper();
        AiSamplePlaceGenerator generator = new AiSamplePlaceGenerator(
                (u, h, b, c, r) -> new AiHttpTransport.HttpResult(200, "{}"),
                mapper, CLOCK, "https://delcom.org/api/v1", "llm-test", "deepseek-v4-flash");

        assertThatThrownBy(() -> generator.parsePlaces(null, 3)).isInstanceOf(AiUnavailableException.class);
        assertThatThrownBy(() -> generator.parsePlaces("  ", 3)).isInstanceOf(AiUnavailableException.class);
        assertThatThrownBy(() -> generator.parsePlaces("not-json", 3)).isInstanceOf(AiUnavailableException.class);
        assertThatThrownBy(() -> generator.parsePlaces("{\"places\":\"bad\"}", 3))
                .isInstanceOf(AiUnavailableException.class);
        assertThatThrownBy(() -> generator.parsePlaces("{\"places\":[{\"name\":\"\"}]}", 3))
                .isInstanceOf(AiUnavailableException.class);
    }
}
