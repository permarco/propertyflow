package com.pertegato.propertyflow.triage.service;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Mindest- und Höchstdringlichkeit nach Sache statt nach Tonfall (Liste des Projektinhabers).
 *
 * <p>Testfälle zeigten, dass die KI-Dringlichkeit dem Tonfall folgt: Kühlschrank defekt → LOW,
 * Glühbirne mit «Dringend!!!!!» → HIGH. Nach der Analyse wird die Stufe deshalb auf das Minimum
 * angehoben und auf das Maximum gesenkt, wenn ein Listenwort in einer Mieternachricht vorkommt.
 * Ein Maximum gilt nur, wenn jeder erkannte Eintrag eines hat (Glühbirne und Funken → keine Senkung);
 * CRITICAL wird nie gesenkt, weil die Gefahrenbeurteilung der Analyse Vorrang hat.
 */
public final class UrgencyBounds {

    private static final List<String> LEVELS = List.of("LOW", "NORMAL", "HIGH", "CRITICAL");
    private static final int WHOLE_WORD_LENGTH = 5;
    private static final int NEGATION_WINDOW = 3;
    private static final Set<String> NEGATIONS = Set.of("kein", "keine", "keinen", "keiner", "keinem", "nicht", "ohne", "nie");
    private static final JsonMapper JSON = JsonMapper.builder().build();

    private final String version;
    private final List<Entry> entries;

    private record Entry(String id, List<String> words, String min, String max, List<String> unlessAlso) {
    }

    /** Ergebnis der Begrenzung; {@code rule} nennt die wirksamen Einträge oder ist leer. */
    public record Bounded(String urgency, String rule) {
    }

    private UrgencyBounds(String version, List<Entry> entries) {
        this.version = version;
        this.entries = entries;
    }

    public static UrgencyBounds read(InputStream input) {
        try (input) {
            JsonNode root = JSON.readTree(input);
            List<Entry> entries = new ArrayList<>();
            for (JsonNode entry : root.path("entries")) {
                List<String> words = new ArrayList<>();
                entry.path("words").forEach(word -> words.add(word.asString().strip().toLowerCase(Locale.ROOT)));
                String min = level(entry.path("min"));
                String max = level(entry.path("max"));
                require(!entry.path("id").asString().isBlank() && !words.isEmpty() && (min != null || max != null)
                        && (min == null || max == null || LEVELS.indexOf(min) <= LEVELS.indexOf(max)));
                List<String> unlessAlso = new ArrayList<>();
                entry.path("unlessAlso").forEach(id -> unlessAlso.add(id.asString()));
                entries.add(new Entry(entry.path("id").asString(), List.copyOf(words), min, max, List.copyOf(unlessAlso)));
            }
            require(!entries.isEmpty());
            return new UrgencyBounds(root.path("version").asString("unbekannt"), List.copyOf(entries));
        } catch (IOException exception) {
            throw new IllegalStateException("URGENCY_BOUNDS_UNAVAILABLE", exception);
        }
    }

    public String version() {
        return version;
    }

    /** Begrenzt die Dringlichkeit der Analyse anhand der Mieternachrichten. */
    public Bounded apply(String urgency, List<String> tenantTexts) {
        String text = String.join("\n", tenantTexts).toLowerCase(Locale.ROOT);
        List<Entry> found = entries.stream().filter(entry -> entry.words().stream().anyMatch(word -> mentions(text, word))).toList();
        List<String> ids = found.stream().map(Entry::id).toList();
        // «Salz vom Geschirrspüler»: Der Geräte-Eintrag weicht dem spezifischeren kleinen Unterhalt.
        List<Entry> matched = found.stream().filter(entry -> entry.unlessAlso().stream().noneMatch(ids::contains)).toList();
        if (matched.isEmpty()) {
            return new Bounded(urgency, "");
        }
        int level = LEVELS.indexOf(urgency);
        int lower = matched.stream().filter(entry -> entry.min() != null).mapToInt(entry -> LEVELS.indexOf(entry.min())).max().orElse(0);
        boolean capped = matched.stream().allMatch(entry -> entry.max() != null);
        int upper = capped ? matched.stream().mapToInt(entry -> LEVELS.indexOf(entry.max())).max().orElseThrow() : LEVELS.size() - 1;
        int bounded = Math.max(lower, level);
        if (bounded > upper && !"CRITICAL".equals(urgency)) {
            bounded = upper;
        }
        String rule = String.join(",", matched.stream().map(Entry::id).toList());
        return new Bounded(LEVELS.get(bounded), rule);
    }

    /**
     * Kurze Wörter nur als ganzes Wort («Leck» nicht in «lecker»); längere auch am Anfang oder Ende
     * eines Kompositums («Kühlschranktür», «Hauptwasserschaden»); Wortgruppen als Teilstring.
     */
    static boolean mentions(String text, String word) {
        if (word.contains(" ")) {
            return text.contains(word);
        }
        int index = text.indexOf(word);
        while (index >= 0) {
            int end = index + word.length();
            boolean start = index == 0 || !Character.isLetter(text.charAt(index - 1));
            boolean ending = end == text.length() || !Character.isLetter(text.charAt(end));
            if ((word.length() <= WHOLE_WORD_LENGTH ? start && ending : start || ending) && !negated(text, index)
                    && !negatedAfter(text, end)) {
                return true;
            }
            index = text.indexOf(word, index + 1);
        }
        return false;
    }

    /**
     * Verneinung in den drei Wörtern davor im selben Satz («keine Funken und kein Brandgeruch»,
     * «ohne Rauch»). Testfall T7 vom 28.11.2026 wurde sonst wegen verneinter Gefahrwörter HIGH.
     */
    static boolean negated(String text, int index) {
        int sentence = Math.max(Math.max(text.lastIndexOf('.', index - 1), text.lastIndexOf('!', index - 1)),
                Math.max(text.lastIndexOf('?', index - 1), text.lastIndexOf('\n', index - 1)));
        String[] before = text.substring(sentence + 1, index).trim().split("[^\\p{L}]+");
        for (int position = Math.max(0, before.length - NEGATION_WINDOW); position < before.length; position++) {
            if (NEGATIONS.contains(before[position])) {
                return true;
            }
        }
        return false;
    }

    /**
     * Verneinung direkt nach dem Wort: «Die Glühbirne brennt nicht mehr» meldet kein Feuer
     * (Handtest vom 19.12.2026: wurde sonst über den Gefahreneintrag HIGH).
     */
    static boolean negatedAfter(String text, int end) {
        String[] after = text.substring(end).trim().split("[^\\p{L}]+", 3);
        return after.length > 0 && NEGATIONS.contains(after[0]);
    }

    private static String level(JsonNode node) {
        if (node.isMissingNode() || node.isNull()) {
            return null;
        }
        String level = node.asString();
        require(LEVELS.contains(level));
        return level;
    }

    private static void require(boolean valid) {
        if (!valid) {
            throw new IllegalStateException("URGENCY_BOUNDS_INVALID");
        }
    }
}
