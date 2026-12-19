package com.pertegato.propertyflow.caseprocessing.service;

import com.pertegato.propertyflow.caseprocessing.service.AutomaticClosureRelease.ReleasedConfiguration;
import com.pertegato.propertyflow.recommendation.service.ClosureAssessment;
import com.pertegato.propertyflow.recommendation.service.ClosureAssessment.Outcome;
import com.pertegato.propertyflow.recommendation.service.ClosureAssessmentService;
import com.pertegato.propertyflow.recommendation.service.ClosureMessageService;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** Freigabe des Systemabschlusses nach FALL-07, Nachtrag 15.12.2026. */
class AutomaticClosureReleaseTest {

    private static final String MODEL = "qwen3.5:35b-a3b";
    private static final ReleasedConfiguration RELEASED = new ReleasedConfiguration(MODEL, ClosureAssessmentService.PROMPT_VERSION,
            ClosureAssessmentService.VALIDATION_VERSION, ClosureMessageService.PROMPT_VERSION, ClosureMessageService.VALIDATION_VERSION,
            "docs/evaluation/test.json");
    private final AutomaticClosureRelease release = new AutomaticClosureRelease(List.of(RELEASED));

    @Test
    void releasesResolvedAndRuleBasedProposalsOfTheExactlyMeasuredConfiguration() {
        assertThat(release.approved(result(Outcome.RESOLVED, MODEL, ClosureAssessmentService.PROMPT_VERSION))).isTrue();
        assertThat(release.approved(rule("KU-LEUCHTMITTEL", MODEL))).isTrue();

        assertThat(release.approved(result(Outcome.TENANT_RESPONSIBILITY, MODEL, ClosureAssessmentService.PROMPT_VERSION))).isFalse();
        assertThat(release.approved(rule("KU-LEUCHTMITTEL", "qwen3.5:4b"))).isFalse();
        assertThat(release.approved(result(Outcome.REVIEW, MODEL, ClosureAssessmentService.PROMPT_VERSION))).isFalse();
        assertThat(release.approved(result(Outcome.RESOLVED, "qwen3.5:4b", ClosureAssessmentService.PROMPT_VERSION))).isFalse();
        assertThat(release.approved(result(Outcome.RESOLVED, MODEL, "closure-ground-v6"))).isFalse();
        assertThat(release.approved(null)).isFalse();
    }

    @Test
    void proposalsWithoutProofsFailuresOrChangedMessageVersionsStayLocked() {
        ClosureAssessment.Result resolved = result(Outcome.RESOLVED, MODEL, ClosureAssessmentService.PROMPT_VERSION);
        assertThat(release.approved(new ClosureAssessment.Result(Outcome.RESOLVED, null, null, List.of(), "", null, MODEL,
                ClosureAssessmentService.PROMPT_VERSION, ClosureAssessmentService.VALIDATION_VERSION))).isFalse();
        assertThat(release.approved(new ClosureAssessment.Result(Outcome.RESOLVED, null, null, resolved.proofs(), "", "TIMEOUT", MODEL,
                ClosureAssessmentService.PROMPT_VERSION, ClosureAssessmentService.VALIDATION_VERSION))).isFalse();
        AutomaticClosureRelease olderMessage = new AutomaticClosureRelease(List.of(new ReleasedConfiguration(MODEL,
                ClosureAssessmentService.PROMPT_VERSION, ClosureAssessmentService.VALIDATION_VERSION, "closure-message-v6",
                ClosureMessageService.VALIDATION_VERSION, "docs/evaluation/test.json")));
        assertThat(olderMessage.approved(resolved)).isFalse();
    }

    @Test
    void productionReleaseCoversOnlyTheMeasuredDevModel() {
        AutomaticClosureRelease production = new AutomaticClosureRelease();
        assertThat(AutomaticClosureRelease.RELEASED).hasSize(1);
        assertThat(production.approved(result(Outcome.RESOLVED, MODEL, ClosureAssessmentService.PROMPT_VERSION))).isTrue();
        assertThat(production.approved(rule("KU-LEUCHTMITTEL", MODEL))).isTrue();
        assertThat(production.approved(result(Outcome.RESOLVED, "qwen3.5:4b", ClosureAssessmentService.PROMPT_VERSION))).isFalse();
    }

    private static ClosureAssessment.Result rule(String ruleId, String model) {
        return new ClosureAssessment.Result(Outcome.TENANT_RESPONSIBILITY, ruleId, "1",
                List.of(new ClosureAssessment.Proof("leuchtmittel", UUID.randomUUID(), "Die Glühbirne ist kaputt.")),
                "Regel erfüllt", null, model, ClosureAssessmentService.PROMPT_VERSION, ClosureAssessmentService.VALIDATION_VERSION);
    }

    private static ClosureAssessment.Result result(Outcome outcome, String model, String prompt) {
        return new ClosureAssessment.Result(outcome, null, null,
                List.of(new ClosureAssessment.Proof("PROBLEM_RESOLVED", UUID.randomUUID(), "Die Heizung läuft wieder.")),
                "Behebung bestätigt", null, model, prompt, ClosureAssessmentService.VALIDATION_VERSION);
    }
}
