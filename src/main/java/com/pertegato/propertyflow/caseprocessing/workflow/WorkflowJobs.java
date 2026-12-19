package com.pertegato.propertyflow.caseprocessing.workflow;

import com.pertegato.propertyflow.caseprocessing.service.WorkflowRejectedException;
import io.camunda.client.api.response.ActivatedJob;
import io.camunda.client.api.worker.JobClient;
import java.time.Duration;

/**
 * Gemeinsame Regeln der Job Worker (CAMUNDA_GUIDELINES Abschnitt 6).
 *
 * <p>Fachliche Ablehnungen und ungültige Verträge erhalten keine Wiederholung und werden damit zum Incident;
 * technische Fehler und noch nicht bereite Grundlagen werden mit Wartezeit erneut versucht.
 */
final class WorkflowJobs {

    /**
     * Höchstzahl gleichzeitig aktivierter Jobs je KI-Worker. Ein KI-Schritt belegt einen der
     * {@code camunda.client.execution-threads} bis zu mehreren Minuten, und das lokale Modell arbeitet Anfragen
     * ohnehin weitgehend nacheinander ab. Ohne Grenze (Standard 32) konnten KI-Jobs alle Threads belegen; kurze
     * Schritte wie «Abschluss speichern» warteten dann (19.12.2026: 5,8 s statt unter 1 s). Mit fünf KI-Jobtypen
     * bleiben so von acht Threads mindestens drei für alle übrigen Jobs frei. Nicht aktivierte Jobs warten in
     * Camunda; ihr Job-Timeout beginnt erst mit der Aktivierung.
     */
    static final int AI_JOBS_ACTIVE = 1;

    static final Duration FAILURE_BACKOFF = Duration.ofSeconds(5);
    static final Duration PENDING_BACKOFF = Duration.ofSeconds(2);

    private WorkflowJobs() {
    }

    static boolean rejected(RuntimeException exception) {
        return exception instanceof WorkflowRejectedException || exception instanceof IllegalArgumentException;
    }

    /** Ablehnung ohne Wiederholung, sonst erneuter Versuch nach {@link #FAILURE_BACKOFF}. */
    static void fail(JobClient client, ActivatedJob job, RuntimeException exception, String rejectedMessage, String pendingMessage) {
        fail(client, job, rejected(exception), rejectedMessage, pendingMessage, FAILURE_BACKOFF);
    }

    static void fail(JobClient client, ActivatedJob job, boolean rejected, String rejectedMessage, String pendingMessage) {
        fail(client, job, rejected, rejectedMessage, pendingMessage, FAILURE_BACKOFF);
    }

    static void fail(JobClient client, ActivatedJob job, boolean rejected, String rejectedMessage, String pendingMessage,
            Duration backoff) {
        client.newFailCommand(job.getKey())
                .retries(rejected ? 0 : Math.max(1, job.getRetries()))
                .retryBackoff(backoff)
                .errorMessage(rejected ? rejectedMessage : pendingMessage)
                .send()
                .join();
    }

    /** Grundlage noch nicht bereit: erneuter Versuch nach {@link #PENDING_BACKOFF}, ohne Wiederholungen zu verbrauchen. */
    static void retry(JobClient client, ActivatedJob job, String message) {
        client.newFailCommand(job.getKey())
                .retries(Math.max(1, job.getRetries()))
                .retryBackoff(PENDING_BACKOFF)
                .errorMessage(message)
                .send()
                .join();
    }
}
