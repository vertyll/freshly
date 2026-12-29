package com.vertyll.freshly.web.http;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.Future;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.scheduling.concurrent.SimpleAsyncTaskScheduler;

import static org.assertj.core.api.Assertions.assertThat;

class FlowIdSchedulerCustomizerTest {

    @Test
    void givesEachRunAnIdOfItsOwn() throws InterruptedException {
        BlockingQueue<String> logged = new LinkedBlockingQueue<>();
        try (SimpleAsyncTaskScheduler scheduler = new SimpleAsyncTaskScheduler()) {
            new FlowIdSchedulerCustomizer().customize(scheduler);
            Future<?> job = scheduler.scheduleWithFixedDelay(
                () -> logged.add(String.valueOf(MDC.get(FlowIdFilter.LOG_KEY))),
                Duration.ofMillis(1)
            );

            List<String> ids = List.of(next(logged), next(logged));

            assertThat(ids).doesNotHaveDuplicates().doesNotContain("null");
            job.cancel(false);
        }
    }

    private static String next(BlockingQueue<String> logged) throws InterruptedException {
        String id = logged.poll(5, TimeUnit.SECONDS);
        assertThat(id).as("a run of the job").isNotNull();
        return id;
    }
}
