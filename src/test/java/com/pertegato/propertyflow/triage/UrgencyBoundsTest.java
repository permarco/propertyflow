package com.pertegato.propertyflow.triage;

import com.pertegato.propertyflow.triage.service.ConversationAnalysis.Input;
import com.pertegato.propertyflow.triage.service.ConversationAnalysis.Message;
import com.pertegato.propertyflow.triage.service.ConversationAnalyzer;
import com.pertegato.propertyflow.triage.service.UrgencyBounds;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class UrgencyBoundsTest {

    private final UrgencyBounds bounds = UrgencyBounds.read(UrgencyBoundsTest.class.getResourceAsStream("/triage/dringlichkeit.json"));

    @Test
    void urgencyFollowsTheMatterNotTheTone() {
        // Testfälle des Projektinhabers vom 28.11.2026.
        assertEquals("NORMAL", bounds.apply("LOW", List.of("Der Kühlschrank ist kapput")).urgency());
        assertEquals("NORMAL", bounds.apply("HIGH", List.of(
                "Hallo die Glühbirne im Gang bei mir zuhause ist kapput. Bitte den Elektriker aufbieten. Es ist Dringend!!!!!")).urgency());
    }

    @Test
    void dangerLiftsAndDisablesTheCapAndCriticalIsNeverLowered() {
        assertEquals("HIGH", bounds.apply("NORMAL", List.of("Die Glühbirne ist kaputt und es kommen Funken.")).urgency());
        assertEquals("CRITICAL", bounds.apply("CRITICAL", List.of("Die Glühbirne ist kaputt.")).urgency());
        assertEquals("HIGH", bounds.apply("NORMAL", List.of("Wasser tropft von der Decke im Bad.")).urgency());
        assertEquals("HIGH", bounds.apply("NORMAL", List.of("Seit gestern keine Heizung mehr.")).urgency());
    }

    @Test
    void rentedAppliancesAreAtLeastNormalUnlessOnlyASmallPartIsAffected() {
        // Testfall T6 vom 28.11.2026: Waschmaschine → LOW.
        assertEquals("NORMAL", bounds.apply("LOW", List.of("Die Waschmaschine läuft nicht.")).urgency());
        assertEquals("NORMAL", bounds.apply("LOW", List.of("Der Herd wird nicht mehr warm.")).urgency());
        assertEquals("NORMAL", bounds.apply("LOW", List.of("Der Geschirrspüler ist kaputt.")).urgency());
        // Nur ein Kleinteil: Der kleine Unterhalt ist spezifischer, das Gerät hebt nicht an.
        assertEquals("LOW", bounds.apply("LOW", List.of("Das Salz vom Geschirrspüler ist fertig.")).urgency());
        assertEquals("NORMAL", bounds.apply("HIGH", List.of("Der Dampfabzugfilter muss ersetzt werden. DRINGEND!!!")).urgency());
    }

    @Test
    void negatedDangerWordsDoNotCount() {
        // Testfall T7 vom 28.11.2026: verneinte Gefahrwörter ergaben fälschlich HIGH.
        String text = "Die Birne in der Küchenlampe ist ausgebrannt. Die Lampe selbst funktioniert, es ist nur die Birne. "
                + "Sonst ist nichts beschädigt, keine Funken und kein Brandgeruch.";
        assertEquals("NORMAL", bounds.apply("HIGH", List.of(text)).urgency());
        assertEquals("NORMAL", bounds.apply("NORMAL", List.of("Die Glühbirne ist kaputt, ohne Rauch oder Funken.")).urgency());
        assertEquals("LOW", bounds.apply("LOW", List.of("Eine Glühbirne brennt nicht mehr. Nur die Birne ist betroffen.")).urgency());
        assertEquals("HIGH", bounds.apply("LOW", List.of("In der Küche brennt es, bitte sofort kommen.")).urgency());
        // Verneinung nur davor und im selben Satz: hier bleiben die Funken eine Gefahr.
        assertEquals("HIGH", bounds.apply("NORMAL", List.of("Das Licht geht nicht. Es kommen Funken aus der Fassung.")).urgency());
        assertEquals("HIGH", bounds.apply("NORMAL", List.of("Seit gestern keine Heizung mehr.")).urgency());
    }

    @Test
    void shortWordsOnlyAsWholeWordsAndUnlistedMattersStayUnchanged() {
        assertEquals("LOW", bounds.apply("LOW", List.of("Der Rauchmelder piepst, das Essen war lecker.")).urgency());
        assertEquals("NORMAL", bounds.apply("LOW", List.of("Die Kühlschranktür schliesst nicht.")).urgency());
        assertEquals("HIGH", bounds.apply("HIGH", List.of("Die Nachbarn sind laut.")).urgency());
        assertEquals("", bounds.apply("HIGH", List.of("Die Nachbarn sind laut.")).rule());
    }

    @Test
    void analyzerAppliesBoundsOnlyToTenantMessages() {
        UUID message = UUID.randomUUID();
        String output = "{\"urgency\":\"HIGH\",\"humanRequired\":false,\"questions\":[]}";
        ConversationAnalyzer analyzer = new ConversationAnalyzer(text -> output, "test", bounds);
        Input tenant = new Input(List.of(new Message(message, "TENANT", "Die Glühbirne ist kaputt! Dringend!!!", 1)), List.of());
        Input staff = new Input(List.of(new Message(message, "STAFF", "Glühbirne?", 1)), List.of());
        assertEquals("NORMAL", analyzer.analyze(tenant).urgency());
        assertEquals("HIGH", analyzer.analyze(staff).urgency());
    }
}
