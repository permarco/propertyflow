package com.pertegato.propertyflow.recommendation.ai;

import com.pertegato.propertyflow.recommendation.service.RecommendationService.Model;
import java.time.Duration;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Begrenzt Wartezeit und Parallelität auch bei ignoriertem Abbruch des Modellaufrufs.
 */
public final class BoundedRecommendationModel implements Model, AutoCloseable {

    private static final Logger LOG = LoggerFactory.getLogger(BoundedRecommendationModel.class);
    private final Model delegate;
    /**
     * Die Bearbeitung ist asynchron (Camunda), lange Modellaufrufe sind deshalb zulässig. Die Grenze stoppt
     * nur hängende Anbieter; Camunda-Job-Timeout und Leases der Auswertung sind länger.
     */
    public static final Duration MAX_TIMEOUT = Duration.ofMinutes(10);
    private final Duration timeout;
    private final ThreadPoolExecutor executor;

    public BoundedRecommendationModel(Model delegate, Duration timeout) {
        if (timeout.isNegative() || timeout.isZero() || timeout.compareTo(MAX_TIMEOUT) > 0) {
            throw new IllegalArgumentException("Model timeout must be positive and at most ten minutes");
        }
        this.delegate = delegate;
        this.timeout = timeout;
        this.executor = new ThreadPoolExecutor(4, 4, 0, TimeUnit.MILLISECONDS, new ArrayBlockingQueue<>(4),
                Thread.ofPlatform().daemon().name("propertyflow-recommendation-", 0).factory(), new ThreadPoolExecutor.AbortPolicy());
    }

    @Override
    public String recommend(String text) {
        Future<String> result = executor.submit(() -> delegate.recommend(text));
        try {
            return result.get(timeout.toMillis(), TimeUnit.MILLISECONDS);
        } catch (InterruptedException exception) {
            result.cancel(true);
            Thread.currentThread().interrupt();
            throw new IllegalStateException("MODEL_INTERRUPTED");
        } catch (ExecutionException | TimeoutException exception) {
            result.cancel(true);
            // Nur Fehlerart protokollieren: Meldungen des Anbieters können Falltext enthalten.
            StringBuilder kinds = new StringBuilder(exception.getClass().getName());
            for (Throwable cause = exception.getCause(); cause != null; cause = cause.getCause()) {
                kinds.append(" <- ").append(cause.getClass().getName());
            }
            LOG.warn("Modellaufruf fehlgeschlagen: {}", kinds);
            throw new IllegalStateException("MODEL_UNAVAILABLE");
        } finally {
            executor.purge();
        }
    }

    @Override
    public void close() {
        executor.shutdownNow();
    }
}
