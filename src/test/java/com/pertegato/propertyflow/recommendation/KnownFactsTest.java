package com.pertegato.propertyflow.recommendation;

import com.pertegato.propertyflow.recommendation.service.KnownFacts;
import com.pertegato.propertyflow.recommendation.service.Recommendation.Result;
import com.pertegato.propertyflow.recommendation.service.Recommendation.Source;
import com.pertegato.propertyflow.recommendation.service.RecommendationService;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class KnownFactsTest {

    private final KnownFacts facts = KnownFacts.read(KnownFactsTest.class.getResourceAsStream("/knowledge/raeume.json"));

    @Test
    void namedRoomRemovesTheRoomQuestion() {
        // Testfall des Projektinhabers vom 28.11.2026.
        assertEquals(List.of("RQ-001"), facts.withoutAnswered(List.of("RQ-001", "RQ-002"),
                context("TENANT", "Das Leuchtmittel im meinem Gang ist kapput. Ich bitte Sie diese sofort zu ersetzten ich bin im dunklen.")));
        assertEquals(List.of(), facts.withoutAnswered(List.of("RQ-002"), context("TENANT", "Die Birne in der Küchenlampe ist ausgebrannt.")));
        assertEquals(List.of(), facts.withoutAnswered(List.of("RQ-002"), context("TENANT", "Im Hausgang ist es dunkel.")));
        assertEquals(List.of(), facts.withoutAnswered(List.of("RQ-002"), context("TENANT", "Das WC läuft ständig.")));
    }

    @Test
    void roomQuestionStaysWithoutRoomOrWhenOnlyStaffNamedIt() {
        assertEquals(List.of("RQ-002"), facts.withoutAnswered(List.of("RQ-002"), context("TENANT", "Die Glühbirne ist kaputt.")));
        // «vergangen» enthält «gang» im Wortinneren und ist keine Raumangabe.
        assertEquals(List.of("RQ-002"), facts.withoutAnswered(List.of("RQ-002"), context("TENANT", "Seit vergangener Woche flackert das Licht.")));
        assertEquals(List.of("RQ-002"), facts.withoutAnswered(List.of("RQ-002"), context("STAFF", "Ist es in der Küche?")));
    }

    @Test
    void recommendationServiceAppliesTheCheck() {
        Source source = new Source("s", "1", "Merkblatt", "A", "Auswechseln von Leuchtmitteln ist Sache der Mieterschaft.");
        String output = """
                {"responsibility":"Mieterschaft","procedure":"Selbst ersetzen","humanRequired":false,
                "questions":["RQ-001","RQ-002"],"sources":[{"id":"s","version":"1","evidence":"Auswechseln von Leuchtmitteln"}]}
                """;
        RecommendationService service = new RecommendationService(query -> List.of(source), input -> output, "test", facts);
        Result result = service.recommend(context("TENANT", "Das Leuchtmittel im Gang ist kaputt."));
        assertEquals(List.of("RQ-001"), result.questions());
    }

    private static String context(String author, String text) {
        return """
                {"messages":[{"id":"6f0c2c7e-1d7e-4f2b-9d55-0a8f2f4f0001","author":"%s","text":"%s","sequence":1}],"questions":[]}
                """.formatted(author, text);
    }
}
