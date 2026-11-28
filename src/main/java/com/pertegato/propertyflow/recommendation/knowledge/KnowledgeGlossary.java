package com.pertegato.propertyflow.recommendation.knowledge;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Glossar Alltagswort → Fachbegriff des Projektinhabers (z. B. Pfunzle → Leuchtmittel).
 *
 * <p>Vor der Vektorsuche wird die Anfrage um die Fachbegriffe ergänzt, deren Alltagswörter darin vorkommen.
 * Gesucht wird als Teilwort, weil deutsche Komposita häufig sind («Küchenlampe»). Längere Wörter gehen vor
 * und verdecken kürzere an derselben Stelle: «Glühlampe» ist ein Leuchtmittel, «Lampe» allein die Leuchte.
 * Das Glossar ist fest und nachvollziehbar und braucht keinen Modellaufruf.
 */
public final class KnowledgeGlossary {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private final String version;
    private final List<Synonym> synonyms;

    private record Synonym(String word, String term) {
    }

    private KnowledgeGlossary(String version, List<Synonym> synonyms) {
        this.version = version;
        this.synonyms = synonyms.stream().sorted(Comparator.comparingInt((Synonym s) -> s.word().length()).reversed()).toList();
    }

    public static KnowledgeGlossary read(InputStream input) {
        try (input) {
            JsonNode root = JSON.readTree(input);
            List<Synonym> synonyms = new ArrayList<>();
            for (JsonNode entry : root.path("entries")) {
                String term = entry.path("term").asString();
                require(!term.isBlank());
                synonyms.add(new Synonym(term.toLowerCase(Locale.ROOT), term));
                for (JsonNode word : entry.path("synonyms")) {
                    require(word.isString() && word.asString().strip().length() >= 3);
                    synonyms.add(new Synonym(word.asString().strip().toLowerCase(Locale.ROOT), term));
                }
            }
            require(!synonyms.isEmpty());
            return new KnowledgeGlossary(root.path("version").asString("unbekannt"), synonyms);
        } catch (IOException exception) {
            throw new IllegalStateException("KNOWLEDGE_GLOSSARY_UNAVAILABLE", exception);
        }
    }

    public String version() {
        return version;
    }

    /** Fachbegriffe, deren Alltagswörter in der Anfrage vorkommen, in der Reihenfolge ihres Auftretens. */
    public List<String> terms(String query) {
        String text = query.toLowerCase(Locale.ROOT);
        boolean[] covered = new boolean[text.length()];
        record Found(int position, String term) {
        }
        List<Found> found = new ArrayList<>();
        for (Synonym synonym : synonyms) {
            int from = 0;
            int index;
            while ((index = text.indexOf(synonym.word(), from)) >= 0) {
                int end = index + synonym.word().length();
                boolean free = true;
                for (int position = index; position < end && free; position++) {
                    free = !covered[position];
                }
                if (free) {
                    for (int position = index; position < end; position++) {
                        covered[position] = true;
                    }
                    found.add(new Found(index, synonym.term()));
                }
                from = end;
            }
        }
        Set<String> terms = new LinkedHashSet<>();
        found.stream().sorted(Comparator.comparingInt(Found::position)).forEach(item -> terms.add(item.term()));
        return List.copyOf(terms);
    }

    /**
     * Eigene Suchanfrage nur aus den Fachbegriffen, oder {@code null}, wenn kein Glossarwort vorkommt.
     *
     * <p>Gemessen: An den ganzen Satz angehängt, verschiebt ein einzelnes Wort das Embedding kaum
     * (Leuchtmittel-Abschnitt auf Rang 11–17). Als eigene kurze Anfrage liegt er auf Rang 2.
     */
    public String expand(String query) {
        List<String> terms = terms(query);
        return terms.isEmpty() ? null : String.join(" ", terms);
    }

    private static void require(boolean valid) {
        if (!valid) {
            throw new IllegalStateException("KNOWLEDGE_GLOSSARY_INVALID");
        }
    }
}
