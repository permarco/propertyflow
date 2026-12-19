package com.pertegato.propertyflow.caseprocessing.service;

import com.pertegato.propertyflow.recommendation.service.ClosureAssessment;
import com.pertegato.propertyflow.recommendation.service.ClosureAssessmentService;
import com.pertegato.propertyflow.recommendation.service.ClosureMessageService;
import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Fachliche Freigabe des Systemabschlusses (FALL-07, Nachtrag 15.12.2026).
 *
 * <p>Freigegeben sind die Gründe «Behebung bestätigt» und seit 18.12.2026 auf Entscheid des Projektinhabers auch
 * «Kein Bearbeitungsbedarf nach freigegebener Fachregel» (regelgestützt, mit Regelkennung). Beides gilt nur für genau die Konfiguration,
 * deren Evaluation von Abschlussbewertung und Abschlussnachricht vollständig bestanden und deren generierte
 * Texte fachlich gesichtet wurden. Ändert sich Modell, Prompt oder Prüfversion, erlischt die Freigabe von selbst.
 * Die Liste wird nur im Code gepflegt; weder eine Konfiguration noch ein positiver Bericht oder ein
 * Modellvorschlag kann die Sperre aufheben.
 */
@Component
@Profile("propertyflow-backend")
public class AutomaticClosureRelease {

    /** Fachlich freigegebene Konfigurationen; jeder Eintrag verweist auf bestandene Läufe und die Textsichtung. */
    static final List<ReleasedConfiguration> RELEASED = List.of(
            // Freigegeben am 15.12.2026 nach Sichtung der generierten Texte (docs/evaluation/automatischer-abschluss.md).
            new ReleasedConfiguration("qwen3.5:35b-a3b", "closure-ground-v7", "closure-ground-validation-v4",
                    "closure-message-v7", "closure-message-validation-v7", "docs/evaluation/evidence/closure/qwen35-35b-2026-12-15-*.json"));

    private final List<ReleasedConfiguration> released;

    public AutomaticClosureRelease() {
        this(RELEASED);
    }

    AutomaticClosureRelease(List<ReleasedConfiguration> released) {
        this.released = List.copyOf(released);
    }

    public boolean approved(ClosureAssessment.Result assessment) {
        return assessment != null && assessment.failure() == null && releasedGround(assessment)
                && !assessment.proofs().isEmpty() && released.stream().anyMatch(configuration -> configuration.covers(assessment));
    }

    private static boolean releasedGround(ClosureAssessment.Result assessment) {
        return assessment.outcome() == ClosureAssessment.Outcome.RESOLVED
                || assessment.outcome() == ClosureAssessment.Outcome.TENANT_RESPONSIBILITY
                        && assessment.ruleId() != null && !assessment.ruleId().isBlank() && assessment.ruleVersion() != null;
    }

    /**
     * Eine gemessene Konfiguration samt Verweis auf den bestandenen Evaluationsnachweis.
     * Die Nachrichtenversionen werden gegen den laufenden Code geprüft, weil die Abschlussnachricht dasselbe Modell verwendet.
     */
    record ReleasedConfiguration(String model, String assessmentPrompt, String assessmentValidation, String messagePrompt,
            String messageValidation, String evidence) {

        boolean covers(ClosureAssessment.Result assessment) {
            return model.equals(assessment.model())
                    && assessmentPrompt.equals(assessment.promptVersion()) && assessmentPrompt.equals(ClosureAssessmentService.PROMPT_VERSION)
                    && assessmentValidation.equals(assessment.validationVersion())
                    && assessmentValidation.equals(ClosureAssessmentService.VALIDATION_VERSION)
                    && messagePrompt.equals(ClosureMessageService.PROMPT_VERSION)
                    && messageValidation.equals(ClosureMessageService.VALIDATION_VERSION);
        }
    }
}
