package com.pertegato.propertyflow.caseprocessing.contract;

/**
 * Dringlichkeit mit ihrem deutschen Anzeigetext. Web, MCP, Mail und Änderungsverlauf verwenden
 * {@link #label()} gemeinsam, damit der Text nur an dieser Stelle gepflegt wird.
 */
public enum Urgency {
    CRITICAL("Kritisch"),
    HIGH("Hoch"),
    NORMAL("Normal"),
    LOW("Niedrig");

    private final String label;

    Urgency(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
