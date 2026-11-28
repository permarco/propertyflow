package com.pertegato.propertyflow.recommendation.knowledge;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Teilt bereinigten Dokumenttext in fachlich zusammenhängende Abschnitte (Profil V2 aus ADR-007).
 *
 * <p>Merkblätter werden an erkannten Überschriften getrennt und bis etwa {@value #TARGET_WORDS}
 * Wörter zusammengelegt. Gesetzestext wird pro Artikel geteilt, damit Treffer zitierbar bleiben.
 */
public final class KnowledgeChunker {

    static final int TARGET_WORDS = 250;
    static final int MINIMUM_WORDS = 30;
    /** Aufzählungen ("• Auswechseln von Leuchtmitteln • ...") haben keine Satzzeichen. */
    private static final Pattern SENTENCE_OR_BULLET_END = Pattern.compile("(?<=[.!?:])\\s+|\\s+(?=[•▪])");
    private static final Pattern STATUTE_ARTICLE = Pattern.compile("^Art\\.\\s*(\\d+[a-z]*)\\s*$");
    private static final Pattern SENTENCE_END = Pattern.compile("(?<=[.!?:])\\s+");
    private static final Pattern SENTENCE_INSIDE = Pattern.compile("[.!?] ");
    private static final Pattern WHITESPACE = Pattern.compile("\\s+");

    private KnowledgeChunker() {
    }

    public record Chunk(String section, String content) {
    }

    /**
     * Chunking-Profil: Zielgrösse in Wörtern und ob lange Abschnitte auch vor Aufzählungspunkten geteilt werden.
     */
    public record Profile(String name, int targetWords, boolean splitBullets) {
        /** Profil V2 aus ADR-007. */
        public static final Profile V2 = new Profile("struct250", TARGET_WORDS, false);
        /** Kleinere Abschnitte, Variante B des Retrieval-Spikes (configVersion 3). */
        public static final Profile COMPACT = new Profile("struct100-bullets", 100, true);

        public static Profile named(String name) {
            return COMPACT.name().equals(name) ? COMPACT : V2;
        }
    }

    public static List<Chunk> chunk(String text, boolean statute) {
        return chunk(text, statute, Profile.V2);
    }

    public static List<Chunk> chunk(String text, boolean statute, Profile profile) {
        return statute ? statuteChunks(text) : structuredChunks(text, profile);
    }

    private static List<Chunk> statuteChunks(String text) {
        List<Chunk> chunks = new ArrayList<>();
        String article = null;
        List<String> body = new ArrayList<>();
        for (String line : text.split("\n")) {
            Matcher match = STATUTE_ARTICLE.matcher(line);
            if (match.matches()) {
                addArticle(chunks, article, body);
                article = match.group(1);
                body = new ArrayList<>();
            } else if (article != null) {
                body.add(line);
            }
        }
        addArticle(chunks, article, body);
        return chunks;
    }

    private static void addArticle(List<Chunk> chunks, String article, List<String> body) {
        if (article != null && !body.isEmpty()) {
            String label = "Art. " + article + " OR";
            chunks.add(new Chunk(label, label + ": " + String.join(" ", body)));
        }
    }

    private static List<Chunk> structuredChunks(String text, Profile profile) {
        String[] lines = text.split("\n");
        List<String> headings = new ArrayList<>();
        List<List<String>> bodies = new ArrayList<>();
        headings.add(null);
        bodies.add(new ArrayList<>());
        for (int index = 0; index < lines.length; index++) {
            String previous = index > 0 ? lines[index - 1] : null;
            String following = index + 1 < lines.length ? lines[index + 1] : null;
            if (isHeading(previous, lines[index], following)) {
                headings.add(lines[index]);
                bodies.add(new ArrayList<>());
            } else {
                bodies.get(bodies.size() - 1).add(lines[index]);
            }
        }

        List<Chunk> merged = new ArrayList<>();
        for (int index = 0; index < headings.size(); index++) {
            String heading = headings.get(index);
            String content = String.join(" ", bodies.get(index)).strip();
            if (content.isEmpty() && heading == null) {
                continue;
            }
            String block = heading == null ? content : (heading + ". " + content).strip();
            Chunk last = merged.isEmpty() ? null : merged.get(merged.size() - 1);
            if (last != null && words(last.content()) + words(block) <= profile.targetWords()) {
                merged.set(merged.size() - 1, new Chunk(last.section() != null ? last.section() : heading, last.content() + " " + block));
            } else {
                merged.add(new Chunk(heading, block));
            }
        }

        List<Chunk> chunks = new ArrayList<>();
        for (Chunk block : merged) {
            for (Chunk part : splitLong(block, profile)) {
                // Sehr kurze Reste tragen allein kaum Bedeutung und werden dem Vorgänger angehängt.
                if (!chunks.isEmpty() && words(part.content()) < MINIMUM_WORDS) {
                    Chunk last = chunks.get(chunks.size() - 1);
                    chunks.set(chunks.size() - 1, new Chunk(last.section(), last.content() + " " + part.content()));
                } else {
                    chunks.add(part);
                }
            }
        }
        if (chunks.size() > 1 && words(chunks.get(0).content()) < MINIMUM_WORDS) {
            Chunk first = chunks.remove(0);
            Chunk next = chunks.get(0);
            chunks.set(0, new Chunk(next.section(), first.content() + " " + next.content()));
        }
        return chunks;
    }

    private static List<Chunk> splitLong(Chunk block, Profile profile) {
        if (words(block.content()) <= profile.targetWords() * 1.3) {
            return List.of(block);
        }
        List<Chunk> parts = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        Pattern boundary = profile.splitBullets() ? SENTENCE_OR_BULLET_END : SENTENCE_END;
        for (String sentence : boundary.split(block.content())) {
            if (!current.isEmpty() && words(current + " " + sentence) > profile.targetWords()) {
                parts.add(new Chunk(block.section(), current.toString()));
                current.setLength(0);
            }
            if (!current.isEmpty()) {
                current.append(' ');
            }
            current.append(sentence);
        }
        if (!current.isEmpty()) {
            parts.add(new Chunk(block.section(), current.toString()));
        }
        return parts;
    }

    /**
     * PDF-Zeilen sind umbrochener Fliesstext. Eine kurze Zeile gilt deshalb nur als Überschrift,
     * wenn davor ein Satz endet, sie selbst keinen Satz enthält und auf ein Nomen oder eine Frage endet.
     */
    static boolean isHeading(String previous, String line, String following) {
        String[] tokens = WHITESPACE.split(line.strip());
        if (line.length() <= 3 || line.length() >= 70 || tokens.length > 9 || !Character.isUpperCase(line.charAt(0))) {
            return false;
        }
        char last = line.charAt(line.length() - 1);
        if (".,;:-".indexOf(last) >= 0 || Character.isDigit(last) || SENTENCE_INSIDE.matcher(line).find()) {
            return false;
        }
        if (!Character.isUpperCase(tokens[tokens.length - 1].charAt(0)) && last != '?') {
            return false;
        }
        boolean previousClosed = previous == null || previous.endsWith(".") || previous.endsWith("!") || previous.endsWith("?")
                || previous.endsWith(":") || previous.endsWith("»");
        boolean followingStarts = following == null || following.isEmpty() || Character.isUpperCase(following.charAt(0))
                || Character.isDigit(following.charAt(0)) || "-–•".indexOf(following.charAt(0)) >= 0;
        return previousClosed && followingStarts;
    }

    static int words(String text) {
        String stripped = text.strip();
        return stripped.isEmpty() ? 0 : WHITESPACE.split(stripped).length;
    }
}
