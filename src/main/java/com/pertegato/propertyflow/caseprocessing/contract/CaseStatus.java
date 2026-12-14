package com.pertegato.propertyflow.caseprocessing.contract;

/**
 * Fallstatus mit seinem deutschen Anzeigetext. Web, MCP und Mail verwenden {@link #label()} gemeinsam,
 * damit der Text nur an dieser Stelle gepflegt wird.
 */
public enum CaseStatus {
    RECEIVED("Eingegangen"),
    UNDER_CLARIFICATION("In Abklärung"),
    WAITING_FOR_TENANT("Wartet auf Mieterantwort"),
    STAFF_REVIEW_REQUIRED("Mitarbeiterprüfung erforderlich"),
    IN_PROGRESS("In Bearbeitung"),
    WAITING_FOR_EXTERNAL("Wartet auf externe Rückmeldung"),
    WAITING_FOR_FOLLOW_UP("Wartet auf Wiedervorlage"),
    CLOSED("Abgeschlossen");

    private final String label;

    CaseStatus(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
