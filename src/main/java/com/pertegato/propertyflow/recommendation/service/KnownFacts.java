package com.pertegato.propertyflow.recommendation.service;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Entfernt Katalogfragen, deren Antwort schon in den Mieternachrichten steht.
 *
 * <p>Das Modell soll bekannte Angaben nicht erneut erfragen, hält sich aber nicht immer daran
 * (Testfall «Leuchtmittel im Gang» → RQ-002 «In welchem Raum?»). Diese feste Prüfung braucht keinen
 * Modellaufruf: Nennt eine Mieternachricht einen Raum aus der Liste (auch als Wortteil, z. B. «Küchenlampe»),
 * entfällt RQ-002. Für RQ-001 («Seit wann?») sind Zeitangaben zu vielfältig; dort regelt es der Prompt.
 */
public final class KnownFacts {

    static final String ROOM_QUESTION = "RQ-002";
    private static final JsonMapper JSON = JsonMapper.builder().build();

    private final String version;
    private final List<String> rooms;

    private KnownFacts(String version, List<String> rooms) {
        this.version = version;
        this.rooms = rooms;
    }

    public static KnownFacts read(InputStream input) {
        try (input) {
            JsonNode root = JSON.readTree(input);
            List<String> rooms = new ArrayList<>();
            for (JsonNode room : root.path("rooms")) {
                String word = room.asString().strip();
                if (word.length() < 2) {
                    throw new IllegalStateException("KNOWN_FACTS_INVALID");
                }
                rooms.add(word.toLowerCase(Locale.ROOT));
            }
            if (rooms.isEmpty()) {
                throw new IllegalStateException("KNOWN_FACTS_INVALID");
            }
            return new KnownFacts(root.path("version").asString("unbekannt"), List.copyOf(rooms));
        } catch (IOException exception) {
            throw new IllegalStateException("KNOWN_FACTS_UNAVAILABLE", exception);
        }
    }

    public String version() {
        return version;
    }

    /** Katalogfragen ohne die bereits beantworteten, in unveränderter Reihenfolge. */
    public List<String> withoutAnswered(List<String> questions, String publicContext) {
        if (!questions.contains(ROOM_QUESTION) || !roomMentioned(publicContext)) {
            return questions;
        }
        return questions.stream().filter(question -> !ROOM_QUESTION.equals(question)).toList();
    }

    boolean roomMentioned(String publicContext) {
        String text = tenantText(publicContext).toLowerCase(Locale.ROOT);
        for (String room : rooms) {
            if (containsAtWordEdge(text, room)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Raumwort am Wortanfang oder Wortende, damit Komposita zählen («Küchenlampe», «Hausgang»,
     * «Badezimmer»), ein Wortinneres aber nicht («vergangen» enthält «gang»).
     */
    private static boolean containsAtWordEdge(String text, String word) {
        int index = text.indexOf(word);
        while (index >= 0) {
            int end = index + word.length();
            boolean start = index == 0 || !Character.isLetter(text.charAt(index - 1));
            boolean ending = end == text.length() || !Character.isLetter(text.charAt(end));
            if (start || ending) {
                return true;
            }
            index = text.indexOf(word, index + 1);
        }
        return false;
    }

    /** Nur Mieternachrichten zählen; der Kontext ist das JSON der öffentlichen Konversation. */
    private static String tenantText(String publicContext) {
        StringBuilder text = new StringBuilder();
        try {
            for (JsonNode message : JSON.readTree(publicContext).path("messages")) {
                if ("TENANT".equals(message.path("author").asString())) {
                    text.append(message.path("text").asString("")).append('\n');
                }
            }
        } catch (RuntimeException exception) {
            return "";
        }
        return text.toString();
    }
}
