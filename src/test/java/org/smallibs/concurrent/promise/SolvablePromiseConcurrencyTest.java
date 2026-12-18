/*
 * HPAS
 * https://github.com/d-plaindoux/hpas
 *
 * Copyright (c) 2016-2025 Didier Plaindoux
 * Licensed under the LGPL2 license.
 */

package org.smallibs.concurrent.promise;

import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;
import org.smallibs.concurrent.execution.ExecutorHelper;
import org.smallibs.data.Try;
import org.smallibs.data.Unit;

import java.util.Objects;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class SolvablePromiseConcurrencyTest {

    @Test
    void shouldExecuteMutualCall() throws Throwable {
        assert Objects.equals(System.getProperties().getProperty("jdk.virtualThreadScheduler.parallelism"), "1");
        assert Objects.equals(System.getProperties().getProperty("jdk.virtualThreadScheduler.maxPoolSize"), "1");

        var latch0 = new CountDownLatch(1);
        var latch1 = new CountDownLatch(1);
        var latch2 = new CountDownLatch(1);

        var executor = ExecutorHelper.create(Executors.newVirtualThreadPerTaskExecutor());

        final Promise<?> async1 = executor.async(() -> getUnit(latch0))
                .flatmap(__ -> Try.handle(() -> {
                    latch2.countDown();
                    return getUnit(latch1);
                }).toPromise());

        final Promise<?> async2 = executor.async(() -> getUnit(latch2))
                .map(__ -> {
                    latch1.countDown();
                    return getUnit(latch2);
                });

        latch0.countDown();

        Assertions.assertThat(async1.await()).isEqualTo(Unit.unit);
        Assertions.assertThat(async2.await()).isEqualTo(Unit.unit);
    }

    private static Unit getUnit(CountDownLatch latch0) throws InterruptedException {
        if (latch0.await(5, TimeUnit.SECONDS)) {
            return Unit.unit;
        } else {
            throw new RuntimeException("Timeout");
        }
    }
}