package com.pertegato.propertyflow.caseprocessing.contract;

/**
 * Verfasser einer Fallnachricht mit dem deutschen Rollentext für den Verlauf. Mieter- und Mitarbeiteransicht
 * verwenden {@link #label()} gemeinsam.
 */
public enum PublicAuthor {
    TENANT("Mieter"),
    STAFF("Immobilienverwaltung"),
    SYSTEM("System");

    private final String label;

    PublicAuthor(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
