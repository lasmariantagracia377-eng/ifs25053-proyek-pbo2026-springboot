package org.delcom.ifs25053proyekpbo2026springboot.adapter.ai;

import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.Occasion;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.Place;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.PlaceCategory;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.PlaceStatus;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.RecommendationMode;
import org.delcom.ifs25053proyekpbo2026springboot.domain.exception.AiUnavailableException;
import org.delcom.ifs25053proyekpbo2026springboot.domain.model.PlaceDraft;
import org.delcom.ifs25053proyekpbo2026springboot.domain.model.RecommendationContext;
import org.delcom.ifs25053proyekpbo2026springboot.domain.model.RecommendationItem;
import org.delcom.ifs25053proyekpbo2026springboot.domain.model.RecommendationRequest;
import org.delcom.ifs25053proyekpbo2026springboot.domain.model.TasteProfile;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AiResponseParserTest {

    private AiResponseParser parser;
    private RecommendationContext collectionCtx;
    private RecommendationContext exploreCtx;

    @BeforeEach
    void setUp() {
        parser = new AiResponseParser(new ObjectMapper());
        LocalDate today = LocalDate.of(2026, 12, 8);
        LocalDateTime now = LocalDateTime.of(2026, 12, 8, 12, 0);
        Place p1 = Place.create(1, new PlaceDraft("Soto", PlaceCategory.WARUNG, null, null, null, null, "",
                PlaceStatus.WISHLIST, null, false, null, null, false), today, now).withId(10);
        TasteProfile profile = new TasteProfile(0, List.of(), null, 0, List.of(), List.of());

        collectionCtx = new RecommendationContext(
                RecommendationMode.FROM_COLLECTION,
                new RecommendationRequest(RecommendationMode.FROM_COLLECTION, Occasion.MAKAN_SIANG, null, null, null),
                List.of(p1),
                profile,
                2
        );
        exploreCtx = new RecommendationContext(
                RecommendationMode.EXPLORE,
                new RecommendationRequest(RecommendationMode.EXPLORE, Occasion.NONGKRONG, null, null, null),
                List.of(),
                profile,
                2
        );
    }

    @Test
    void parsesAnthropicEnvelopeFencedJsonAndDirectJson() {
        String envelope = """
                {
                  "content": [
                    {
                      "type": "text",
                      "text": "```json\\n{\\"items\\":[{\\"placeId\\":999,\\"title\\":\\"Palsu\\",\\"reason\\":\\"X\\"},{\\"placeId\\":\\"bad\\",\\"title\\":\\"BadId\\",\\"reason\\":\\"X\\"},{\\"placeId\\":10,\\"title\\":\\"Soto\\",\\"reason\\":\\"Hangat\\",\\"searchQuery\\":null},{\\"placeId\\":10,\\"title\\":\\"Ke2\\",\\"reason\\":\\"Enak\\"},{\\"placeId\\":10,\\"title\\":\\"Ke3\\",\\"reason\\":\\"Lebih\\"}]}\\n```"
                    }
                  ]
                }
                """;

        List<RecommendationItem> items = parser.parse(envelope, collectionCtx);
        assertThat(items).hasSize(2);
        assertThat(items.getFirst().placeId()).isEqualTo(10);
        assertThat(items.getFirst().searchQuery()).isNull();

        String directExplore = """
                {"items":[
                  {"placeId":null,"title":"","reason":"kosong"},
                  {"placeId":null,"title":"Kopi","reason":""},
                  {"placeId":99,"title":"%s","reason":"%s","searchQuery":"%s"}
                ]}
                """.formatted("T".repeat(120), "R".repeat(320), "Q".repeat(120));

        List<RecommendationItem> exploreItems = parser.parse(directExplore, exploreCtx);
        assertThat(exploreItems).hasSize(1);
        assertThat(exploreItems.getFirst().placeId()).isNull();
        assertThat(exploreItems.getFirst().title()).hasSize(100);
        assertThat(exploreItems.getFirst().reason()).hasSize(300);
        assertThat(exploreItems.getFirst().searchQuery()).hasSize(100);

        String shortFence = """
                {"content":[{"text":"```{\\"items\\":[{\\"title\\":\\"Teh\\",\\"reason\\":\\"Segar\\",\\"searchQuery\\":\\" \\"}]}```"}]}
                """;
        // No newline inside fence -> treated as plain string and hits JacksonException
        assertThatThrownBy(() -> parser.parse(shortFence, exploreCtx)).isInstanceOf(AiUnavailableException.class);

        String unclosedFence = """
                {"content":[{"text":"```json\\n{\\"items\\":[]}"}]}
                """;
        assertThatThrownBy(() -> parser.parse(unclosedFence, exploreCtx)).isInstanceOf(AiUnavailableException.class);
    }

    @Test
    void rejectsEmptyInvalidOrUnmatchedResponses() {
        assertThatThrownBy(() -> parser.parse(null, exploreCtx)).isInstanceOf(AiUnavailableException.class);
        assertThatThrownBy(() -> parser.parse("  ", exploreCtx)).isInstanceOf(AiUnavailableException.class);
        assertThatThrownBy(() -> parser.parse("not json", exploreCtx)).isInstanceOf(AiUnavailableException.class);
        assertThatThrownBy(() -> parser.parse("{\"items\":\"bukan-array\"}", exploreCtx))
                .isInstanceOf(AiUnavailableException.class);
        assertThatThrownBy(() -> parser.parse("{\"content\":[],\"items\":[]}", exploreCtx))
                .isInstanceOf(AiUnavailableException.class);
        assertThatThrownBy(() -> parser.parse("{\"choices\":[],\"items\":[]}", exploreCtx))
                .isInstanceOf(AiUnavailableException.class);
        assertThatThrownBy(() -> parser.parse("{\"items\":[{\"placeId\":88,\"title\":\"X\",\"reason\":\"Y\"}]}", collectionCtx))
                .isInstanceOf(AiUnavailableException.class);

        String openAiEnvelope = """
                {"choices":[{"message":{"content":"{\\"items\\":[{\\"placeId\\":null,\\"title\\":\\"Bakso\\",\\"reason\\":\\"Kuah hangat\\",\\"searchQuery\\":\\"bakso\\"}]}"}}]}
                """;
        List<RecommendationItem> openAiItems = parser.parse(openAiEnvelope, exploreCtx);
        assertThat(openAiItems).hasSize(1);
        assertThat(openAiItems.getFirst().title()).isEqualTo("Bakso");
    }
}
