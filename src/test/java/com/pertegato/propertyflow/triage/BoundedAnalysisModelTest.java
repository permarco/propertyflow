package com.pertegato.propertyflow.triage;

import com.pertegato.propertyflow.triage.ai.BoundedAnalysisModel;
import java.time.Duration;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeout;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BoundedAnalysisModelTest {

    @Test
    void timeoutBecomesFixedErrorAndCancelsProviderWithoutLeakingItsMessage() throws Exception {
        CountDownLatch interrupted = new CountDownLatch(1);
        try (BoundedAnalysisModel model = new BoundedAnalysisModel(text -> {
            try {
                new CountDownLatch(1).await();
                throw new AssertionError("Should have been cancelled");
            } catch (InterruptedException exception) {
                interrupted.countDown();
                Thread.currentThread().interrupt();
                throw new IllegalStateException("secret provider detail");
            }
        }, Duration.ofMillis(100))) {
            IllegalStateException error = assertTimeout(Duration.ofSeconds(2),
                    () -> assertThrows(IllegalStateException.class, () -> model.analyze("Kalt")));
            assertEquals("MODEL_UNAVAILABLE", error.getMessage());
            assertTrue(interrupted.await(1, TimeUnit.SECONDS));
        }
    }
}
