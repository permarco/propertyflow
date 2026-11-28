package com.pertegato.propertyflow.recommendation.ai;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class QueryRewriterTest {

    @Test
    void promptMatchesTheMeasuredSpikePrompt() throws Exception {
        // Messung (Spike/Live-Test) und Produkt müssen dieselbe Umformulierung verwenden.
        String spike = Files.readString(Path.of("dev/retrieval/spike.py"), StandardCharsets.UTF_8);
        assertTrue(spike.contains("REWRITE_PROMPT_VERSION = \"" + QueryRewriter.PROMPT_VERSION + "\""));
        for (String line : QueryRewriter.PROMPT.lines().toList()) {
            assertTrue(spike.contains(line), "Prompt weicht vom Spike ab: " + line);
        }
    }

    @Test
    void keepsOnlyTheFirstLineWithoutQuotes() {
        assertEquals("Leuchtmittel Küche defekt", QueryRewriter.clean("\"Leuchtmittel Küche defekt\"\nErklärung: ..."));
        assertEquals(400, QueryRewriter.clean("x".repeat(1_000)).length());
    }
}
