package com.pertegato.propertyflow.caseprocessing.contract;

import java.util.List;

public record CaseRecommendation(String responsibility, String procedure, List<String> sources, String failure, boolean current,
        String closureAssessment) {
    public CaseRecommendation {
        sources = List.copyOf(sources);
    }

    /** Erste Zeile der Abschlussbewertung (vorgeschlagener Grund), für die Kurzanzeige. */
    public String closureSummary() {
        if (closureAssessment == null) {
            return null;
        }
        int end = closureAssessment.indexOf('\n');
        return end < 0 ? closureAssessment : closureAssessment.substring(0, end);
    }

    /** Begründung und Belegstellen der Abschlussbewertung, aufklappbar angezeigt; leer, wenn es keine gibt. */
    public String closureDetails() {
        if (closureAssessment == null) {
            return null;
        }
        int end = closureAssessment.indexOf('\n');
        return end < 0 ? "" : closureAssessment.substring(end + 1).strip();
    }
}
