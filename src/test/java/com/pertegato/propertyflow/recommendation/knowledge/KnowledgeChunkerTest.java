package com.pertegato.propertyflow.recommendation.knowledge;

import com.pertegato.propertyflow.recommendation.knowledge.KnowledgeChunker.Chunk;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class KnowledgeChunkerTest {

    @Test
    void statuteIsSplitPerArticleAndTextBeforeFirstArticleIsIgnored() {
        String text = String.join("\n",
                "Deckblatt mit Inhaltsübersicht",
                "Art. 259",
                "Der Mieter muss Mängel, die durch kleine Reinigungen oder Ausbesserungen behoben werden können,",
                "auf eigene Kosten beseitigen.",
                "Art. 259a",
                "1 Entstehen an der Sache Mängel, so kann der Mieter verlangen, dass der Vermieter den Mangel beseitigt.");

        List<Chunk> chunks = KnowledgeChunker.chunk(text, true);

        assertEquals(2, chunks.size());
        assertEquals("Art. 259 OR", chunks.get(0).section());
        assertTrue(chunks.get(0).content().startsWith("Art. 259 OR: Der Mieter muss Mängel"));
        assertEquals("Art. 259a OR", chunks.get(1).section());
        assertFalse(chunks.get(0).content().contains("Deckblatt"));
    }

    @Test
    void wrappedProseLinesAreNotHeadings() {
        assertFalse(KnowledgeChunker.isHeading("Ende eines Satzes.", "Mängel an der Mietwohnung sind ärgerlich und führen", "oft zu Konflikten."));
        assertFalse(KnowledgeChunker.isHeading("Ende eines Satzes.", "Die Behebung solcher Schäden gehört zum alltäglichen", "Unterhalt."));
        assertFalse(KnowledgeChunker.isHeading("ohne Satzende", "Der kleine Mangel", "Von einem kleinen Mangel spricht man."));
        assertTrue(KnowledgeChunker.isHeading("Ende eines Satzes.", "Der kleine Mangel (kleiner Unterhalt)", "Von einem kleinen Mangel spricht man."));
        assertTrue(KnowledgeChunker.isHeading(null, "Schädlingsbekämpfung – wer bezahlt?", "Treten Schädlinge auf, liegt ein Mangel vor."));
    }

    @Test
    void shortSectionsAreMergedAndLongSectionsAreSplitAtSentences() {
        String sentence = "Dieser Satz beschreibt eine Regel zum kleinen Unterhalt der Mietwohnung sehr ausführlich.";
        String longBody = String.join(" ", Collections.nCopies(60, sentence));
        String text = String.join("\n",
                "Einleitung zum Merkblatt mit einigen Worten.",
                "Kurze Regel",
                "Nur ein kurzer Absatz.",
                "Lange Regel",
                longBody);

        List<Chunk> chunks = KnowledgeChunker.chunk(text, false);

        assertTrue(chunks.size() >= 3);
        assertTrue(chunks.get(0).content().contains("Einleitung") && chunks.get(0).content().contains("Kurze Regel"));
        for (Chunk chunk : chunks) {
            assertTrue(KnowledgeChunker.words(chunk.content()) <= KnowledgeChunker.TARGET_WORDS * 1.3, chunk.section());
        }
        assertEquals("Lange Regel", chunks.get(chunks.size() - 1).section());
    }
}
