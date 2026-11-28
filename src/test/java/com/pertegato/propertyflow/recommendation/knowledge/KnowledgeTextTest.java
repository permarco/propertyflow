package com.pertegato.propertyflow.recommendation.knowledge;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class KnowledgeTextTest {

    @Test
    void joinsHyphenatedLinesKeepsCompoundsAndDropsRecurringNoise() {
        String raw = String.join("\n",
                "Eine Dienstleistung des HEV Kanton Luzern - Tel. 041 211 12 13",
                "Ein Wohnungswechsel ist mit grossem Aufwand verbun-",
                "den. Informations-",
                "und Rügepflicht gelten. Behoben wer -",
                "den können Mängel.",
                "Seite 1/2",
                "Mieterinnen- und Mieterverband",
                "Ge­",
                "genpflicht");

        String cleaned = KnowledgeText.clean(raw);

        assertEquals(String.join("\n",
                "Ein Wohnungswechsel ist mit grossem Aufwand verbunden. Informations-",
                "und Rügepflicht gelten. Behoben werden können Mängel.",
                "Gegenpflicht"), cleaned);
    }
}
