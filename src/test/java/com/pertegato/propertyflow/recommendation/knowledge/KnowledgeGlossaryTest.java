package com.pertegato.propertyflow.recommendation.knowledge;

import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class KnowledgeGlossaryTest {

    private final KnowledgeGlossary glossary = KnowledgeGlossary.read(
            KnowledgeGlossaryTest.class.getResourceAsStream("/knowledge/glossar.json"));

    @Test
    void everydayWordsBecomeTheMerkblattTerm() {
        assertEquals(List.of("Leuchtmittel"), glossary.terms("Die Pfunzle im Gang ist durchgebrannt."));
        assertEquals(List.of("Leuchtmittel"), glossary.terms("Die Glühbirne in der Küche ist kaputt."));
        assertEquals("Leuchtmittel", glossary.expand("Die Glühbirne in der Küche ist kaputt."));
        assertEquals("Leuchtmittel Leuchte", glossary.expand("Die Birne in der Küchenlampe ist ausgebrannt."));
    }

    @Test
    void lampIsTheFixtureUnlessALongerBulbWordCoversIt() {
        // Lampe allein ist die Leuchte; Glühlampe und Energiesparlampe sind Leuchtmittel.
        assertEquals(List.of("Leuchte"), glossary.terms("Die Deckenlampe flackert."));
        assertEquals(List.of("Leuchtmittel"), glossary.terms("Die Energiesparlampe ist kaputt."));
        assertEquals(List.of("Leuchtmittel", "Leuchte"), glossary.terms("Die Birne in der Küchenlampe ist ausgebrannt."));
    }

    @Test
    void queriesWithoutGlossaryWordsAddNoSearch() {
        assertNull(glossary.expand("Die Heizung ist kalt."));
    }
}
