package com.pertegato.propertyflow.caseprocessing.contract;

/**
 * Quelle einer Dringlichkeitsbewertung mit dem deutschen Rollentext für die Anzeige.
 */
public enum UrgencySource {
    SYSTEM("System"),
    STAFF("Immobilienverwaltung");

    private final String label;

    UrgencySource(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
